package com.example

import com.example.game.ads.AdSessionTracker
import com.example.game.ads.RewardOutcome
import com.example.game.ads.UnityAdsConfig
import com.unity3d.ads.ShowFinishState
import com.unity3d.ads.UnityAds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdPolicyTest {

  @Test
  fun interstitialFrequencyCap_blocksFirstGameAndCooldownAndOffline() {
    var nowMs = 100_000L
    val tracker =
      AdSessionTracker(
        minGamesBetweenInterstitials = 2,
        minCooldownMs = 90_000L,
        clockMs = { nowMs },
      )

    // Launch / 0 games: never show
    assertFalse(tracker.shouldShowInterstitialOnGameOver(isAdLoaded = true, isOnline = true))

    // 1st game finished: below cap
    tracker.onGameFinished()
    assertFalse(tracker.shouldShowInterstitialOnGameOver(isAdLoaded = true, isOnline = true))

    // 2nd game finished: offline -> blocked
    tracker.onGameFinished()
    assertFalse(tracker.shouldShowInterstitialOnGameOver(isAdLoaded = true, isOnline = false))
    // Ad not loaded -> blocked
    assertFalse(tracker.shouldShowInterstitialOnGameOver(isAdLoaded = false, isOnline = true))
    // Online & loaded -> eligible!
    assertTrue(tracker.shouldShowInterstitialOnGameOver(isAdLoaded = true, isOnline = true))

    tracker.markInterstitialShown()
    assertEquals(0, tracker.gamesSinceInterstitial)

    // Even if 2 games finish quickly within 30s, cooldown blocks interstitial
    tracker.onGameFinished()
    tracker.onGameFinished()
    nowMs += 30_000L
    assertFalse(tracker.shouldShowInterstitialOnGameOver(isAdLoaded = true, isOnline = true))

    // After 90s cooldown expires, eligible again
    nowMs += 65_000L
    assertTrue(tracker.shouldShowInterstitialOnGameOver(isAdLoaded = true, isOnline = true))
  }

  @Test
  fun persistedCounterSync_hydratesPriorSessionCountSafely() {
    val tracker = AdSessionTracker(minGamesBetweenInterstitials = 2)
    tracker.syncPersistedCount(1)
    assertEquals(1, tracker.gamesSinceInterstitial)
    tracker.onGameFinished()
    assertTrue(tracker.shouldShowInterstitialOnGameOver(isAdLoaded = true, isOnline = true))
  }

  @Test
  fun rewardCompletion_onlyGrantsOnVerifiedCompletedState() {
    assertEquals(
      RewardOutcome.GRANTED,
      AdSessionTracker.evaluateShowFinishState(ShowFinishState.COMPLETED),
    )
    assertEquals(
      RewardOutcome.SKIPPED_OR_INCOMPLETE,
      AdSessionTracker.evaluateShowFinishState(ShowFinishState.SKIPPED),
    )
    assertEquals(
      RewardOutcome.SKIPPED_OR_INCOMPLETE,
      AdSessionTracker.evaluateShowFinishState(null),
    )
    @Suppress("DEPRECATION")
    assertEquals(
      RewardOutcome.GRANTED,
      AdSessionTracker.evaluateRewardCompletion(UnityAds.UnityAdsShowCompletionState.COMPLETED),
    )
    @Suppress("DEPRECATION")
    assertEquals(
      RewardOutcome.SKIPPED_OR_INCOMPLETE,
      AdSessionTracker.evaluateRewardCompletion(UnityAds.UnityAdsShowCompletionState.SKIPPED),
    )
  }

  @Test
  fun unityAdsConfig_treatsPlaceholderAndNonNumericAsUnconfigured() {
    val placeholder =
      UnityAdsConfig(
        gameId = UnityAdsConfig.PLACEHOLDER_GAME_ID,
        testMode = true,
        bannerPlacementId = "Banner_Android",
        interstitialPlacementId = "Interstitial_Android",
        rewardedPlacementId = "Rewarded_Android",
      )
    assertFalse(placeholder.isConfigured)
    assertFalse(placeholder.copy(gameId = "").isConfigured)
    assertFalse(placeholder.copy(gameId = "YOUR_GAME_ID").isConfigured)

    val real = placeholder.copy(gameId = "5712345")
    assertTrue(real.isConfigured)
  }
}
