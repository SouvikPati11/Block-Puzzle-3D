package com.example

import com.example.game.model.BlockCatalog
import com.example.game.model.BlockPiece
import com.example.game.model.BoardEngine
import com.example.game.model.BoardState
import com.example.game.model.PlacementResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardEngineTest {

  private fun piece(shapeId: String, materialId: Int = 1): BlockPiece =
    BlockPiece(
      instanceId = BoardEngine.nextPieceId(),
      shape = BlockCatalog.findById(shapeId)!!,
      materialId = materialId,
    )

  @Test
  fun validBlockPlacement_updatesBoardAndAwardsPlacementPoints() {
    val tray = listOf(piece("sq_2x2", 3), piece("dot_1", 1), piece("line_h2", 2))
    val state = BoardState(tray = tray)

    val result = BoardEngine.placePiece(state, trayIndex = 0, anchorRow = 2, anchorCol = 4)
    assertTrue(result is PlacementResult.Success)
    val success = result as PlacementResult.Success

    assertEquals(3, success.newState.cellAt(2, 4))
    assertEquals(3, success.newState.cellAt(2, 5))
    assertEquals(3, success.newState.cellAt(3, 4))
    assertEquals(3, success.newState.cellAt(3, 5))
    // 4 cells * 2 pts = 8
    assertEquals(8, success.pointsEarned)
    assertEquals(8, success.newState.score)
    assertEquals(null, success.newState.tray[0])
  }

  @Test
  fun invalidPlacement_outOfBoundsAndOverlapReturnInvalid() {
    val cells = MutableList(100) { 0 }
    cells[0 * 10 + 0] = 2 // occupied at (0,0)

    val tray = listOf(piece("sq_2x2", 1), piece("line_h3", 2), piece("dot_1", 3))
    val state = BoardState(cells = cells, tray = tray)

    // Overlaps (0,0)
    assertEquals(PlacementResult.Invalid, BoardEngine.placePiece(state, 0, 0, 0))
    // Out of bounds right edge (anchorCol = 9 for 2x2)
    assertEquals(PlacementResult.Invalid, BoardEngine.placePiece(state, 0, 0, 9))
    // Out of bounds negative
    assertEquals(PlacementResult.Invalid, BoardEngine.placePiece(state, 0, -1, 0))
    // Invalid tray slot
    assertEquals(PlacementResult.Invalid, BoardEngine.placePiece(state, 5, 4, 4))
  }

  @Test
  fun rowClearing_clearsFullRowAndAwardsLineBonus() {
    val cells = MutableList(100) { 0 }
    // Fill row 4 except columns 8 and 9
    for (c in 0 until 8) {
      cells[4 * 10 + c] = 1
    }
    val tray = listOf(piece("line_h2", 5), piece("dot_1", 2), piece("dot_1", 3))
    val state = BoardState(cells = cells, tray = tray)

    val result = BoardEngine.placePiece(state, 0, anchorRow = 4, anchorCol = 8) as PlacementResult.Success

    assertEquals(listOf(4), result.clearedRows)
    assertTrue(result.clearedCols.isEmpty())
    for (c in 0 until 10) {
      assertEquals(0, result.newState.cellAt(4, c))
    }
    // 2 cells * 2 = 4 placement + 20 single line bonus = 24
    assertEquals(24, result.pointsEarned)
    assertEquals(1, result.comboCount)
    assertTrue(result.newState.streakActive)
  }

  @Test
  fun columnClearing_andSimultaneousRowColumnMultiLineBonus() {
    val cells = MutableList(100) { 0 }
    // Fill row 0 except (0,0) and col 0 except (0,0)
    for (c in 1 until 10) cells[0 * 10 + c] = 2
    for (r in 1 until 10) cells[r * 10 + 0] = 4

    val tray = listOf(piece("dot_1", 1), piece("dot_1", 2), piece("dot_1", 3))
    val state = BoardState(cells = cells, tray = tray)

    val result = BoardEngine.placePiece(state, 0, anchorRow = 0, anchorCol = 0) as PlacementResult.Success
    assertEquals(listOf(0), result.clearedRows)
    assertEquals(listOf(0), result.clearedCols)
    // 1 cell * 2 = 2 placement + (2*20 + 1*2*15 = 70 multi-line bonus) = 72
    assertEquals(72, result.pointsEarned)
    assertEquals(70, result.lineBonusPoints)
    for (i in 0 until 10) {
      assertEquals(0, result.newState.cellAt(0, i))
      assertEquals(0, result.newState.cellAt(i, 0))
    }
  }

  @Test
  fun comboCalculation_incrementsOnConsecutiveClearsAndResetsOnMiss() {
    val cells = MutableList(100) { 0 }
    for (c in 0 until 9) cells[1 * 10 + c] = 1
    for (c in 0 until 9) cells[2 * 10 + c] = 1

    val tray = listOf(piece("dot_1", 1), piece("dot_1", 2), piece("dot_1", 3))
    val state0 = BoardState(cells = cells, tray = tray)

    // 1st clear -> combo 1
    val res1 = BoardEngine.placePiece(state0, 0, 1, 9) as PlacementResult.Success
    assertEquals(1, res1.comboCount)
    assertEquals(22, res1.pointsEarned)

    // 2nd consecutive clear -> combo 2 (+25 bonus)
    val res2 = BoardEngine.placePiece(res1.newState, 1, 2, 9) as PlacementResult.Success
    assertEquals(2, res2.comboCount)
    assertEquals(2 + 20 + 25, res2.pointsEarned)

    // 3rd move does NOT clear -> resets combo streak
    val res3 = BoardEngine.placePiece(res2.newState, 2, 8, 8) as PlacementResult.Success
    assertEquals(0, res3.comboCount)
    assertFalse(res3.newState.streakActive)
  }

  @Test
  fun gameOverDetection_triggersWhenNoTrayPieceFits() {
    // Checkerboard pattern leaving only 1x1 holes; 2x2 and 1x2 pieces cannot fit
    val cells =
      List(100) { idx ->
        val r = idx / 10
        val c = idx % 10
        if ((r + c) % 2 == 0) 1 else 0
      }.toMutableList()
    // Open one 1x2 slot at (0,0)-(0,1) so placing the final 1x2 leaves only isolated 1x1s
    cells[0 * 10 + 0] = 0
    cells[0 * 10 + 1] = 0
    // Prevent row 0 from clearing when (0,0)-(0,1) is placed by leaving (0,3) empty too,
    // wait: (0,3) is already 0 in checkerboard ((0+3)%2 == 1), and (0,2)=1, (0,4)=1!
    // Wait: (1,0) is 0 in checkerboard, so make (1,0)=1 and (1,1)=1 so 2x2 can't fit there.
    cells[1 * 10 + 0] = 1
    cells[1 * 10 + 1] = 1

    val tray = listOf(piece("line_h2", 2), piece("sq_2x2", 3), piece("line_v3", 4))
    val state = BoardState(cells = cells, tray = tray)

    assertFalse(BoardEngine.canPlaceAnywhere(cells, tray[1].shape))
    assertFalse(BoardEngine.canPlaceAnywhere(cells, tray[2].shape))

    val res = BoardEngine.placePiece(state, 0, anchorRow = 0, anchorCol = 0) as PlacementResult.Success
    assertTrue(res.newState.isGameOver)
  }

  @Test
  fun reviveBoard_clearsCenterAndPreservesScore() {
    val cells = MutableList(100) { 1 }
    val tray = listOf(piece("sq_2x2", 2), null, piece("line_h3", 3))
    val stuck = BoardState(cells = cells, score = 420, bestScore = 500, tray = tray, isGameOver = true)

    val revived = BoardEngine.reviveBoard(stuck)
    assertFalse(revived.isGameOver)
    assertTrue(revived.revivedThisRun)
    assertEquals(420, revived.score)
    assertEquals(500, revived.bestScore)
    // Center 4x4 is empty
    for (r in 3..6) {
      for (c in 3..6) {
        assertEquals(0, revived.cellAt(r, c))
      }
    }
  }
}
