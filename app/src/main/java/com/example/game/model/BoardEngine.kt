package com.example.game.model

import kotlin.random.Random

data class ClearedCellInfo(
  val row: Int,
  val col: Int,
  val materialId: Int,
)

data class CompletedLines(
  val rows: List<Int>,
  val cols: List<Int>,
) {
  val totalLines: Int get() = rows.size + cols.size
  val hasAny: Boolean get() = totalLines > 0
}

data class BoardState(
  val cells: List<Int> = List(BOARD_SIZE * BOARD_SIZE) { 0 },
  val score: Int = 0,
  val bestScore: Int = 0,
  val comboCount: Int = 0,
  val streakActive: Boolean = false,
  val tray: List<BlockPiece?> = emptyList(),
  val isGameOver: Boolean = false,
  val revivedThisRun: Boolean = false,
) {
  companion object {
    const val BOARD_SIZE = 10
  }

  fun cellAt(row: Int, col: Int): Int = cells[row * BOARD_SIZE + col]
}

sealed class PlacementResult {
  data object Invalid : PlacementResult()

  data class Success(
    val newState: BoardState,
    val placedCells: List<CellOffset>,
    val clearedRows: List<Int>,
    val clearedCols: List<Int>,
    val clearedCells: List<ClearedCellInfo>,
    val pointsEarned: Int,
    val lineBonusPoints: Int,
    val comboCount: Int,
  ) : PlacementResult()
}

object BoardEngine {
  const val BOARD_SIZE = BoardState.BOARD_SIZE

  private var nextInstanceId = 1L

  fun nextPieceId(): Long = nextInstanceId++

  fun createNewGame(
    bestScore: Int = 0,
    random: Random = Random.Default,
  ): BoardState {
    val tray = BlockCatalog.randomTray(::nextPieceId, random)
    return BoardState(
      cells = List(BOARD_SIZE * BOARD_SIZE) { 0 },
      score = 0,
      bestScore = bestScore,
      comboCount = 0,
      streakActive = false,
      tray = tray,
      isGameOver = false,
      revivedThisRun = false,
    )
  }

  fun canPlace(
    cells: List<Int>,
    shape: BlockShape,
    anchorRow: Int,
    anchorCol: Int,
  ): Boolean {
    if (cells.size != BOARD_SIZE * BOARD_SIZE) return false
    for (offset in shape.cells) {
      val r = anchorRow + offset.row
      val c = anchorCol + offset.col
      if (r !in 0 until BOARD_SIZE || c !in 0 until BOARD_SIZE) return false
      if (cells[r * BOARD_SIZE + c] != 0) return false
    }
    return true
  }

  fun canPlaceAnywhere(cells: List<Int>, shape: BlockShape): Boolean {
    for (r in 0 until BOARD_SIZE) {
      for (c in 0 until BOARD_SIZE) {
        if (canPlace(cells, shape, r, c)) return true
      }
    }
    return false
  }

  fun isAnyTrayPiecePlayable(cells: List<Int>, tray: List<BlockPiece?>): Boolean =
    tray.any { piece -> piece != null && canPlaceAnywhere(cells, piece.shape) }

  fun findCompletedLines(cells: List<Int>): CompletedLines {
    val fullRows = mutableListOf<Int>()
    for (r in 0 until BOARD_SIZE) {
      var rowFull = true
      for (c in 0 until BOARD_SIZE) {
        if (cells[r * BOARD_SIZE + c] == 0) {
          rowFull = false
          break
        }
      }
      if (rowFull) fullRows.add(r)
    }

    val fullCols = mutableListOf<Int>()
    for (c in 0 until BOARD_SIZE) {
      var colFull = true
      for (r in 0 until BOARD_SIZE) {
        if (cells[r * BOARD_SIZE + c] == 0) {
          colFull = false
          break
        }
      }
      if (colFull) fullCols.add(c)
    }

    return CompletedLines(fullRows, fullCols)
  }

  fun previewClearedLines(
    cells: List<Int>,
    shape: BlockShape,
    anchorRow: Int,
    anchorCol: Int,
  ): CompletedLines {
    if (!canPlace(cells, shape, anchorRow, anchorCol)) return CompletedLines(emptyList(), emptyList())
    val temp = cells.toMutableList()
    for (offset in shape.cells) {
      temp[(anchorRow + offset.row) * BOARD_SIZE + (anchorCol + offset.col)] = 1
    }
    return findCompletedLines(temp)
  }

  fun placePiece(
    state: BoardState,
    trayIndex: Int,
    anchorRow: Int,
    anchorCol: Int,
    random: Random = Random.Default,
  ): PlacementResult {
    if (state.isGameOver) return PlacementResult.Invalid
    if (trayIndex !in state.tray.indices) return PlacementResult.Invalid
    val piece = state.tray[trayIndex] ?: return PlacementResult.Invalid
    if (!canPlace(state.cells, piece.shape, anchorRow, anchorCol)) {
      return PlacementResult.Invalid
    }

    val updatedCells = state.cells.toMutableList()
    val placedCoords = mutableListOf<CellOffset>()
    for (offset in piece.shape.cells) {
      val r = anchorRow + offset.row
      val c = anchorCol + offset.col
      updatedCells[r * BOARD_SIZE + c] = piece.materialId
      placedCoords.add(CellOffset(r, c))
    }

    val completed = findCompletedLines(updatedCells)
    val clearedSet = linkedSetOf<Pair<Int, Int>>()
    for (r in completed.rows) {
      for (c in 0 until BOARD_SIZE) {
        clearedSet.add(r to c)
      }
    }
    for (c in completed.cols) {
      for (r in 0 until BOARD_SIZE) {
        clearedSet.add(r to c)
      }
    }

    val clearedCellInfos =
      clearedSet.map { (r, c) ->
        ClearedCellInfo(r, c, updatedCells[r * BOARD_SIZE + c])
      }

    for ((r, c) in clearedSet) {
      updatedCells[r * BOARD_SIZE + c] = 0
    }

    val placementPoints = piece.shape.cells.size * 2
    val lineCount = completed.totalLines
    val newComboCount: Int
    val newStreakActive: Boolean
    val lineBonusPoints: Int

    if (lineCount > 0) {
      newComboCount = if (state.streakActive) state.comboCount + 1 else 1
      newStreakActive = true
      val multiLineBase = lineCount * 20 + (lineCount - 1) * lineCount * 15
      val comboBonus = if (newComboCount > 1) (newComboCount - 1) * 25 * lineCount else 0
      lineBonusPoints = multiLineBase + comboBonus
    } else {
      newComboCount = 0
      newStreakActive = false
      lineBonusPoints = 0
    }

    val pointsEarned = placementPoints + lineBonusPoints
    val newScore = state.score + pointsEarned
    val newBest = maxOf(state.bestScore, newScore)

    val nextTrayMutable = state.tray.toMutableList()
    nextTrayMutable[trayIndex] = null
    val finalTray: List<BlockPiece?> =
      if (nextTrayMutable.all { it == null }) {
        BlockCatalog.randomTray(::nextPieceId, random)
      } else {
        nextTrayMutable
      }

    val gameOver = !isAnyTrayPiecePlayable(updatedCells, finalTray)

    val newState =
      state.copy(
        cells = updatedCells,
        score = newScore,
        bestScore = newBest,
        comboCount = newComboCount,
        streakActive = newStreakActive,
        tray = finalTray,
        isGameOver = gameOver,
      )

    return PlacementResult.Success(
      newState = newState,
      placedCells = placedCoords,
      clearedRows = completed.rows,
      clearedCols = completed.cols,
      clearedCells = clearedCellInfos,
      pointsEarned = pointsEarned,
      lineBonusPoints = lineBonusPoints,
      comboCount = newComboCount,
    )
  }

  /**
   * Balanced Rewarded Continue mechanic: clears the central 4x4 zone so the player
   * gets breathing room while keeping their current score and remaining board challenge.
   */
  fun reviveBoard(state: BoardState, random: Random = Random.Default): BoardState {
    val cleared = state.cells.toMutableList()
    for (r in 3..6) {
      for (c in 3..6) {
        cleared[r * BOARD_SIZE + c] = 0
      }
    }
    var revivedTray = state.tray
    if (revivedTray.all { it == null } || !isAnyTrayPiecePlayable(cleared, revivedTray)) {
      // Ensure at least one playable shape exists by providing a fresh balanced tray if needed
      revivedTray =
        listOf(
          BlockPiece(nextPieceId(), BlockCatalog.findById("sq_2x2") ?: BlockCatalog.allShapes.first(), 2),
          BlockPiece(nextPieceId(), BlockCatalog.findById("line_h3") ?: BlockCatalog.allShapes.first(), 4),
          BlockPiece(nextPieceId(), BlockCatalog.randomShape(random), 1),
        )
    }
    return state.copy(
      cells = cleared,
      tray = revivedTray,
      isGameOver = !isAnyTrayPiecePlayable(cleared, revivedTray),
      revivedThisRun = true,
    )
  }
}
