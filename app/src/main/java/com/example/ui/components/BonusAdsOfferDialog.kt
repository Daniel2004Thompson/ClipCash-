package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.CashEmerald
import com.example.ui.theme.CoinAmber
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CoralRed
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkCard
import com.example.ui.theme.DarkElevated
import com.example.ui.theme.DarkMidnight
import com.example.ui.theme.DarkTextMuted
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.InkNavy

@Composable
fun BonusAdsOfferDialog(
    adsCompleted: Int,
    totalAdsRequired: Int,
    bonusCoins: Int,
    isRunning: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onWatchAdsClick: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = {
            if (!isRunning) onDismiss()
        },
        properties = DialogProperties(
            dismissOnBackPress = !isRunning,
            dismissOnClickOutside = !isRunning
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .testTag("promo_40_coins_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = DarkCard,
            border = BorderStroke(1.2.dp, CoinGold.copy(alpha = 0.45f)),
            tonalElevation = 8.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF152754),
                                DarkCard,
                                DarkMidnight
                            )
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                if (!isRunning) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close 40 coins offer",
                            tint = DarkTextMuted
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = CoinGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, CoinGold.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Stars,
                                contentDescription = null,
                                tint = CoinGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "+$bonusCoins COINS BONUS OFFER",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                ),
                                color = CoinGold
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(CoinGold, CoinAmber)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+$bonusCoins",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = InkNavy
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = "Want $bonusCoins Bonus Coins?",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(6.dp))

                    val showStepProgress = isRunning || adsCompleted > 0

                    Text(
                        text = if (showStepProgress) {
                            "Finish all $totalAdsRequired ads to unlock $bonusCoins coins for your ClipCash wallet."
                        } else {
                            "Watch ads right now to unlock $bonusCoins bonus coins for your ClipCash wallet."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD6E2FF),
                        textAlign = TextAlign.Center
                    )

                    if (showStepProgress) {
                        Spacer(Modifier.height(18.dp))

                        // 3-step ad progress pills (revealed only after user taps Watch Ads)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            for (step in 1..totalAdsRequired) {
                                val isDone = adsCompleted >= step
                                val isCurrent = isRunning && adsCompleted + 1 == step
                                val bgColor = when {
                                    isDone -> CashEmerald.copy(alpha = 0.18f)
                                    isCurrent -> ElectricBlue.copy(alpha = 0.22f)
                                    else -> DarkElevated
                                }
                                val borderColor = when {
                                    isDone -> CashEmerald
                                    isCurrent -> ElectricBlue
                                    else -> DarkBorder
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(bgColor)
                                        .border(1.dp, borderColor, RoundedCornerShape(16.dp))
                                        .padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isDone -> CashEmerald
                                                    isCurrent -> ElectricBlue
                                                    else -> DarkBorder
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isDone) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Ad $step completed",
                                                tint = InkNavy,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else {
                                            Text(
                                                text = "$step",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = Color.White
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (isDone) "Done" else "Ad $step",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = if (isDone) CashEmerald else Color(0xFFD6E2FF)
                                    )
                                }
                            }
                        }
                    }

                    if (!statusMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = CashEmerald,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF7D241C),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFEE2E2),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    val remainingAds = (totalAdsRequired - adsCompleted).coerceAtLeast(0)
                    Button(
                        onClick = onWatchAdsClick,
                        enabled = !isRunning,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CashEmerald,
                            contentColor = InkNavy,
                            disabledContainerColor = CashEmerald.copy(alpha = 0.5f),
                            disabledContentColor = InkNavy
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("promo_watch_3_ads_button")
                    ) {
                        if (isRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = InkNavy,
                                strokeWidth = 2.4.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Playing Ad ${adsCompleted + 1} of $totalAdsRequired...",
                                fontWeight = FontWeight.ExtraBold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.PlayCircleFilled,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (adsCompleted == 0) {
                                    "Watch Ads for +$bonusCoins Coins"
                                } else {
                                    "Continue ($remainingAds Left) for +$bonusCoins Coins"
                                },
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    if (!isRunning) {
                        Spacer(Modifier.height(6.dp))
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("promo_dismiss_button")
                        ) {
                            Text(
                                text = if (adsCompleted > 0) "Cancel Offer" else "Maybe Later",
                                color = DarkTextMuted,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
