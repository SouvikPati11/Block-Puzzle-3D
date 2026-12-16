package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.ads.UnityAdsController
import com.example.game.storage.DataStoreGameStorage
import com.example.game.ui.AppScreen
import com.example.game.ui.GameViewModel
import com.example.game.ui.screens.GameplayScreen
import com.example.game.ui.screens.HomeScreen
import com.example.ui.theme.BlockPuzzle3DTheme

class MainActivity : ComponentActivity() {

  private val viewModel: GameViewModel by viewModels {
    val storage = DataStoreGameStorage(applicationContext)
    val ads = UnityAdsController(applicationContext)
    GameViewModel.factory(storage, ads)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      BlockPuzzle3DApp(viewModel = viewModel)
    }
  }

  override fun onResume() {
    super.onResume()
    viewModel.onAppForegrounded()
  }

  override fun onPause() {
    super.onPause()
    viewModel.onAppBackgrounded()
  }
}

@Composable
fun BlockPuzzle3DApp(viewModel: GameViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val adsState by viewModel.adsState.collectAsStateWithLifecycle()
  val bannerView by viewModel.bannerView.collectAsStateWithLifecycle()

  BlockPuzzle3DTheme {
    Crossfade(
      targetState = uiState.currentScreen,
      animationSpec = tween(durationMillis = 220),
      label = "screen_crossfade",
    ) { screen ->
      when (screen) {
        AppScreen.HOME -> {
          HomeScreen(
            uiState = uiState,
            adsState = adsState,
            bannerView = bannerView,
            onPlayOrContinue = viewModel::continueSavedGame,
            onStartNewGame = viewModel::startNewGame,
            onOpenSettings = viewModel::openSettings,
            onCloseSettings = viewModel::closeSettings,
            onToggleSound = viewModel::toggleSound,
            onToggleMusic = viewModel::toggleMusic,
            onToggleVibration = viewModel::toggleVibration,
          )
        }

        AppScreen.GAMEPLAY -> {
          GameplayScreen(
            uiState = uiState,
            adsState = adsState,
            bannerView = bannerView,
            onPause = viewModel::pauseGame,
            onResume = viewModel::resumeGame,
            onRestart = viewModel::startNewGame,
            onHome = viewModel::goHome,
            onToggleSound = viewModel::toggleSound,
            onToggleMusic = viewModel::toggleMusic,
            onToggleVibration = viewModel::toggleVibration,
            onPiecePickedUp = viewModel::onPiecePickedUp,
            onInvalidDrop = viewModel::onPieceInvalidDrop,
            onTryPlacePiece = viewModel::tryPlacePiece,
            onStepParticles = viewModel::stepParticles,
            onClearFloatingBanner = viewModel::clearFloatingBanner,
            onPlayAgain = viewModel::onPlayAgain,
            onWatchRewardedRevive = viewModel::watchRewardedToContinue,
            onWatchRewardedBonus = viewModel::watchRewardedForBonus,
          )
        }
      }
    }
  }
}
