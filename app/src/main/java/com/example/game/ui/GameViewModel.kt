package com.example.game.ui

import android.app.Activity
import android.view.View
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.game.ads.AdsController
import com.example.game.ads.AdsUiState
import com.example.game.audio.HapticEngine
import com.example.game.audio.SoundEngine
import com.example.game.model.BoardEngine
import com.example.game.model.BoardState
import com.example.game.model.CellOffset
import com.example.game.model.ClassicWoodenTheme
import com.example.game.model.ClearedCellInfo
import com.example.game.model.PlacementResult
import com.example.game.render.BoardMetrics
import com.example.game.render.Particle3D
import com.example.game.storage.GameStorageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class AppScreen {
  HOME,
  GAMEPLAY,
}

data class FloatingScoreBanner(
  val id: Long,
  val points: Int,
  val linesCleared: Int,
  val comboCount: Int,
  val clearedRows: List<Int> = emptyList(),
  val clearedCols: List<Int> = emptyList(),
)

data class GameUiState(
  val currentScreen: AppScreen = AppScreen.HOME,
  val boardState: BoardState = BoardEngine.createNewGame(),
  val hasSavedRun: Boolean = false,
  val soundEnabled: Boolean = true,
  val musicEnabled: Boolean = true,
  val vibrationEnabled: Boolean = true,
  val showSettingsDialog: Boolean = false,
  val isPaused: Boolean = false,
  val showGameOverDialog: Boolean = false,
  val isNewBestThisRun: Boolean = false,
  val bonusClaimedThisGameOver: Boolean = false,
  val recentPlacedCells: Set<CellOffset> = emptySet(),
  val particles: List<Particle3D> = emptyList(),
  val floatingScoreBanner: FloatingScoreBanner? = null,
  val transientNotice: String? = null,
  val bannerPlacementId: String = "Banner_Android",
)

class GameViewModel(
  private val storage: GameStorageRepository,
  private val adsController: AdsController,
  private val soundEngine: SoundEngine,
  private val hapticEngine: HapticEngine,
) : ViewModel() {

  private val _uiState =
    MutableStateFlow(
      GameUiState(
        bannerPlacementId = adsController.config.bannerPlacementId,
      ),
    )
  val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

  val adsState: StateFlow<AdsUiState> = adsController.uiState
  val bannerView: StateFlow<View?> = adsController.bannerView

  private var savedBoardSnapshot: BoardState? = null
  private var bannerSeq = 1L
  private var pendingInterstitialEligible = false

  init {
    viewModelScope.launch {
      val stored = storage.loadSnapshot()
      savedBoardSnapshot = stored.savedBoard
      soundEngine.soundEnabled = stored.soundEnabled
      soundEngine.musicEnabled = stored.musicEnabled
      hapticEngine.vibrationEnabled = stored.vibrationEnabled
      adsController.syncPersistedGamesCount(stored.gamesSinceLastInterstitial)

      _uiState.update { state ->
        state.copy(
          boardState = stored.savedBoard ?: BoardEngine.createNewGame(bestScore = stored.bestScore),
          hasSavedRun = stored.savedBoard != null,
          soundEnabled = stored.soundEnabled,
          musicEnabled = stored.musicEnabled,
          vibrationEnabled = stored.vibrationEnabled,
        )
      }
      adsController.initializeIfPossible()
    }
  }

  fun onAppForegrounded() {
    adsController.refreshConnectivity()
    val state = _uiState.value
    soundEngine.setMusicPlaying(
      active = state.musicEnabled && state.currentScreen == AppScreen.GAMEPLAY && !state.isPaused,
    )
  }

  fun onAppBackgrounded() {
    soundEngine.setMusicPlaying(false)
  }

  fun startNewGame() {
    soundEngine.playButton()
    pendingInterstitialEligible = false
    val best = _uiState.value.boardState.bestScore
    val fresh = BoardEngine.createNewGame(bestScore = best)
    savedBoardSnapshot = fresh
    _uiState.update {
      it.copy(
        currentScreen = AppScreen.GAMEPLAY,
        boardState = fresh,
        hasSavedRun = true,
        showSettingsDialog = false,
        isPaused = false,
        showGameOverDialog = false,
        isNewBestThisRun = false,
        bonusClaimedThisGameOver = false,
        recentPlacedCells = emptySet(),
        particles = emptyList(),
        floatingScoreBanner = null,
        transientNotice = null,
      )
    }
    soundEngine.setMusicPlaying(_uiState.value.musicEnabled)
    viewModelScope.launch { storage.saveBoardState(fresh) }
  }

  fun continueSavedGame() {
    soundEngine.playButton()
    val toResume = savedBoardSnapshot ?: return startNewGame()
    _uiState.update {
      it.copy(
        currentScreen = AppScreen.GAMEPLAY,
        boardState = toResume,
        showSettingsDialog = false,
        isPaused = false,
        showGameOverDialog = false,
        transientNotice = null,
      )
    }
    soundEngine.setMusicPlaying(_uiState.value.musicEnabled)
  }

  fun openSettings() {
    soundEngine.playButton()
    _uiState.update { it.copy(showSettingsDialog = true) }
  }

  fun closeSettings() {
    soundEngine.playButton()
    _uiState.update { it.copy(showSettingsDialog = false) }
  }

  fun pauseGame() {
    soundEngine.playButton()
    soundEngine.setMusicPlaying(false)
    _uiState.update { it.copy(isPaused = true) }
  }

  fun resumeGame() {
    soundEngine.playButton()
    _uiState.update { it.copy(isPaused = false) }
    soundEngine.setMusicPlaying(_uiState.value.musicEnabled)
  }

  fun goHome() {
    soundEngine.playButton()
    soundEngine.setMusicPlaying(false)
    val currentBoard = _uiState.value.boardState
    val hasActive =
      !currentBoard.isGameOver && (currentBoard.score > 0 || currentBoard.cells.any { it != 0 })
    savedBoardSnapshot = if (hasActive) currentBoard else null
    _uiState.update {
      it.copy(
        currentScreen = AppScreen.HOME,
        isPaused = false,
        showGameOverDialog = false,
        showSettingsDialog = false,
        hasSavedRun = hasActive,
        transientNotice = null,
      )
    }
    viewModelScope.launch {
      storage.saveBoardState(savedBoardSnapshot)
    }
  }

  fun toggleSound() {
    val next = !_uiState.value.soundEnabled
    soundEngine.soundEnabled = next
    if (next) soundEngine.playButton()
    _uiState.update { it.copy(soundEnabled = next) }
    saveCurrentSettings()
  }

  fun toggleMusic() {
    val next = !_uiState.value.musicEnabled
    soundEngine.musicEnabled = next
    soundEngine.playButton()
    val shouldPlay =
      next && _uiState.value.currentScreen == AppScreen.GAMEPLAY && !_uiState.value.isPaused
    soundEngine.setMusicPlaying(shouldPlay)
    _uiState.update { it.copy(musicEnabled = next) }
    saveCurrentSettings()
  }

  fun toggleVibration(view: View?) {
    val next = !_uiState.value.vibrationEnabled
    hapticEngine.vibrationEnabled = next
    if (next) hapticEngine.triggerTap(view)
    soundEngine.playButton()
    _uiState.update { it.copy(vibrationEnabled = next) }
    saveCurrentSettings()
  }

  fun onPiecePickedUp(view: View?) {
    soundEngine.playPickup()
    hapticEngine.triggerTap(view)
  }

  fun onPieceInvalidDrop() {
    soundEngine.playInvalid()
  }

  fun tryPlacePiece(
    trayIndex: Int,
    anchorRow: Int,
    anchorCol: Int,
    boardMetrics: BoardMetrics?,
    view: View?,
  ): Boolean {
    val current = _uiState.value
    val prevBest = current.boardState.bestScore
    val result = BoardEngine.placePiece(current.boardState, trayIndex, anchorRow, anchorCol)
    if (result !is PlacementResult.Success) {
      soundEngine.playInvalid()
      return false
    }

    val newState = result.newState
    val totalLines = result.clearedRows.size + result.clearedCols.size
    val newParticles =
      if (boardMetrics != null && result.clearedCells.isNotEmpty()) {
        buildParticlesForClearedCells(result.clearedCells, boardMetrics)
      } else {
        emptyList()
      }

    if (totalLines > 0) {
      soundEngine.playClear(totalLines, result.comboCount)
      hapticEngine.triggerClear(view)
    } else {
      soundEngine.playPlace()
      hapticEngine.triggerPlace(view)
    }

    val hitNewBest = newState.score > prevBest && newState.score > 0
    val banner =
      if (totalLines > 0 || result.comboCount > 1) {
        FloatingScoreBanner(
          id = bannerSeq++,
          points = result.pointsEarned,
          linesCleared = totalLines,
          comboCount = result.comboCount,
          clearedRows = result.clearedRows,
          clearedCols = result.clearedCols,
        )
      } else {
        null
      }

    savedBoardSnapshot = if (newState.isGameOver) null else newState

    _uiState.update { state ->
      state.copy(
        boardState = newState,
        hasSavedRun = !newState.isGameOver,
        recentPlacedCells = result.placedCells.toSet(),
        particles = state.particles + newParticles,
        floatingScoreBanner = banner ?: state.floatingScoreBanner,
        isNewBestThisRun = state.isNewBestThisRun || hitNewBest,
        showGameOverDialog = newState.isGameOver,
        transientNotice = null,
      )
    }

    if (newState.isGameOver) {
      soundEngine.playGameOver()
      soundEngine.setMusicPlaying(false)
      pendingInterstitialEligible = adsController.onGameOverReached()
    }

    viewModelScope.launch {
      storage.saveBestScore(newState.bestScore)
      storage.saveBoardState(savedBoardSnapshot)
      if (newState.isGameOver) {
        storage.saveGamesSinceInterstitial(adsController.currentGamesSinceInterstitial())
      }
    }

    return true
  }

  fun stepParticles(dtSeconds: Float) {
    val current = _uiState.value.particles
    if (current.isEmpty()) return
    val updated =
      current.mapNotNull { p ->
        val nextLife = p.life - dtSeconds * 1.6f
        if (nextLife <= 0f) {
          null
        } else {
          p.copy(
            x = p.x + p.vx * dtSeconds,
            y = p.y + p.vy * dtSeconds,
            z = (p.z + p.vz * dtSeconds).coerceAtLeast(0f),
            vz = p.vz - 520f * dtSeconds,
            life = nextLife,
          )
        }
      }
    _uiState.update { it.copy(particles = updated) }
  }

  fun clearFloatingBanner(bannerId: Long) {
    _uiState.update { state ->
      if (state.floatingScoreBanner?.id == bannerId) state.copy(floatingScoreBanner = null) else state
    }
  }

  fun onPlayAgain(activity: Activity?) {
    soundEngine.playButton()
    val shouldShowInterstitial =
      pendingInterstitialEligible &&
        adsState.value.isInterstitialLoaded &&
        adsState.value.isOnline
    pendingInterstitialEligible = false
    if (activity != null && shouldShowInterstitial) {
      adsController.showInterstitialIfEligible(activity) {
        viewModelScope.launch {
          storage.saveGamesSinceInterstitial(adsController.currentGamesSinceInterstitial())
        }
        startNewGame()
      }
      return
    }
    startNewGame()
  }

  fun watchRewardedToContinue(activity: Activity?) {
    if (activity == null || _uiState.value.boardState.revivedThisRun) return
    soundEngine.playButton()
    adsController.showRewardedAd(
      activity = activity,
      onRewardGranted = {
        val revived = BoardEngine.reviveBoard(_uiState.value.boardState)
        savedBoardSnapshot = revived
        _uiState.update {
          it.copy(
            boardState = revived,
            showGameOverDialog = false,
            hasSavedRun = true,
            transientNotice = "Board cleared! Keep playing!",
          )
        }
        soundEngine.setMusicPlaying(_uiState.value.musicEnabled)
        viewModelScope.launch { storage.saveBoardState(revived) }
      },
      onNotGranted = { message ->
        _uiState.update { it.copy(transientNotice = message) }
      },
    )
  }

  fun watchRewardedForBonus(activity: Activity?) {
    if (activity == null || _uiState.value.bonusClaimedThisGameOver) return
    soundEngine.playButton()
    adsController.showRewardedAd(
      activity = activity,
      onRewardGranted = {
        val currentBoard = _uiState.value.boardState
        val newScore = currentBoard.score + BONUS_REWARD_POINTS
        val newBest = maxOf(currentBoard.bestScore, newScore)
        val updated = currentBoard.copy(score = newScore, bestScore = newBest)
        _uiState.update {
          it.copy(
            boardState = updated,
            bonusClaimedThisGameOver = true,
            isNewBestThisRun = it.isNewBestThisRun || newScore > currentBoard.bestScore,
            transientNotice = "+$BONUS_REWARD_POINTS bonus points awarded!",
          )
        }
        viewModelScope.launch { storage.saveBestScore(newBest) }
      },
      onNotGranted = { message ->
        _uiState.update { it.copy(transientNotice = message) }
      },
    )
  }

  private fun saveCurrentSettings() {
    val s = _uiState.value
    viewModelScope.launch {
      storage.saveSettings(
        soundEnabled = s.soundEnabled,
        musicEnabled = s.musicEnabled,
        vibrationEnabled = s.vibrationEnabled,
      )
    }
  }

  private fun buildParticlesForClearedCells(
    clearedCells: List<ClearedCellInfo>,
    metrics: BoardMetrics,
  ): List<Particle3D> {
    val theme = ClassicWoodenTheme.spec
    val result = mutableListOf<Particle3D>()
    for (cell in clearedCells) {
      val cx = metrics.boardLeft + (cell.col + 0.5f) * metrics.cellW
      val cy = metrics.boardTop + (cell.row + 0.5f) * metrics.cellH
      val mat = theme.materialFor(cell.materialId)
      repeat(3) { idx ->
        val angle = Random.nextFloat() * (Math.PI * 2.0).toFloat()
        val speed = 80f + Random.nextFloat() * 195f
        result.add(
          Particle3D(
            x = cx,
            y = cy,
            z = 12f + idx * 4f,
            vx = cos(angle) * speed,
            vy = sin(angle) * speed - 42f,
            vz = 150f + Random.nextFloat() * 185f,
            size = metrics.cellW * (0.28f + Random.nextFloat() * 0.22f),
            material = mat,
            life = 1f,
            rotAngle = Random.nextFloat() * 360f,
          ),
        )
      }
    }
    return result
  }

  override fun onCleared() {
    super.onCleared()
    soundEngine.release()
    adsController.release()
  }

  companion object {
    const val BONUS_REWARD_POINTS = 150

    fun factory(
      storage: GameStorageRepository,
      adsController: AdsController,
    ): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return GameViewModel(
            storage = storage,
            adsController = adsController,
            soundEngine = SoundEngine(),
            hapticEngine = HapticEngine(),
          ) as T
        }
      }
  }
}
