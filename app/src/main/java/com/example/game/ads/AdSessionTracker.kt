package com.example.game.ads

import com.unity3d.ads.ShowFinishState
import com.unity3d.ads.UnityAds

enum class RewardOutcome {
  GRANTED,
  SKIPPED_OR_INCOMPLETE,
  FAILED_TO_SHOW,
}

/**
 * Pure, testable policy object controlling interstitial frequency capping
 * and verified reward completion rules.
 */
class AdSessionTracker(
  private val minGamesBetweenInterstitials: Int = 2,
  private val minCooldownMs: Long = 90_000L,
  initialGamesSinceInterstitial: Int = 0,
  private val clockMs: () -> Long = { System.currentTimeMillis() },
) {
  var gamesSinceInterstitial: Int = initialGamesSinceInterstitial.coerceAtLeast(0)
    private set

  private var lastInterstitialShownAtMs: Long = 0L

  fun syncPersistedCount(count: Int) {
    gamesSinceInterstitial = maxOf(gamesSinceInterstitial, count.coerceAtLeast(0))
  }

  fun onGameFinished() {
    gamesSinceInterstitial++
  }

  /**
   * Interstitials are never shown on launch, never during active gameplay,
   * and only at natural Game Over breaks when frequency cap & cooldown are satisfied.
   */
  fun shouldShowInterstitialOnGameOver(isAdLoaded: Boolean, isOnline: Boolean): Boolean {
    if (!isOnline || !isAdLoaded) return false
    if (gamesSinceInterstitial < minGamesBetweenInterstitials) return false
    val now = clockMs()
    if (lastInterstitialShownAtMs > 0L && (now - lastInterstitialShownAtMs) < minCooldownMs) {
      return false
    }
    return true
  }

  fun markInterstitialShown() {
    gamesSinceInterstitial = 0
    lastInterstitialShownAtMs = clockMs()
  }

  companion object {
    fun evaluateShowFinishState(state: ShowFinishState?): RewardOutcome =
      when (state) {
        ShowFinishState.COMPLETED -> RewardOutcome.GRANTED
        ShowFinishState.SKIPPED, null -> RewardOutcome.SKIPPED_OR_INCOMPLETE
      }

    @Suppress("DEPRECATION")
    fun evaluateRewardCompletion(state: UnityAds.UnityAdsShowCompletionState?): RewardOutcome =
      when (state) {
        UnityAds.UnityAdsShowCompletionState.COMPLETED -> RewardOutcome.GRANTED
        UnityAds.UnityAdsShowCompletionState.SKIPPED, null -> RewardOutcome.SKIPPED_OR_INCOMPLETE
      }
  }
}
