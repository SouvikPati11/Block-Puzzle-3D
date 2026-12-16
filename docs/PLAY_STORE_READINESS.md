# Google Play Store Readiness & Compliance Checklist — Block Puzzle 3D

## 1. Android Compatibility & Native Libraries
- **Application ID**: `com.aistudio.blockpuzzle3d.vqmzrt` (preserve before/after Play launch; update only *prior* to the very first Play Store upload if publishing under a custom domain ID).
- **App Name**: `Block Puzzle 3D` (15 characters; no emojis, all-caps, or promotional buzzwords).
- **SDK Levels**: `compileSdk = 36` (`minorApiLevel = 1`), `targetSdk = 36` (Android 16), `minSdk = 24`. Compliant with Google Play's API 35/36 target SDK requirements.
- **16 KB Page-Size Compatibility**: Verified `PT_LOAD p_align=0x4000` (16 KB) on all packaged native libraries (`libandroidx.graphics.path.so`, `libdatastore_shared_counter.so`, `libunitycoherencenative.so`) across `arm64-v8a`, `armeabi-v7a`, `x86`, and `x86_64`, with `android:extractNativeLibs="false"`.
- **R8 Shrinking & Resource Shrinking**: Enabled in `release` builds (`isMinifyEnabled = true`, `isShrinkResources = true`).

## 2. Permissions Audit (Merged Manifest)
- **App-declared permissions**:
  - `android.permission.INTERNET` (Unity Ads SDK network requests)
  - `android.permission.ACCESS_NETWORK_STATE` (offline/online detection)
- **SDK-merged permissions (`com.unity3d.ads:unity-ads:4.22.0` & WorkManager)**:
  - `com.google.android.gms.permission.AD_ID`
  - `android.permission.ACCESS_ADSERVICES_TOPICS`
  - `android.permission.ACCESS_ADSERVICES_ATTRIBUTION`
  - `android.permission.WAKE_LOCK`, `android.permission.RECEIVE_BOOT_COMPLETED`, `android.permission.FOREGROUND_SERVICE`
- **Not requested**: No `POST_NOTIFICATIONS`, no location permissions, no camera/microphone, no `READ_EXTERNAL_STORAGE`/`READ_MEDIA_*`.

## 3. Google Play Console Declarations Required Before Submission
Because the app integrates `com.unity3d.ads:unity-ads:4.22.0`, do **not** declare "no data collected" in Play Console:

1. **Ads Declaration**:
   - Declare **Yes, my app contains ads**.
2. **Advertising ID (`AD_ID`) Declaration**:
   - Declare **Yes** (due to `com.google.android.gms.permission.AD_ID` merged by Unity Ads).
   - Purposes: **Advertising or marketing**, **Analytics**, and **Fraud prevention, security, and compliance**.
3. **Privacy Policy URL**:
   - Required by Google Play because the app uses Advertising ID and displays third-party ads. Host a public Privacy Policy covering Unity Ads data handling and link it in Play Console **App content -> Privacy policy**.
4. **Data Safety Form**:
   - **Game data (scores, settings, board state)**: Stored strictly **locally on device** via Jetpack DataStore; not transmitted to any developer server.
   - **Third-party SDK (`Unity Ads`)**: Collects/shares **App activity** (ad interactions), **Device or other IDs** (Advertising ID / App Set ID), and **App info and performance** (diagnostics/crash telemetry) encrypted in transit for **Advertising or marketing**, **Analytics**, and **Fraud prevention**.
5. **Target Audience & Age Rating**:
   - Complete the IARC Content Rating questionnaire (casual block puzzle with third-party ads).
   - If not configured for Google Play Families / COPPA child-directed ads, set target audience to **13+** (or **18+**); do not target under-13 children unless you explicitly configure Unity Ads child-directed / non-behavioral metadata and comply with Play Families Ad Program rules.
6. **EEA / UK / Switzerland Consent (CMP) & `app-ads.txt`**:
   - Before distributing in EEA/UK/CH with personalized ads, configure a Google-certified CMP (e.g., Google UMP / IAB TCF v2.2) or Unity GDPR consent metadata.
   - Publish `app-ads.txt` on your developer website domain for live Unity Ads monetization fill.

## 4. Release Signing & Artifacts
- Configure GitHub Secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) and Unity Secrets (`UNITY_GAME_ID_ANDROID`, `UNITY_BANNER_AD_UNIT_ID`, `UNITY_INTERSTITIAL_AD_UNIT_ID`, `UNITY_REWARDED_AD_UNIT_ID`).
- Run **Actions -> Build Signed Release AAB** to generate `app-release.aab` for Google Play Console upload.
- Upload `app/build/outputs/mapping/release/mapping.txt` to Play Console alongside the `.aab` for R8 crash deobfuscation.
