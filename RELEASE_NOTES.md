## ClipCash v11.0.0 (`ClipCash-v11.0.0.apk`)

### What's New
- **Immediate Splash Screen Launch (No Boxed Icon Flash):** Removed the Android 12+ centered card-box launcher icon overlay during startup and dismissed the OS splash overlay immediately so ClipCash opens straight onto the full-screen ClipCash splash screen on Frame 1.
- **Instant First-Frame Splash Artwork:** Switched the splash hero illustration to synchronous first-frame rendering using the optimized HD WebP asset so it appears instantly with zero blank delay, while preserving automatic recovery for active email verification flows.
- **Bright Electric Blue Launch Window:** Uses ClipCash's bright Electric Blue launch backdrop and disables forced dark mode so there is zero dark flash on app open.
- **Fast Cold Start & Reopen Performance:** Keeps Unity Ads SDK setup, networking, connectivity checks, and image loading off the startup critical path.
- **Automated v11.0.0 GitHub Actions & Release:** Runs unit tests, verifies clean APK packaging, uploads `ClipCash-v11.0.0.apk` to Actions Artifacts, and publishes/updates the `v11.0.0` GitHub Release automatically on every push.
