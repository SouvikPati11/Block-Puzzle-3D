package com.example.game.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.model.BlockCatalog
import com.example.game.model.BlockPiece
import com.example.game.model.BoardEngine
import com.example.game.model.BoardState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.gameDataStore: DataStore<Preferences> by preferencesDataStore(name = "block_puzzle_3d_prefs")

data class StoredAppState(
  val bestScore: Int = 0,
  val soundEnabled: Boolean = true,
  val musicEnabled: Boolean = true,
  val vibrationEnabled: Boolean = true,
  val savedBoard: BoardState? = null,
  val gamesSinceLastInterstitial: Int = 0,
)

interface GameStorageRepository {
  val appStateFlow: Flow<StoredAppState>
  suspend fun loadSnapshot(): StoredAppState
  suspend fun saveBestScore(bestScore: Int)
  suspend fun saveSettings(soundEnabled: Boolean, musicEnabled: Boolean, vibrationEnabled: Boolean)
  suspend fun saveBoardState(boardState: BoardState?)
  suspend fun saveGamesSinceInterstitial(count: Int)
}

class DataStoreGameStorage(private val context: Context) : GameStorageRepository {

  private object Keys {
    val BEST_SCORE = intPreferencesKey("best_score")
    val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
    val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
    val SAVED_CELLS = stringPreferencesKey("saved_cells")
    val SAVED_SCORE = intPreferencesKey("saved_score")
    val SAVED_COMBO = intPreferencesKey("saved_combo")
    val SAVED_STREAK = booleanPreferencesKey("saved_streak")
    val SAVED_REVIVED = booleanPreferencesKey("saved_revived")
    val SAVED_TRAY = stringPreferencesKey("saved_tray")
    val GAMES_SINCE_INTERSTITIAL = intPreferencesKey("games_since_interstitial")
  }

  override val appStateFlow: Flow<StoredAppState> =
    context.gameDataStore.data.map { prefs -> prefs.toStoredAppState() }

  override suspend fun loadSnapshot(): StoredAppState =
    context.gameDataStore.data.first().toStoredAppState()

  override suspend fun saveBestScore(bestScore: Int) {
    context.gameDataStore.edit { prefs ->
      val current = prefs[Keys.BEST_SCORE] ?: 0
      if (bestScore > current) {
        prefs[Keys.BEST_SCORE] = bestScore
      }
    }
  }

  override suspend fun saveSettings(
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    vibrationEnabled: Boolean,
  ) {
    context.gameDataStore.edit { prefs ->
      prefs[Keys.SOUND_ENABLED] = soundEnabled
      prefs[Keys.MUSIC_ENABLED] = musicEnabled
      prefs[Keys.VIBRATION_ENABLED] = vibrationEnabled
    }
  }

  override suspend fun saveBoardState(boardState: BoardState?) {
    context.gameDataStore.edit { prefs ->
      if (boardState == null || boardState.isGameOver) {
        prefs.remove(Keys.SAVED_CELLS)
        prefs.remove(Keys.SAVED_SCORE)
        prefs.remove(Keys.SAVED_COMBO)
        prefs.remove(Keys.SAVED_STREAK)
        prefs.remove(Keys.SAVED_REVIVED)
        prefs.remove(Keys.SAVED_TRAY)
      } else {
        prefs[Keys.SAVED_CELLS] = boardState.cells.joinToString(",")
        prefs[Keys.SAVED_SCORE] = boardState.score
        prefs[Keys.SAVED_COMBO] = boardState.comboCount
        prefs[Keys.SAVED_STREAK] = boardState.streakActive
        prefs[Keys.SAVED_REVIVED] = boardState.revivedThisRun
        prefs[Keys.SAVED_TRAY] = serializeTray(boardState.tray)
        val currentBest = prefs[Keys.BEST_SCORE] ?: 0
        if (boardState.bestScore > currentBest) {
          prefs[Keys.BEST_SCORE] = boardState.bestScore
        }
      }
    }
  }

  override suspend fun saveGamesSinceInterstitial(count: Int) {
    context.gameDataStore.edit { prefs ->
      prefs[Keys.GAMES_SINCE_INTERSTITIAL] = count
    }
  }

  private fun Preferences.toStoredAppState(): StoredAppState {
    val best = this[Keys.BEST_SCORE] ?: 0
    val sound = this[Keys.SOUND_ENABLED] ?: true
    val music = this[Keys.MUSIC_ENABLED] ?: true
    val vibration = this[Keys.VIBRATION_ENABLED] ?: true
    val gamesSinceInterstitial = this[Keys.GAMES_SINCE_INTERSTITIAL] ?: 0

    val cellsStr = this[Keys.SAVED_CELLS]
    val trayStr = this[Keys.SAVED_TRAY]
    val savedBoard =
      if (!cellsStr.isNullOrBlank() && !trayStr.isNullOrBlank()) {
        deserializeBoard(
          cellsStr = cellsStr,
          trayStr = trayStr,
          score = this[Keys.SAVED_SCORE] ?: 0,
          bestScore = best,
          comboCount = this[Keys.SAVED_COMBO] ?: 0,
          streakActive = this[Keys.SAVED_STREAK] ?: false,
          revived = this[Keys.SAVED_REVIVED] ?: false,
        )
      } else {
        null
      }

    return StoredAppState(
      bestScore = best,
      soundEnabled = sound,
      musicEnabled = music,
      vibrationEnabled = vibration,
      savedBoard = savedBoard,
      gamesSinceLastInterstitial = gamesSinceInterstitial,
    )
  }

  companion object {
    fun serializeTray(tray: List<BlockPiece?>): String =
      tray.joinToString("|") { piece ->
        if (piece == null) "null" else "${piece.shape.id}:${piece.materialId}"
      }

    fun deserializeTray(raw: String): List<BlockPiece?>? {
      val parts = raw.split("|")
      if (parts.size != 3) return null
      return parts.map { token ->
        if (token == "null") {
          null
        } else {
          val split = token.split(":")
          if (split.size != 2) return null
          val shape = BlockCatalog.findById(split[0]) ?: return null
          val matId = split[1].toIntOrNull()?.coerceIn(1, 6) ?: 1
          BlockPiece(
            instanceId = BoardEngine.nextPieceId(),
            shape = shape,
            materialId = matId,
          )
        }
      }
    }

    fun deserializeBoard(
      cellsStr: String,
      trayStr: String,
      score: Int,
      bestScore: Int,
      comboCount: Int,
      streakActive: Boolean,
      revived: Boolean,
    ): BoardState? {
      val cellTokens = cellsStr.split(",")
      if (cellTokens.size != BoardEngine.BOARD_SIZE * BoardEngine.BOARD_SIZE) return null
      val cells = cellTokens.map { it.toIntOrNull() ?: 0 }
      val tray = deserializeTray(trayStr) ?: return null
      val isGameOver = !BoardEngine.isAnyTrayPiecePlayable(cells, tray)
      if (isGameOver) return null
      return BoardState(
        cells = cells,
        score = score,
        bestScore = maxOf(bestScore, score),
        comboCount = comboCount,
        streakActive = streakActive,
        tray = tray,
        isGameOver = false,
        revivedThisRun = revived,
      )
    }
  }
}
