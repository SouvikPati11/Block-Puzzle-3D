# Unity Ads Setup Guide

Block Puzzle 3D integrates the official **Unity Ads Android SDK (`com.unity3d.ads:unity-ads:4.22.0`)** with safe offline fallback, frequency-capped interstitials, and verified rewarded completion callbacks.

## 1. Manual Unity Dashboard Configuration

1. Sign in to the [Unity Cloud Dashboard](https://cloud.unity.com/) and open **Unity Ads Monetization**.
2. Create a new Project (e.g., **Block Puzzle 3D**) and enable **Google Play Store (Android)** monetization.
3. Copy your numeric **Android Game ID** (for example `5712345`).
4. Under **Placements / Ad Units**, verify or create three Android Ad Units:
   - **Banner**: `Banner_Android` (320x50 standard banner)
   - **Interstitial**: `Interstitial_Android`
   - **Rewarded**: `Rewarded_Android`
5. Keep **Test Mode** enabled during development/QA (`UNITY_TEST_MODE=true`), and disable test mode (`UNITY_TEST_MODE=false`) in production release builds after verifying ad fill.

## 2. Providing Credentials Without Hardcoding

Never commit real Game IDs or credentials into source code.

### AI Studio Secrets Panel
Set these variables in the AI Studio Secrets panel (matching `.env.example`):
- `UNITY_GAME_ID_ANDROID`
- `UNITY_TEST_MODE` (`true` for testing, `false` for Play Store release)
- `UNITY_BANNER_AD_UNIT_ID` (`Banner_Android`)
- `UNITY_INTERSTITIAL_AD_UNIT_ID` (`Interstitial_Android`)
- `UNITY_REWARDED_AD_UNIT_ID` (`Rewarded_Android`)

### GitHub Actions Secrets
Add the same keys under **GitHub Repository Settings -> Secrets and variables -> Actions**:
- `UNITY_GAME_ID_ANDROID`
- `UNITY_BANNER_AD_UNIT_ID`
- `UNITY_INTERSTITIAL_AD_UNIT_ID`
- `UNITY_REWARDED_AD_UNIT_ID`

## 3. Ad Behavior Rules Implemented in Code

- **Banner Ads**: Displayed only on the Home Screen bottom bar away from gameplay controls, only when online & initialized.
- **Interstitial Ads**: Never shown at launch or during gameplay. Shown only on Game Over transitions after at least 2 completed games and a 90-second cooldown.
- **Rewarded Ads**: Rewards (4x4 board revive or +150 bonus score) are granted **only** when `IUnityAdsShowListener.onUnityAdsShowComplete` returns `UnityAdsShowCompletionState.COMPLETED`. Skipped or failed ads never grant rewards.
- **Offline Safety**: When offline or unconfigured, gameplay runs 100% normally without blocking or fake ad UI.
