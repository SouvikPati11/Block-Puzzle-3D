package com.example.game.ads

import com.example.BuildConfig

data class UnityAdsConfig(
  val gameId: String,
  val testMode: Boolean,
  val bannerPlacementId: String,
  val interstitialPlacementId: String,
  val rewardedPlacementId: String,
) {
  val isConfigured: Boolean
    get() = gameId.isNotBlank() && gameId != PLACEHOLDER_GAME_ID

  companion object {
    const val PLACEHOLDER_GAME_ID = "0000000"

    fun fromBuildConfig(): UnityAdsConfig =
      UnityAdsConfig(
        gameId = BuildConfig.UNITY_GAME_ID_ANDROID.trim(),
        testMode = BuildConfig.UNITY_TEST_MODE.trim().lowercase().toBooleanStrictOrNull() ?: true,
        bannerPlacementId = BuildConfig.UNITY_BANNER_AD_UNIT_ID.trim().ifEmpty { "Banner_Android" },
        interstitialPlacementId =
          BuildConfig.UNITY_INTERSTITIAL_AD_UNIT_ID.trim().ifEmpty { "Interstitial_Android" },
        rewardedPlacementId =
          BuildConfig.UNITY_REWARDED_AD_UNIT_ID.trim().ifEmpty { "Rewarded_Android" },
      )
  }
}
