package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.game.model.BlockCatalog
import com.example.game.model.BlockPiece
import com.example.game.model.BoardEngine
import com.example.game.model.BoardState
import com.example.game.storage.DataStoreGameStorage
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GameStorageTest {

  @Test
  fun localStorage_persistsAndRestoresBestScoreSettingsAndBoard() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val storage = DataStoreGameStorage(context)

    storage.saveBestScore(1280)
    storage.saveSettings(soundEnabled = false, musicEnabled = true, vibrationEnabled = false)

    val cells = MutableList(100) { 0 }
    cells[0] = 2
    cells[15] = 4
    val tray =
      listOf(
        BlockPiece(BoardEngine.nextPieceId(), BlockCatalog.findById("sq_2x2")!!, 3),
        null,
        BlockPiece(BoardEngine.nextPieceId(), BlockCatalog.findById("line_h3")!!, 5),
      )
    val activeBoard =
      BoardState(
        cells = cells,
        score = 340,
        bestScore = 1280,
        comboCount = 2,
        streakActive = true,
        tray = tray,
        isGameOver = false,
        revivedThisRun = true,
      )
    storage.saveBoardState(activeBoard)

    val restored = DataStoreGameStorage(context).loadSnapshot()
    assertEquals(1280, restored.bestScore)
    assertEquals(false, restored.soundEnabled)
    assertEquals(true, restored.musicEnabled)
    assertEquals(false, restored.vibrationEnabled)

    val board = restored.savedBoard
    assertNotNull(board)
    assertEquals(340, board!!.score)
    assertEquals(2, board.comboCount)
    assertEquals(true, board.streakActive)
    assertEquals(true, board.revivedThisRun)
    assertEquals(2, board.cellAt(0, 0))
    assertEquals(4, board.cellAt(1, 5))
    assertEquals("sq_2x2", board.tray[0]?.shape?.id)
    assertNull(board.tray[1])
    assertEquals("line_h3", board.tray[2]?.shape?.id)
  }
}
