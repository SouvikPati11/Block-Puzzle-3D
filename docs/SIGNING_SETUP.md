# Android Release Signing Setup Guide

To generate signed `app-release.apk` and `app-release.aab` artifacts via GitHub Actions without committing keystores or passwords to the repository:

## 1. Generate an Upload Keystore (Once)

```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias upload
```

Store `my-upload-key.jks` securely outside the repository (never commit `.jks` or `.keystore` files).

## 2. Base64-Encode the Keystore

On macOS / Linux:
```bash
base64 -w 0 my-upload-key.jks
```
(On macOS without `-w`: `base64 -i my-upload-key.jks | tr -d '\n'`)

## 3. Configure GitHub Repository Secrets

In GitHub: **Settings -> Secrets and variables -> Actions -> New repository secret**, add:

- `KEYSTORE_BASE64`: Base64 string from Step 2
- `KEYSTORE_PASSWORD`: Keystore password
- `KEY_ALIAS`: Key alias (e.g., `upload`)
- `KEY_PASSWORD`: Key password

## 4. Run Release Workflows

- Go to **Actions -> Build Release APK** -> **Run workflow** -> downloads `Block-Puzzle-3D-Release-APK`
- Go to **Actions -> Build Release AAB** -> **Run workflow** -> downloads `Block-Puzzle-3D-Release-AAB`
- **Actions -> Build Debug APK** downloads `Block-Puzzle-3D-Debug-APK`

If signing secrets or production Unity Ads secrets (`UNITY_GAME_ID_ANDROID`, `UNITY_BANNER_AD_UNIT_ID`, `UNITY_INTERSTITIAL_AD_UNIT_ID`, `UNITY_REWARDED_AD_UNIT_ID`) are missing or use test placeholders, the Release workflows fail cleanly with the missing secret names rather than falling back to a Debug build.

## 5. Package ID Note for Google Play

The current `applicationId` in `app/build.gradle.kts` is `com.aistudio.blockpuzzle3d.vqmzrt`. Before your initial Google Play Console upload, keep this consistent across builds or update `applicationId` prior to first store submission.
