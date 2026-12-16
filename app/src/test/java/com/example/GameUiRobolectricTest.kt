package com.example

import android.app.Activity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.game.ads.AdsController
import com.example.game.ads.AdsUiState
import com.example.game.ads.UnityAdsConfig
import com.example.game.audio.HapticEngine
import com.example.game.audio.SoundEngine
import com.example.game.model.BoardState
import com.example.game.storage.GameStorageRepository
import com.example.game.storage.StoredAppState
import com.example.game.ui.GameViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GameUiRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  private class FakeStorage : GameStorageRepository {
    private val state = MutableStateFlow(StoredAppState(bestScore = 250))
    override val appStateFlow: Flow<StoredAppState> = state
    override suspend fun loadSnapshot(): StoredAppState = state.value
    override suspend fun saveBestScore(bestScore: Int) {
      state.value = state.value.copy(bestScore = maxOf(state.value.bestScore, bestScore))
    }
    override suspend fun saveSettings(
      soundEnabled: Boolean,
      musicEnabled: Boolean,
      vibrationEnabled: Boolean,
    ) {
      state.value =
        state.value.copy(
          soundEnabled = soundEnabled,
          musicEnabled = musicEnabled,
          vibrationEnabled = vibrationEnabled,
        )
    }
    override suspend fun saveBoardState(boardState: BoardState?) {
      state.value = state.value.copy(savedBoard = boardState)
    }
    override suspend fun saveGamesSinceInterstitial(count: Int) {
      state.value = state.value.copy(gamesSinceLastInterstitial = count)
    }
  }

  private class FakeAdsController : AdsController {
    override val uiState: StateFlow<AdsUiState> = MutableStateFlow(AdsUiState(isOnline = false))
    override val bannerView: StateFlow<android.view.View?> = MutableStateFlow(null)
    override val config: UnityAdsConfig =
      UnityAdsConfig("0000000", true, "Banner_Android", "Interstitial_Android", "Rewarded_Android")
    override fun syncPersistedGamesCount(count: Int) = Unit
    override fun currentGamesSinceInterstitial(): Int = 0
    override fun initializeIfPossible() = Unit
    override fun refreshConnectivity() = Unit
    override fun preloadBanner() = Unit
    override fun preloadRewarded() = Unit
    override fun preloadInterstitial() = Unit
    override fun onGameOverReached(): Boolean = false
    override fun showInterstitialIfEligible(activity: Activity, onClosed: () -> Unit) = onClosed()
    override fun showRewardedAd(
      activity: Activity,
      onRewardGranted: () -> Unit,
      onNotGranted: (String) -> Unit,
    ) = onNotGranted("Offline")
    override fun release() = Unit
  }

  @Test
  fun homeSettingsAndGameplayNavigationFlow_worksEndToEnd() {
    val vm =
      GameViewModel(
        storage = FakeStorage(),
        adsController = FakeAdsController(),
        soundEngine = SoundEngine(),
        hapticEngine = HapticEngine(),
      )

    composeTestRule.setContent {
      BlockPuzzle3DApp(viewModel = vm)
    }
    composeTestRule.waitForIdle()

    // Home Screen renders Best Score, Play, Sound/Music toggles, Settings, and NO Theme Selection
    composeTestRule.onNodeWithTag("home_best_score").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_play_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_sound_toggle").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_music_toggle").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_settings_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_themes_button").assertDoesNotExist()

    // Open Settings Dialog and close it
    composeTestRule.onNodeWithTag("home_settings_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_overlay").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_vibration_toggle").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_close_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    // Start Gameplay & verify 10x10 3D wooden board + 3 tray slots
    composeTestRule.onNodeWithTag("home_play_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("game_board_canvas").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tray_slot_0").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tray_slot_1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tray_slot_2").assertIsDisplayed()

    // Open Pause Overlay, test Restart, then return Home
    composeTestRule.onNodeWithTag("pause_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pause_overlay").assertIsDisplayed()
    composeTestRule.onNodeWithTag("pause_restart_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("game_board_canvas").assertIsDisplayed()

    // Place tray piece 0, return Home, and verify Continue Game appears
    composeTestRule.runOnIdle {
      vm.tryPlacePiece(0, 0, 0, null, null)
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pause_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pause_home_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("home_continue_button").performScrollTo().assertIsDisplayed()
  }
}
