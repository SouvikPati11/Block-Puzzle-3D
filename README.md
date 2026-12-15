# Block Puzzle 3D

A polished, offline-first single-player 3D block puzzle game for Android built with Kotlin, Jetpack Compose, a custom 3D isometric-perspective cube projection renderer, DataStore local persistence, and the official Unity Ads Android SDK.

## Architecture Decisions

1. **Native Android (Kotlin + Jetpack Compose + Custom 3D Projection) vs Unity Engine**:
   - Chosen: **Native Kotlin + Jetpack Compose + Hardware-Accelerated 3D Canvas Renderer**.
   - Rationale: Instant cold launch, small APK/AAB footprint, smooth 60fps 3D beveled cube shading with directional lighting and 3D particle bursts, clean MVVM separation, native DataStore persistence, direct Gradle CI/CD builds without headless Unity Editor licensing overhead, and deterministic JVM/Robolectric unit testing.
2. **Unity Ads SDK (`com.unity3d.ads:unity-ads:4.22.0`) vs Unity LevelPlay**:
   - Chosen: **Direct Unity Ads SDK (`4.22.0`)**.
   - Rationale: Unity LevelPlay is an ad mediation layer requiring multi-network adapters and waterfall/bidding dashboard setup. Because this project uses Unity exclusively without third-party mediation networks, the direct Unity Ads SDK provides lightweight, officially supported Banner, Interstitial, and Rewarded placements with zero adapter bloat.
3. **Target SDK & Play Compliance**:
   - Targets **Android 16 (API 36)** (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 24`), compliant with Google Play's August 2026 target API level mandate.
   - Zero Firebase, zero login/registration, zero backend server, and minimal permissions (`INTERNET` and `ACCESS_NETWORK_STATE` only for Unity Ads).

## Features

- **Classic Wooden 3D Edition**: Unified handcrafted walnut & oak aesthetic with beveled 3D wooden blocks, natural grain, studio highlights, and soft ambient shadows.
- **10x10 Wooden Board**: Large centered 3D frame with brass inlay trim, recessed oak sockets, clear cell boundaries, ghost placement preview, invalid drop indicator, and line-clear waves.
- **Tactile Drag & Drop**: Finger-lifted piece dragging so your thumb never obscures the drop target, plus 3D wooden chip particle bursts on row/column clears.
- **Scoring & Combos**: Placement points, multi-line clear bonuses, consecutive-turn combo multipliers, and a balanced Rewarded Continue mechanic (clears central 4x4 region while preserving score).
- **Offline Audio & Haptics**: Procedural `AudioTrack` sound effects and ambient chord music plus zero-permission haptic feedback.
- **Local Persistence**: DataStore saves Best Score, active unfinished board & tray, and Sound/Music/Vibration settings locally.

## Project Structure

- `app/src/main/java/com/example/game/model/` — `BoardEngine`, `BlockCatalog`, `ClassicWoodenTheme`
- `app/src/main/java/com/example/game/render/` — `Block3DRenderer` (3D wooden cube projection, carved board frame, ghost/invalid preview, 3D particles)
- `app/src/main/java/com/example/game/audio/` — `SoundEngine`, `HapticEngine`
- `app/src/main/java/com/example/game/storage/` — `GameStorageRepository`, `DataStoreGameStorage`
- `app/src/main/java/com/example/game/ads/` — `UnityAdsConfig`, `AdSessionTracker`, `UnityAdsController`, `UnityBannerSlot`
- `app/src/main/java/com/example/game/ui/` — `GameViewModel`, `HomeScreen`, `GameplayScreen`, `GameOverlays`
- `.github/workflows/` — `debug-apk.yml`, `release-apk.yml`, `release-aab.yml`

## Build Instructions

1. Configure `.env` (or AI Studio Secrets) using `.env.example` as a template.
2. Run tests:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
3. Build Debug APK:
   ```bash
   ./gradlew :app:assembleDebug
   ```
4. See `docs/UNITY_ADS_SETUP.md` and `docs/SIGNING_SETUP.md` for Unity Dashboard and Play Store release signing configuration.
