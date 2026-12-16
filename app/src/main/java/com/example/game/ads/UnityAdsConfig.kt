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
  val missingOrInvalidFields: List<String>
    get() = buildList {
      val trimmedGameId = gameId.trim()
      val numericId = trimmedGameId.toLongOrNull()
      if (
        trimmedGameId.isEmpty() ||
          trimmedGameId == PLACEHOLDER_GAME_ID ||
          !trimmedGameId.all(Char::isDigit) ||
          numericId == null ||
          numericId <= 0L
      ) {
        add(KEY_GAME_ID)
      }
      if (bannerPlacementId.isBlank()) add(KEY_BANNER_ID)
      if (interstitialPlacementId.isBlank()) add(KEY_INTERSTITIAL_ID)
      if (rewardedPlacementId.isBlank()) add(KEY_REWARDED_ID)
    }

  val isConfigured: Boolean
    get() = missingOrInvalidFields.isEmpty()

  companion object {
    const val PLACEHOLDER_GAME_ID = "0000000"
    const val KEY_GAME_ID = "UNITY_GAME_ID_ANDROID"
    const val KEY_BANNER_ID = "UNITY_BANNER_AD_UNIT_ID"
    const val KEY_INTERSTITIAL_ID = "UNITY_INTERSTITIAL_AD_UNIT_ID"
    const val KEY_REWARDED_ID = "UNITY_REWARDED_AD_UNIT_ID"

    fun resolveTestMode(isDebugBuild: Boolean, envTestModeRaw: String): Boolean {
      val envTestMode = envTestModeRaw.trim().lowercase().toBooleanStrictOrNull() ?: true
      // Enforce Test Mode in debug builds and strictly enforce production mode in release builds
      // so test ad flags can never leak into a Google Play release.
      return if (isDebugBuild) {
        true
      } else {
        if (envTestMode) {
          runCatching {
            Log.w(
              "BlockPuzzle3DAds",
              "UNITY_TEST_MODE=true ignored in Release build; enforcing testMode=false.",
            )
          }
        }
        false
      }
    }

    fun fromBuildConfig(): UnityAdsConfig {
      return UnityAdsConfig(
        gameId = BuildConfig.UNITY_GAME_ID_ANDROID.trim().trim('"'),
        testMode = resolveTestMode(BuildConfig.DEBUG, BuildConfig.UNITY_TEST_MODE),
        bannerPlacementId = BuildConfig.UNITY_BANNER_AD_UNIT_ID.trim().trim('"'),
        interstitialPlacementId = BuildConfig.UNITY_INTERSTITIAL_AD_UNIT_ID.trim().trim('"'),
        rewardedPlacementId = BuildConfig.UNITY_REWARDED_AD_UNIT_ID.trim().trim('"'),
      )
    }
  }
}
