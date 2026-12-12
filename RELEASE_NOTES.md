## ClipCash v10.0 (`ClipCash-v10.0.apk`)

### What's New
- **Instant Bright Launch (Zero Dark Flash):** Replaced the dark launch window background, system splash backdrop, and loading placeholder with ClipCash's bright Electric Blue branding so the app opens immediately into Frame 1 with zero dark flash.
- **1–2s Cold Start & Reopen Speed:** Deferred heavyweight ad SDK setup (`AdsSdkInitializer` / Chromium / WebView) out of process startup, moved networking, connectivity checks, and image pipeline initialization off the main thread, compressed large startup and banner assets to HD WebP, and added instant cached session routing for returning users.
- **Seamless Email Verification App Switching:** Preserved active sign-in, sign-up, and password-reset verification states across background switches and OS process recreation (`singleTop` launch mode, `SharingStarted.Eagerly`, `rememberSaveable` form inputs, and persisted pending verification state).
- **1080p HD Bonus Quests & Wallet UI:** Redesigned Quests with a 1080p HD glossy Bonus Quests banner, `Daily` / `Weekly` / `Special` segmented tabs, gradient icon tiles, twin gold coin badges, and emerald progress/status pills, alongside the My Wallet hero stats card, Virtual Coin Shop perks, and Activity Ledger.
- **Automated v10.0 GitHub Actions & Release:** Runs unit checks, verifies clean APK packaging, uploads `ClipCash-v10.0.apk` to Actions Artifacts, and publishes/updates the `v10.0` GitHub Release automatically on every push.
