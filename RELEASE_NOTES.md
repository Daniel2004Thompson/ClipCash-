## ClipCash v10.0.0 (`ClipCash-v10.0.0.apk`)

### What's New
- **Instant Launch & No Blank White Screen:** Replaced the white launch window background with ClipCash's dark branded backdrop, moved Unity Ads SDK initialization out of `Application.onCreate()` until after the first UI frame draws, and switched large splash and logo assets to asynchronous off-thread decoding for near-instant startup.
- **Seamless Email Verification App Switching:** Preserved active sign-in, sign-up, and password-reset verification states across background switches and OS process recreation (`singleTop` launch mode, `SharingStarted.Eagerly`, `rememberSaveable` form inputs, and persisted pending verification state) so switching to your email app for a verification code and returning to ClipCash never shows a blank screen or loses your progress.
- **1080p HD Bonus Quests & Wallet UI:** Redesigned the Quests screen with a 1080p HD glossy Bonus Quests banner, `Daily` / `Weekly` / `Special` segmented tabs, vibrant gradient icon tiles, gold coin reward badges, and emerald progress and status pills, plus a matching My Wallet hero stats card, Virtual Coin Shop perk cards, and Activity Ledger.
- **Release Packaging:** Updated to `versionCode = 10` (`10.0.0`) with automated `ClipCash-v10.0.0.apk` builds on GitHub Actions and GitHub Releases.
