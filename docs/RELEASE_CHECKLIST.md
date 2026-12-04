# SightScope — Play Store Release Checklist

- [x] `applicationId`: `com.bhrikuty.sightscope`
- [x] `compileSdk = 36`, `targetSdk = 36`, `minSdk = 24`, Java 17
- [x] Release signing via `key.properties` + `sightscope-upload.jks` (gitignored)
- [x] R8 code shrinking + `isShrinkResources = true` + `mapping.txt`
- [x] `PACKAGE_USAGE_STATS` intentionally omitted for Play Store compliance (only optional `POST_NOTIFICATIONS` retained)
- [x] First-launch non-diagnostic Disclaimer Gate + non-diagnostic banners on every result screen
- [x] Separate Trends & Profile dimensions (never combined into a single score)
- [x] Adaptive launcher icon (`ic_launcher`, `ic_launcher_round`, `monochrome`) + `512×512` Play icon
- [x] Unit tests (`SightScopeUnitTests.kt`) verifying PPI calibration, 5-arcminute optotype sizing, staircase determinism, and trends
- [x] CI workflow (`.github/workflows/ci.yml`) + Play Release workflow (`.github/workflows/release-android.yml`)
- [x] Store graphics (`store-assets/play_icon_512.png`, `play_feature_1024x500.png`, 7 framed phone screenshots, 7"/10" tablet screenshots)
- [ ] Add GitHub Secrets (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`, `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON`) in `sanamsitoula/sightscope`
- [ ] Enable GitHub Pages for `docs/` so `docs/privacy.html` is live HTTPS
- [ ] Create `com.bhrikuty.sightscope` in Play Console, complete Health Apps declaration (educational self-assessment, non-medical), upload first `app-release.aab` manually once, and grant `dokodocs-play-release@bhrikuty.iam.gserviceaccount.com` access
