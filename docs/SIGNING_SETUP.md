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

- Go to **Actions -> Build Signed Release APK** -> **Run workflow** -> downloads `app-release-apk`
- Go to **Actions -> Build Signed Release AAB** -> **Run workflow** -> downloads `app-release-aab`

If signing secrets are not yet configured, both workflows automatically fall back to building `app-debug.apk` and report that release signing is pending.

## 5. Package ID Note for Google Play

The current `applicationId` in `app/build.gradle.kts` is `com.aistudio.blockpuzzle3d.vqmzrt`. Before your initial Google Play Console upload, you can update `applicationId` to your chosen Play Store package ID (such as `com.blockpuzzle3d.game`) if desired.
