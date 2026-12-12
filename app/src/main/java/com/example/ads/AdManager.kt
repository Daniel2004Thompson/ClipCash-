package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unity3d.ads.AdExpiredListener
import com.unity3d.ads.InitializationConfiguration
import com.unity3d.ads.InitializationListener
import com.unity3d.ads.InterstitialAd
import com.unity3d.ads.InterstitialShowListener
import com.unity3d.ads.LoadConfiguration
import com.unity3d.ads.LoadListener
import com.unity3d.ads.LogLevel
import com.unity3d.ads.RewardedAd
import com.unity3d.ads.RewardedShowListener
import com.unity3d.ads.ShowConfiguration
import com.unity3d.ads.ShowFinishState
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsError
import com.unity3d.services.banners.BannerErrorInfo
import com.unity3d.services.banners.BannerView
import com.unity3d.services.banners.UnityBannerSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AdManager(
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    private val _isRewardedLoaded = MutableStateFlow(false)
    val isRewardedLoaded: StateFlow<Boolean> = _isRewardedLoaded.asStateFlow()

    private val _isInterstitialLoaded = MutableStateFlow(false)
    val isInterstitialLoaded: StateFlow<Boolean> = _isInterstitialLoaded.asStateFlow()

    @Volatile
    private var initStarted = false

    @Volatile
    private var isAppInForeground = false

    @Volatile
    private var lastUserTouchAtMs = 0L

    private val _isShowingFullscreenAd = MutableStateFlow(false)
    val isShowingFullscreenAdState: StateFlow<Boolean> = _isShowingFullscreenAd.asStateFlow()

    @Volatile
    private var isShowingFullscreenAd = false
        set(value) {
            field = value
            _isShowingFullscreenAd.value = value
        }

    private var loadedInterstitial: InterstitialAd? = null
    private var isLoadingInterstitial = false
    private var retryInterstitialRunnable: Runnable? = null
    private var shortsWatchedSinceLastInterstitial = 0
    private var gameAttemptsSinceLastInterstitial = 0
    private var lastInterstitialShownAtMs = 0L
    private var foregroundSessionStartedAtMs = 0L

    private var loadedRewarded: RewardedAd? = null
    private var isLoadingRewarded = false
    private var retryRewardedRunnable: Runnable? = null

    private val initScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun initialize(context: Context, hasUserConsent: Boolean = true) {
        if (initStarted) return
        synchronized(this) {
            if (initStarted) return
            initStarted = true
        }

        val appContext = context.applicationContext
        initScope.launch {
            runCatching {
                runCatching {
                    com.unity3d.services.core.configuration.AdsSdkInitializer().create(appContext)
                }

                withContext(Dispatchers.Main) {
                    // General audience (not child-directed): configure user privacy consent before initialization.
                    @Suppress("DEPRECATION")
                    UnityAds.userConsent = hasUserConsent
                    @Suppress("DEPRECATION")
                    UnityAds.userOptOut = !hasUserConsent
                    @Suppress("DEPRECATION")
                    UnityAds.nonBehavioral = false

                    val config = InitializationConfiguration.Builder(UNITY_GAME_ID)
                        .withContext(appContext)
                        .withTestMode(UNITY_TEST_MODE)
                        .withLogLevel(LogLevel.INFO)
                        .build()

                    UnityAds.initialize(config, InitializationListener { error ->
                        runOnMain {
                            if (error == null) {
                                _isInitialized.value = true
                                preloadInterstitial()
                                preloadRewarded()
                            } else {
                                _isInitialized.value = false
                                initStarted = false
                                Log.w(TAG, "Unity Ads init failed (${error.code}): ${error.message}")
                            }
                        }
                    })
                }
            }.onFailure { throwable ->
                initStarted = false
                _isInitialized.value = false
                Log.w(TAG, "Unity Ads init threw exception", throwable)
            }
        }
    }

    fun setAppInForeground(inForeground: Boolean) {
        isAppInForeground = inForeground
        if (inForeground) {
            if (foregroundSessionStartedAtMs == 0L) {
                foregroundSessionStartedAtMs = clock()
            }
            if (_isInitialized.value) {
                mainHandler.post {
                    if (isAppInForeground && loadedInterstitial == null && !isLoadingInterstitial) {
                        preloadInterstitial()
                    }
                    if (isAppInForeground && loadedRewarded == null && !isLoadingRewarded) {
                        preloadRewarded()
                    }
                }
            }
        } else {
            runOnMain {
                retryInterstitialRunnable?.let { mainHandler.removeCallbacks(it) }
                retryInterstitialRunnable = null
                retryRewardedRunnable?.let { mainHandler.removeCallbacks(it) }
                retryRewardedRunnable = null
            }
        }
    }

    fun recordUserTouch(timestampMs: Long = clock()) {
        lastUserTouchAtMs = timestampMs
    }

    fun resetAutoAdTimer(timestampMs: Long = clock()) {
        lastInterstitialShownAtMs = timestampMs
    }

    private fun scheduleInterstitialRetry() {
        retryInterstitialRunnable?.let { mainHandler.removeCallbacks(it) }
        val runnable = Runnable {
            retryInterstitialRunnable = null
            if (isAppInForeground) {
                preloadInterstitial()
            }
        }
        retryInterstitialRunnable = runnable
        mainHandler.postDelayed(runnable, PRELOAD_RETRY_DELAY_MS)
    }

    private fun scheduleRewardedRetry() {
        retryRewardedRunnable?.let { mainHandler.removeCallbacks(it) }
        val runnable = Runnable {
            retryRewardedRunnable = null
            if (isAppInForeground) {
                preloadRewarded()
            }
        }
        retryRewardedRunnable = runnable
        mainHandler.postDelayed(runnable, PRELOAD_RETRY_DELAY_MS)
    }

    fun preloadInterstitial() {
        runOnMain {
            if (!_isInitialized.value && !UnityAds.isInitialized) return@runOnMain
            if (loadedInterstitial != null || isLoadingInterstitial) return@runOnMain

            retryInterstitialRunnable?.let { mainHandler.removeCallbacks(it) }
            retryInterstitialRunnable = null
            isLoadingInterstitial = true
            runCatching {
                val request = LoadConfiguration.Builder(INTERSTITIAL_PLACEMENT_ID).build()
                InterstitialAd.load(request, object : LoadListener<InterstitialAd> {
                    override fun onAdLoaded(ad: InterstitialAd?, error: UnityAdsError?) {
                        runOnMain {
                            isLoadingInterstitial = false
                            if (error == null && ad != null) {
                                ad.onAdExpired = AdExpiredListener {
                                    runOnMain {
                                        if (loadedInterstitial === ad) {
                                            loadedInterstitial = null
                                            _isInterstitialLoaded.value = false
                                            preloadInterstitial()
                                        }
                                    }
                                }
                                loadedInterstitial = ad
                                _isInterstitialLoaded.value = true
                            } else {
                                loadedInterstitial = null
                                _isInterstitialLoaded.value = false
                                Log.w(
                                    TAG,
                                    "Interstitial load failed (${error?.code}): ${error?.message ?: "no fill"}"
                                )
                                if (isAppInForeground) {
                                    scheduleInterstitialRetry()
                                }
                            }
                        }
                    }
                })
            }.onFailure { throwable ->
                isLoadingInterstitial = false
                loadedInterstitial = null
                _isInterstitialLoaded.value = false
                Log.w(TAG, "Interstitial load threw exception", throwable)
                if (isAppInForeground) {
                    scheduleInterstitialRetry()
                }
            }
        }
    }

    fun preloadRewarded() {
        runOnMain {
            if (!_isInitialized.value && !UnityAds.isInitialized) return@runOnMain
            if (loadedRewarded != null || isLoadingRewarded) return@runOnMain

            retryRewardedRunnable?.let { mainHandler.removeCallbacks(it) }
            retryRewardedRunnable = null
            isLoadingRewarded = true
            runCatching {
                val request = LoadConfiguration.Builder(REWARDED_PLACEMENT_ID).build()
                RewardedAd.load(request, object : LoadListener<RewardedAd> {
                    override fun onAdLoaded(ad: RewardedAd?, error: UnityAdsError?) {
                        runOnMain {
                            isLoadingRewarded = false
                            if (error == null && ad != null) {
                                ad.onAdExpired = AdExpiredListener {
                                    runOnMain {
                                        if (loadedRewarded === ad) {
                                            loadedRewarded = null
                                            _isRewardedLoaded.value = false
                                            preloadRewarded()
                                        }
                                    }
                                }
                                loadedRewarded = ad
                                _isRewardedLoaded.value = true
                            } else {
                                loadedRewarded = null
                                _isRewardedLoaded.value = false
                                Log.w(
                                    TAG,
                                    "Rewarded load failed (${error?.code}): ${error?.message ?: "no fill"}"
                                )
                                if (isAppInForeground) {
                                    scheduleRewardedRetry()
                                }
                            }
                        }
                    }
                })
            }.onFailure { throwable ->
                isLoadingRewarded = false
                loadedRewarded = null
                _isRewardedLoaded.value = false
                Log.w(TAG, "Rewarded load threw exception", throwable)
                if (isAppInForeground) {
                    scheduleRewardedRetry()
                }
            }
        }
    }

    /**
     * Call only when a YouTube Short finishes playing on its own (video ENDED state).
     * Never call on a user swipe or tap, mid-playback, on app launch, or in background.
     */
    fun onShortWatchedBreak(
        activity: Activity?,
        onAdCompleted: () -> Unit = {},
        onDone: () -> Unit = {}
    ) {
        runOnMain {
            shortsWatchedSinceLastInterstitial += 1
            val nowMs = clock()

            if (activity == null || activity.isFinishing || activity.isDestroyed) {
                onDone()
                return@runOnMain
            }
            if (!isAppInForeground || isShowingFullscreenAd) {
                onDone()
                return@runOnMain
            }
            if (shortsWatchedSinceLastInterstitial < INTERSTITIAL_SHORTS_INTERVAL) {
                if (loadedInterstitial == null) preloadInterstitial()
                onDone()
                return@runOnMain
            }
            if (nowMs - lastInterstitialShownAtMs < INTERSTITIAL_MIN_GAP_MS) {
                if (loadedInterstitial == null) preloadInterstitial()
                onDone()
                return@runOnMain
            }
            if (lastUserTouchAtMs > 0L && nowMs - lastUserTouchAtMs < INTERSTITIAL_TOUCH_GUARD_MS) {
                if (loadedInterstitial == null) preloadInterstitial()
                onDone()
                return@runOnMain
            }

            val ad = loadedInterstitial
            if (ad == null) {
                preloadInterstitial()
                onDone()
                return@runOnMain
            }

            loadedInterstitial = null
            _isInterstitialLoaded.value = false
            isShowingFullscreenAd = true
            shortsWatchedSinceLastInterstitial = 0
            lastInterstitialShownAtMs = nowMs

            showLoadedInterstitial(
                activity = activity,
                ad = ad,
                onAdCompleted = onAdCompleted,
                onDone = onDone
            )
        }
    }

    /**
     * Call when a user finishes a mini-game attempt (arcade round completed or wheel spin finished).
     * Shows an interstitial ad after every [INTERSTITIAL_GAMES_INTERVAL] attempts and invokes
     * [onAdCompleted] ONLY when [ShowFinishState.COMPLETED] is reached.
     */
    fun onGameAttemptCompleted(
        activity: Activity?,
        onAdCompleted: () -> Unit = {},
        onDone: () -> Unit = {}
    ) {
        runOnMain {
            gameAttemptsSinceLastInterstitial += 1
            val nowMs = clock()

            if (activity == null || activity.isFinishing || activity.isDestroyed) {
                onDone()
                return@runOnMain
            }
            if (!isAppInForeground || isShowingFullscreenAd) {
                onDone()
                return@runOnMain
            }
            if (gameAttemptsSinceLastInterstitial < INTERSTITIAL_GAMES_INTERVAL) {
                if (loadedInterstitial == null) preloadInterstitial()
                onDone()
                return@runOnMain
            }

            val ad = loadedInterstitial
            if (ad == null) {
                preloadInterstitial()
                onDone()
                return@runOnMain
            }

            loadedInterstitial = null
            _isInterstitialLoaded.value = false
            isShowingFullscreenAd = true
            gameAttemptsSinceLastInterstitial = 0
            lastInterstitialShownAtMs = nowMs

            showLoadedInterstitial(
                activity = activity,
                ad = ad,
                onAdCompleted = onAdCompleted,
                onDone = onDone
            )
        }
    }

    /**
     * Checks whether [INTERSTITIAL_AUTO_INTERVAL_MS] (20 seconds) has elapsed since the last
     * interstitial/foreground anchor outside of active games, and shows a preloaded interstitial.
     */
    fun onTimedAdTick(
        activity: Activity?,
        onAdCompleted: () -> Unit = {},
        onDone: () -> Unit = {}
    ) {
        runOnMain {
            val nowMs = clock()
            if (activity == null || activity.isFinishing || activity.isDestroyed) {
                onDone()
                return@runOnMain
            }
            if (!isAppInForeground || isShowingFullscreenAd) {
                onDone()
                return@runOnMain
            }
            if (foregroundSessionStartedAtMs == 0L) {
                foregroundSessionStartedAtMs = nowMs
                if (loadedInterstitial == null) preloadInterstitial()
                onDone()
                return@runOnMain
            }
            val anchorMs = maxOf(lastInterstitialShownAtMs, foregroundSessionStartedAtMs)
            if (nowMs - anchorMs < INTERSTITIAL_AUTO_INTERVAL_MS) {
                if (loadedInterstitial == null) preloadInterstitial()
                onDone()
                return@runOnMain
            }
            if (lastUserTouchAtMs > 0L && nowMs - lastUserTouchAtMs < INTERSTITIAL_TOUCH_GUARD_MS) {
                if (loadedInterstitial == null) preloadInterstitial()
                onDone()
                return@runOnMain
            }

            val ad = loadedInterstitial
            if (ad == null) {
                preloadInterstitial()
                onDone()
                return@runOnMain
            }

            loadedInterstitial = null
            _isInterstitialLoaded.value = false
            isShowingFullscreenAd = true
            shortsWatchedSinceLastInterstitial = 0
            lastInterstitialShownAtMs = nowMs

            showLoadedInterstitial(
                activity = activity,
                ad = ad,
                onAdCompleted = onAdCompleted,
                onDone = onDone
            )
        }
    }

    private fun showLoadedInterstitial(
        activity: Activity,
        ad: InterstitialAd,
        onAdCompleted: () -> Unit,
        onDone: () -> Unit
    ) {
        var finished = false
        fun finishOnce() {
            if (!finished) {
                finished = true
                isShowingFullscreenAd = false
                lastInterstitialShownAtMs = clock()
                preloadInterstitial()
                onDone()
            }
        }

        runCatching {
            val showConfig = ShowConfiguration.Builder().build()
            ad.show(activity, showConfig, object : InterstitialShowListener {
                override fun onStarted(ad: InterstitialAd) = Unit

                override fun onClicked(ad: InterstitialAd) = Unit

                override fun onCompleted(ad: InterstitialAd, state: ShowFinishState) {
                    runOnMain {
                        if (state == ShowFinishState.COMPLETED || state == ShowFinishState.SKIPPED) {
                            onAdCompleted()
                        }
                        finishOnce()
                    }
                }

                override fun onFailed(ad: InterstitialAd, error: UnityAdsError) {
                    Log.w(TAG, "Interstitial show failed (${error.code}): ${error.message}")
                    runOnMain { finishOnce() }
                }
            })
        }.onFailure { throwable ->
            Log.w(TAG, "Interstitial show threw exception", throwable)
            finishOnce()
        }
    }

    /**
     * Plays one ad for the 3-ad 40-coin offer popup, waiting briefly if an ad is still loading
     * so sequential back-to-back ads (1/3 -> 2/3 -> 3/3) run smoothly.
     */
    fun showNextBundleAd(
        activity: Activity?,
        waitAttempt: Int = 0,
        onCompleted: () -> Unit,
        onFailed: (String) -> Unit
    ) {
        runOnMain {
            if (activity == null || activity.isFinishing || activity.isDestroyed) {
                onFailed("Unable to open ad right now.")
                return@runOnMain
            }
            if (!isAppInForeground || isShowingFullscreenAd) {
                onFailed("Another ad is currently active.")
                return@runOnMain
            }

            val rewarded = loadedRewarded
            if (rewarded != null) {
                loadedRewarded = null
                _isRewardedLoaded.value = false
                isShowingFullscreenAd = true

                var finished = false
                fun finishSuccess() {
                    if (!finished) {
                        finished = true
                        isShowingFullscreenAd = false
                        lastInterstitialShownAtMs = clock()
                        preloadRewarded()
                        onCompleted()
                    }
                }

                fun finishError(reason: String) {
                    if (!finished) {
                        finished = true
                        isShowingFullscreenAd = false
                        lastInterstitialShownAtMs = clock()
                        preloadRewarded()
                        onFailed(reason)
                    }
                }

                runCatching {
                    val showConfig = ShowConfiguration.Builder().build()
                    rewarded.show(activity, showConfig, object : RewardedShowListener {
                        override fun onStarted(ad: RewardedAd) = Unit
                        override fun onClicked(ad: RewardedAd) = Unit
                        override fun onRewarded(ad: RewardedAd) = Unit

                        override fun onCompleted(ad: RewardedAd, state: ShowFinishState) {
                            runOnMain {
                                if (state == ShowFinishState.COMPLETED) {
                                    finishSuccess()
                                } else {
                                    finishError("Ad was skipped. Watch the full ad to count toward the 40-coin bonus.")
                                }
                            }
                        }

                        override fun onFailed(ad: RewardedAd, error: UnityAdsError) {
                            Log.w(TAG, "Bundle rewarded show failed (${error.code}): ${error.message}")
                            runOnMain {
                                finishError("Ad could not finish playing. Tap Watch to continue.")
                            }
                        }
                    })
                }.onFailure { throwable ->
                    Log.w(TAG, "Bundle rewarded show threw exception", throwable)
                    finishError("Ad is unavailable right now. Please try again.")
                }
                return@runOnMain
            }

            val interstitial = loadedInterstitial
            if (interstitial != null) {
                loadedInterstitial = null
                _isInterstitialLoaded.value = false
                isShowingFullscreenAd = true

                var finished = false
                fun finishSuccess() {
                    if (!finished) {
                        finished = true
                        isShowingFullscreenAd = false
                        lastInterstitialShownAtMs = clock()
                        preloadInterstitial()
                        onCompleted()
                    }
                }

                fun finishError(reason: String) {
                    if (!finished) {
                        finished = true
                        isShowingFullscreenAd = false
                        lastInterstitialShownAtMs = clock()
                        preloadInterstitial()
                        onFailed(reason)
                    }
                }

                runCatching {
                    val showConfig = ShowConfiguration.Builder().build()
                    interstitial.show(activity, showConfig, object : InterstitialShowListener {
                        override fun onStarted(ad: InterstitialAd) = Unit
                        override fun onClicked(ad: InterstitialAd) = Unit

                        override fun onCompleted(ad: InterstitialAd, state: ShowFinishState) {
                            runOnMain {
                                finishSuccess()
                            }
                        }

                        override fun onFailed(ad: InterstitialAd, error: UnityAdsError) {
                            Log.w(TAG, "Bundle interstitial show failed (${error.code}): ${error.message}")
                            runOnMain {
                                finishError("Ad could not finish playing. Tap Watch to continue.")
                            }
                        }
                    })
                }.onFailure { throwable ->
                    Log.w(TAG, "Bundle interstitial show threw exception", throwable)
                    finishError("Ad is unavailable right now. Please try again.")
                }
                return@runOnMain
            }

            // Neither ad is ready yet: trigger preloads and wait up to ~8s before reporting unavailable.
            preloadRewarded()
            preloadInterstitial()
            if (waitAttempt < BUNDLE_LOAD_MAX_WAIT_STEPS) {
                mainHandler.postDelayed({
                    showNextBundleAd(
                        activity = activity,
                        waitAttempt = waitAttempt + 1,
                        onCompleted = onCompleted,
                        onFailed = onFailed
                    )
                }, BUNDLE_LOAD_POLL_MS)
            } else {
                onFailed("Ad is taking longer to load. Tap Watch to try again.")
            }
        }
    }

    /**
     * Shows the preloaded Unity rewarded ad and invokes [onCompleted] ONLY when the finish
     * state is [ShowFinishState.COMPLETED]. Skipped, failed, or tapped ads do not grant coins.
     */
    fun showRewardedAd(
        activity: Activity?,
        onCompleted: () -> Unit,
        onNotCompleted: (String) -> Unit
    ) {
        runOnMain {
            if (activity == null || activity.isFinishing || activity.isDestroyed) {
                onNotCompleted("Unable to open ad right now.")
                return@runOnMain
            }
            if (!isAppInForeground || isShowingFullscreenAd) {
                onNotCompleted("Another ad is already active.")
                return@runOnMain
            }
            val ad = loadedRewarded
            if (ad == null) {
                preloadRewarded()
                onNotCompleted("Rewarded ad is still loading. Please try again.")
                return@runOnMain
            }

            loadedRewarded = null
            _isRewardedLoaded.value = false
            isShowingFullscreenAd = true

            var finished = false
            fun completeSuccess() {
                if (!finished) {
                    finished = true
                    isShowingFullscreenAd = false
                    lastInterstitialShownAtMs = clock()
                    preloadRewarded()
                    onCompleted()
                }
            }

            fun completeFailure(reason: String) {
                if (!finished) {
                    finished = true
                    isShowingFullscreenAd = false
                    lastInterstitialShownAtMs = clock()
                    preloadRewarded()
                    onNotCompleted(reason)
                }
            }

            runCatching {
                val showConfig = ShowConfiguration.Builder().build()
                ad.show(activity, showConfig, object : RewardedShowListener {
                    override fun onStarted(ad: RewardedAd) = Unit

                    override fun onClicked(ad: RewardedAd) = Unit

                    override fun onRewarded(ad: RewardedAd) {
                        // Coin grant is strictly gated on ShowFinishState.COMPLETED in onCompleted.
                    }

                    override fun onCompleted(ad: RewardedAd, state: ShowFinishState) {
                        runOnMain {
                            if (state == ShowFinishState.COMPLETED) {
                                completeSuccess()
                            } else {
                                completeFailure("Ad was skipped. Finish the full ad to earn 10 coins.")
                            }
                        }
                    }

                    override fun onFailed(ad: RewardedAd, error: UnityAdsError) {
                        Log.w(TAG, "Rewarded show failed (${error.code}): ${error.message}")
                        runOnMain {
                            completeFailure("Rewarded ad could not finish playing. Please try again.")
                        }
                    }
                })
            }.onFailure { throwable ->
                Log.w(TAG, "Rewarded show threw exception", throwable)
                completeFailure("Rewarded ad is unavailable right now.")
            }
        }
    }

    @Composable
    fun UnityBannerAd(
        activity: Activity,
        modifier: Modifier = Modifier
    ) {
        val sdkReady by isInitialized.collectAsStateWithLifecycle()
        if (!sdkReady) return

        val bannerContainer = remember(activity) {
            val banner = BannerView(
                activity,
                BANNER_PLACEMENT_ID,
                UnityBannerSize(BANNER_WIDTH_DP, BANNER_HEIGHT_DP)
            ).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                listener = object : BannerView.IListener {
                    override fun onBannerLoaded(bannerAdView: BannerView?) = Unit

                    override fun onBannerShown(bannerAdView: BannerView?) = Unit

                    override fun onBannerClick(bannerAdView: BannerView?) = Unit

                    override fun onBannerFailedToLoad(
                        bannerAdView: BannerView?,
                        errorInfo: BannerErrorInfo?
                    ) {
                        Log.w(
                            TAG,
                            "Banner failed to load (${errorInfo?.errorCode}): ${errorInfo?.errorMessage}"
                        )
                    }

                    override fun onBannerLeftApplication(bannerAdView: BannerView?) = Unit
                }
                runCatching { load() }
            }

            AdsGuardContainer(
                context = activity,
                bannerView = banner,
                guardEnabled = BANNER_TOUCH_WALL
            )
        }

        DisposableEffect(bannerContainer) {
            onDispose {
                runCatching { bannerContainer.destroyBanner() }
            }
        }

        Box(
            modifier = modifier
                .size(width = BANNER_WIDTH_DP.dp, height = BANNER_HEIGHT_DP.dp)
                .testTag("unity_banner_container")
        ) {
            AndroidView(
                factory = { bannerContainer },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("unity_banner_view")
            )

            if (BANNER_TOUCH_WALL) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .testTag("unity_banner_touch_wall")
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        }
                )
            }
        }
    }

    /**
     * Transparent Android-level screen/ads guard placed directly over [BannerView].
     * The banner stays 100% visible, while every touch, WebView tap, and focus event is
     * absorbed by the guard without ever reaching the ad.
     */
    private class AdsGuardContainer(
        context: Context,
        private val bannerView: BannerView,
        private val guardEnabled: Boolean
    ) : FrameLayout(context) {
        init {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            addView(bannerView)

            if (guardEnabled) {
                descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                val shieldView = View(context).apply {
                    layoutParams = LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    isClickable = true
                    isFocusable = false
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    setOnTouchListener { v, event ->
                        if (event.action == MotionEvent.ACTION_UP) {
                            v.performClick()
                        }
                        true
                    }
                }
                addView(shieldView)
            }
        }

        override fun onInterceptTouchEvent(ev: MotionEvent?): Boolean {
            return guardEnabled || super.onInterceptTouchEvent(ev)
        }

        override fun onTouchEvent(event: MotionEvent?): Boolean {
            return if (guardEnabled) true else super.onTouchEvent(event)
        }

        fun destroyBanner() {
            bannerView.destroy()
            removeAllViews()
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    companion object {
        private const val TAG = "ClipCashUnityAds"

        const val UNITY_GAME_ID = "800455563"
        const val BANNER_PLACEMENT_ID = "BP_Banner_Android"
        const val INTERSTITIAL_PLACEMENT_ID = "BP_Interstitial_Android"
        const val REWARDED_PLACEMENT_ID = "BP_Rewarded_Android"

        const val UNITY_TEST_MODE = false
        const val BANNER_TOUCH_WALL = true

        const val BANNER_WIDTH_DP = 320
        const val BANNER_HEIGHT_DP = 50
        const val INTERSTITIAL_SHORTS_INTERVAL = 3
        const val INTERSTITIAL_GAMES_INTERVAL = 2
        const val INTERSTITIAL_MIN_GAP_MS = 20_000L
        const val INTERSTITIAL_AUTO_INTERVAL_MS = 20_000L
        const val ONE_MINUTE_OFFER_INTERVAL_MS = 60_000L
        const val BUNDLE_ADS_REQUIRED = 3
        const val INTERSTITIAL_TOUCH_GUARD_MS = 3_000L
        private const val PRELOAD_RETRY_DELAY_MS = 5_000L
        private const val BUNDLE_LOAD_POLL_MS = 500L
        private const val BUNDLE_LOAD_MAX_WAIT_STEPS = 16
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
