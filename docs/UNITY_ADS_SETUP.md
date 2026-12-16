# Unity Ads Setup Guide

Block Puzzle 3D integrates the official **Unity Ads Android SDK (`com.unity3d.ads:unity-ads:4.22.0`)** using the current non-deprecated SDK APIs (`InitializationConfiguration`, `BannerAd`, `InterstitialAd`, `RewardedAd`) with lazy startup initialization, safe offline fallback, frequency-capped interstitials, and verified rewarded completion callbacks.

## 1. Manual Unity Dashboard Configuration

1. Sign in to the [Unity Cloud Dashboard](https://cloud.unity.com/) and open **Unity Ads Monetization**.
2. Create or select your **Block Puzzle 3D** project and enable **Google Play Store (Android)** monetization.
3. Copy your numeric **Android Game ID** (for example `5712345`).
   - Note: `0000000` in `.env.example` is a placeholder. Ads remain disabled in safe offline-compatible mode until a real numeric Android Game ID is provided via Secrets.
4. Under **Placements / Ad Units**, verify or create three Android Ad Units matching your configuration:
   - **Banner**: `Banner_Android` (`320x50` standard banner)
   - **Interstitial**: `Interstitial_Android`
   - **Rewarded**: `Rewarded_Android`
5. Keep **Test Mode** enabled in the Unity Dashboard while testing debug builds, and ensure live ad fill is enabled before releasing on Google Play.

## 2. Providing Credentials Without Hardcoding

Never commit real Game IDs or credentials into source code.

### AI Studio Secrets Panel
Set these variables in the AI Studio Secrets panel (matching `.env.example`):
- `UNITY_GAME_ID_ANDROID` (your numeric Android Game ID from Unity Dashboard)
- `UNITY_TEST_MODE` (`true` for testing, `false` for Play Store release)
- `UNITY_BANNER_AD_UNIT_ID` (default: `Banner_Android`)
- `UNITY_INTERSTITIAL_AD_UNIT_ID` (default: `Interstitial_Android`)
- `UNITY_REWARDED_AD_UNIT_ID` (default: `Rewarded_Android`)

### GitHub Actions Secrets
Add the same keys under **GitHub Repository Settings -> Secrets and variables -> Actions**:
- `UNITY_GAME_ID_ANDROID`
- `UNITY_BANNER_AD_UNIT_ID`
- `UNITY_INTERSTITIAL_AD_UNIT_ID`
- `UNITY_REWARDED_AD_UNIT_ID`

## 3. Build-Type Test Mode Safety

- **Debug builds (`BuildConfig.DEBUG == true`)**: `UnityAdsConfig` always enforces `testMode = true` so QA builds never generate invalid live ad traffic.
- **Release builds (`BuildConfig.DEBUG == false`)**: `UnityAdsConfig` always enforces `testMode = false` so test ad flags cannot accidentally ship to Google Play.

## 4. Ad Behavior Rules Implemented in Code

- **Lazy Startup**: Unity Ads `AdsSdkInitializer` is removed from cold-start auto-initialization in `AndroidManifest.xml` and invoked lazily only when a real Game ID is configured and the device is online.
- **Banner Ads (`BannerAd`)**: Preloaded once after initialization and displayed safely on the **Home Screen** and **Game Over Screen** inside system navigation safe areas without overlapping the 10x10 board or controls, and without reloading on screen transitions.
- **Interstitial Ads (`InterstitialAd`)**: Never shown at app launch or during gameplay. Shown only on Game Over -> Play Again transitions after at least 2 completed games (persisted across sessions via DataStore) and a 90-second cooldown.
- **Rewarded Ads (`RewardedAd`)**: Rewards (4x4 board revive or +150 bonus score) are granted **only** when `RewardedShowListener.onRewarded` fires or `onCompleted` returns `ShowFinishState.COMPLETED`. Skipped or failed ads never grant rewards.
- **Offline Safety**: When offline or unconfigured, gameplay runs 100% normally without blocking or fake ad UI, and automatically initializes/preloads ads once connectivity returns.
