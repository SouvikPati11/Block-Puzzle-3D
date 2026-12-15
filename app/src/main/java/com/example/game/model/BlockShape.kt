package com.example.game.model

import kotlin.random.Random

data class CellOffset(val row: Int, val col: Int)

data class BlockShape(
  val id: String,
  val cells: List<CellOffset>,
  val weight: Int,
) {
  val rows: Int = (cells.maxOfOrNull { it.row } ?: 0) + 1
  val cols: Int = (cells.maxOfOrNull { it.col } ?: 0) + 1
}

data class BlockPiece(
  val instanceId: Long,
  val shape: BlockShape,
  val materialId: Int,
)

object BlockCatalog {
  val allShapes: List<BlockShape> =
    listOf(
      // Singles & Lines
      BlockShape("dot_1", listOf(CellOffset(0, 0)), weight = 8),
      BlockShape("line_h2", listOf(CellOffset(0, 0), CellOffset(0, 1)), weight = 10),
      BlockShape("line_v2", listOf(CellOffset(0, 0), CellOffset(1, 0)), weight = 10),
      BlockShape("line_h3", listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2)), weight = 9),
      BlockShape("line_v3", listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(2, 0)), weight = 9),
      BlockShape("line_h4", listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2), CellOffset(0, 3)), weight = 6),
      BlockShape("line_v4", listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(2, 0), CellOffset(3, 0)), weight = 6),
      BlockShape("line_h5", listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2), CellOffset(0, 3), CellOffset(0, 4)), weight = 4),
      BlockShape("line_v5", listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(2, 0), CellOffset(3, 0), CellOffset(4, 0)), weight = 4),

      // Squares & Rectangles
      BlockShape(
        "sq_2x2",
        listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(1, 0), CellOffset(1, 1)),
        weight = 11,
      ),
      BlockShape(
        "sq_3x3",
        listOf(
          CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2),
          CellOffset(1, 0), CellOffset(1, 1), CellOffset(1, 2),
          CellOffset(2, 0), CellOffset(2, 1), CellOffset(2, 2),
        ),
        weight = 4,
      ),
      BlockShape(
        "rect_2x3",
        listOf(
          CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2),
          CellOffset(1, 0), CellOffset(1, 1), CellOffset(1, 2),
        ),
        weight = 4,
      ),

      // Small L corners (3 cells)
      BlockShape("l_small_tl", listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(1, 0)), weight = 8),
      BlockShape("l_small_tr", listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(1, 1)), weight = 8),
      BlockShape("l_small_bl", listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(1, 1)), weight = 8),
      BlockShape("l_small_br", listOf(CellOffset(0, 1), CellOffset(1, 0), CellOffset(1, 1)), weight = 8),

      // Large L shapes (5 cells)
      BlockShape(
        "l_big_bl",
        listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(2, 0), CellOffset(2, 1), CellOffset(2, 2)),
        weight = 4,
      ),
      BlockShape(
        "l_big_br",
        listOf(CellOffset(0, 2), CellOffset(1, 2), CellOffset(2, 0), CellOffset(2, 1), CellOffset(2, 2)),
        weight = 4,
      ),
      BlockShape(
        "l_big_tl",
        listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2), CellOffset(1, 0), CellOffset(2, 0)),
        weight = 4,
      ),
      BlockShape(
        "l_big_tr",
        listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2), CellOffset(1, 2), CellOffset(2, 2)),
        weight = 4,
      ),

      // Tetrominoes (L, T, Z)
      BlockShape("t_down", listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2), CellOffset(1, 1)), weight = 7),
      BlockShape("t_up", listOf(CellOffset(0, 1), CellOffset(1, 0), CellOffset(1, 1), CellOffset(1, 2)), weight = 7),
      BlockShape("z_h", listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(1, 1), CellOffset(1, 2)), weight = 6),
      BlockShape("s_h", listOf(CellOffset(0, 1), CellOffset(0, 2), CellOffset(1, 0), CellOffset(1, 1)), weight = 6),
      BlockShape("j_right", listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(2, 0), CellOffset(2, 1)), weight = 6),
      BlockShape("l_left", listOf(CellOffset(0, 1), CellOffset(1, 1), CellOffset(2, 0), CellOffset(2, 1)), weight = 6),
    )

  private val totalWeight = allShapes.sumOf { it.weight }
  private val byIdMap = allShapes.associateBy { it.id }

  fun findById(id: String): BlockShape? = byIdMap[id]

  fun randomShape(random: Random = Random.Default): BlockShape {
    var target = random.nextInt(totalWeight)
    for (shape in allShapes) {
      target -= shape.weight
      if (target < 0) return shape
    }
    return allShapes.first()
  }

  fun randomTray(nextIdProvider: () -> Long, random: Random = Random.Default): List<BlockPiece> =
    List(3) {
      BlockPiece(
        instanceId = nextIdProvider(),
        shape = randomShape(random),
        materialId = random.nextInt(1, 7),
      )
    }
}
