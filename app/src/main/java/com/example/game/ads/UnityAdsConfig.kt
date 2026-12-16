package com.example.game.ads

import android.util.Log
import com.example.BuildConfig

data class UnityAdsConfig(
  val gameId: String,
  val testMode: Boolean,
  val bannerPlacementId: String,
  val interstitialPlacementId: String,
  val rewardedPlacementId: String,
) {
  val isConfigured: Boolean
    get() =
      gameId.isNotBlank() &&
        gameId != PLACEHOLDER_GAME_ID &&
        gameId.all(Char::isDigit) &&
        bannerPlacementId.isNotBlank() &&
        interstitialPlacementId.isNotBlank() &&
        rewardedPlacementId.isNotBlank()

  companion object {
    const val PLACEHOLDER_GAME_ID = "0000000"

    fun fromBuildConfig(): UnityAdsConfig {
      val envTestMode =
        BuildConfig.UNITY_TEST_MODE.trim().lowercase().toBooleanStrictOrNull() ?: true
      // Enforce Test Mode in debug builds and strictly enforce production mode in release builds
      // so test ad flags can never leak into a Google Play release.
      val effectiveTestMode =
        if (BuildConfig.DEBUG) {
          true
        } else {
          if (envTestMode) {
            Log.w(
              "BlockPuzzle3DAds",
              "UNITY_TEST_MODE=true ignored in Release build; enforcing testMode=false.",
            )
          }
          false
        }

      return UnityAdsConfig(
        gameId = BuildConfig.UNITY_GAME_ID_ANDROID.trim(),
        testMode = effectiveTestMode,
        bannerPlacementId = BuildConfig.UNITY_BANNER_AD_UNIT_ID.trim().ifEmpty { "Banner_Android" },
        interstitialPlacementId =
          BuildConfig.UNITY_INTERSTITIAL_AD_UNIT_ID.trim().ifEmpty { "Interstitial_Android" },
        rewardedPlacementId =
          BuildConfig.UNITY_REWARDED_AD_UNIT_ID.trim().ifEmpty { "Rewarded_Android" },
      )
    }
  }
}
