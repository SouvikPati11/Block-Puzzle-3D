package com.example.game.render

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.game.model.BlockShape
import com.example.game.model.CellOffset
import com.example.game.model.ClassicWoodenTheme
import com.example.game.model.CompletedLines
import com.example.game.model.CubeMaterial
import com.example.game.model.GameThemeSpec
import kotlin.math.roundToInt
import kotlin.math.sin

data class Particle3D(
  val x: Float,
  val y: Float,
  val z: Float,
  val vx: Float,
  val vy: Float,
  val vz: Float,
  val size: Float,
  val material: CubeMaterial,
  val life: Float,
  val rotAngle: Float,
)

data class BoardMetrics(
  val boardLeft: Float,
  val boardTop: Float,
  val cellW: Float,
  val cellH: Float,
  val boardWidth: Float,
  val boardHeight: Float,
  val extrudeX: Float,
  val extrudeY: Float,
)

object Block3DRenderer {

  fun computeBoardMetrics(canvasWidth: Float, canvasHeight: Float): BoardMetrics {
    // Generous board sizing so the 10x10 wooden board is large and prominent across screen sizes
    val availW = canvasWidth * 0.94f
    val availH = canvasHeight * 0.91f
    val cellW = minOf(availW / 10f, availH / (10f * 0.94f))
    val cellH = cellW * 0.94f
    val boardW = cellW * 10f
    val boardH = cellH * 10f
    val extrudeX = cellW * 0.16f
    val extrudeY = cellW * 0.25f
    val boardLeft = (canvasWidth - boardW) / 2f + extrudeX * 0.12f
    val boardTop = (canvasHeight - boardH) / 2f - extrudeY * 0.15f
    return BoardMetrics(
      boardLeft = boardLeft,
      boardTop = boardTop,
      cellW = cellW,
      cellH = cellH,
      boardWidth = boardW,
      boardHeight = boardH,
      extrudeX = extrudeX,
      extrudeY = extrudeY,
    )
  }

  /**
   * Maps a floating piece's visual center in board-canvas coordinates
   * to the nearest (anchorRow, anchorCol) on the 10x10 board.
   */
  fun pieceCenterToAnchor(
    pieceCenterX: Float,
    pieceCenterY: Float,
    shape: BlockShape,
    metrics: BoardMetrics,
  ): CellOffset? {
    val pieceWidth = shape.cols * metrics.cellW
    val pieceHeight = shape.rows * metrics.cellH
    val topLeftX = pieceCenterX - pieceWidth / 2f
    val topLeftY = pieceCenterY - pieceHeight / 2f

    val col = ((topLeftX - metrics.boardLeft) / metrics.cellW).roundToInt()
    val row = ((topLeftY - metrics.boardTop) / metrics.cellH).roundToInt()

    if (row < -2 || row > 10 || col < -2 || col > 10) return null
    return CellOffset(row, col)
  }

  fun DrawScope.drawBoard3D(
    cells: List<Int>,
    metrics: BoardMetrics,
    ghostAnchor: CellOffset?,
    ghostShape: BlockShape?,
    ghostMaterialId: Int,
    ghostValid: Boolean,
    previewLines: CompletedLines,
    recentPlacedCells: Set<CellOffset>,
    placeAnimProgress: Float,
    clearedLineFlashRows: List<Int>,
    clearedLineFlashCols: List<Int>,
    particles: List<Particle3D>,
    flashAlpha: Float,
  ) {
    val theme: GameThemeSpec = ClassicWoodenTheme.spec
    val framePad = metrics.cellW * 0.38f
    val slabLeft = metrics.boardLeft - framePad
    val slabTop = metrics.boardTop - framePad
    val slabW = metrics.boardWidth + framePad * 2f
    val slabH = metrics.boardHeight + framePad * 2f
    val slabDepthY = metrics.cellW * 0.44f
    val slabDepthX = metrics.cellW * 0.20f
    val outerCorner = CornerRadius(metrics.cellW * 0.42f)

    // 1. Soft multi-layered ambient shadow beneath the 3D wooden board slab
    drawRoundRect(
      color = Color.Black.copy(alpha = 0.24f),
      topLeft = Offset(slabLeft + slabDepthX * 1.9f, slabTop + slabDepthY * 1.85f),
      size = Size(slabW + 8f, slabH + 8f),
      cornerRadius = CornerRadius(metrics.cellW * 0.55f),
    )
    drawRoundRect(
      color = Color.Black.copy(alpha = 0.44f),
      topLeft = Offset(slabLeft + slabDepthX * 1.25f, slabTop + slabDepthY * 1.25f),
      size = Size(slabW, slabH),
      cornerRadius = outerCorner,
    )

    // 2. 3D Extruded Front & Right Walnut Frame Faces
    val frontFrame =
      Path().apply {
        moveTo(slabLeft + 10f, slabTop + slabH - 2f)
        lineTo(slabLeft + slabW - 10f, slabTop + slabH - 2f)
        lineTo(slabLeft + slabW + slabDepthX - 10f, slabTop + slabH + slabDepthY)
        lineTo(slabLeft + slabDepthX + 10f, slabTop + slabH + slabDepthY)
        close()
      }
    drawPath(
      path = frontFrame,
      brush =
        Brush.verticalGradient(
          colors = listOf(theme.boardRimFront, theme.boardRimRight),
          startY = slabTop + slabH,
          endY = slabTop + slabH + slabDepthY,
        ),
    )

    val rightFrame =
      Path().apply {
        moveTo(slabLeft + slabW - 2f, slabTop + 10f)
        lineTo(slabLeft + slabW + slabDepthX, slabTop + slabDepthY + 10f)
        lineTo(slabLeft + slabW + slabDepthX, slabTop + slabH + slabDepthY - 10f)
        lineTo(slabLeft + slabW - 2f, slabTop + slabH - 10f)
        close()
      }
    drawPath(
      path = rightFrame,
      brush =
        Brush.horizontalGradient(
          colors = listOf(theme.boardRimRight, Color(0xFF28160B)),
          startX = slabLeft + slabW,
          endX = slabLeft + slabW + slabDepthX,
        ),
    )

    // 3. Top Polished Wooden Outer Frame Surface
    drawRoundRect(
      brush =
        Brush.linearGradient(
          colors = listOf(theme.boardRimHighlight, theme.boardRimTop, theme.boardRimFront),
          start = Offset(slabLeft, slabTop),
          end = Offset(slabLeft + slabW, slabTop + slabH),
        ),
      topLeft = Offset(slabLeft, slabTop),
      size = Size(slabW, slabH),
      cornerRadius = outerCorner,
    )

    // Subtle wood grain lines across outer wooden bezel
    for (i in 0..3) {
      val yTop = slabTop + framePad * (0.28f + i * 0.18f)
      drawLine(
        color = theme.boardRimFront.copy(alpha = 0.28f),
        start = Offset(slabLeft + framePad * 0.8f, yTop),
        end = Offset(slabLeft + slabW - framePad * 0.8f, yTop),
        strokeWidth = 1.4f,
        cap = StrokeCap.Round,
      )
    }

    // Outer top-left catchlight & inner warm brass/maple inlay trim
    drawRoundRect(
      color = theme.boardRimHighlight.copy(alpha = 0.6f),
      topLeft = Offset(slabLeft, slabTop),
      size = Size(slabW, slabH),
      cornerRadius = outerCorner,
      style = Stroke(width = 2.2f),
    )

    val inlayPad = metrics.cellW * 0.16f
    drawRoundRect(
      color = theme.boardInlayTrim.copy(alpha = 0.42f),
      topLeft = Offset(metrics.boardLeft - inlayPad, metrics.boardTop - inlayPad),
      size = Size(metrics.boardWidth + inlayPad * 2f, metrics.boardHeight + inlayPad * 2f),
      cornerRadius = CornerRadius(metrics.cellW * 0.22f),
      style = Stroke(width = 1.6f),
    )

    // 4. Recessed Wooden Bed
    val bedPad = metrics.cellW * 0.10f
    drawRoundRect(
      color = theme.boardBed,
      topLeft = Offset(metrics.boardLeft - bedPad, metrics.boardTop - bedPad),
      size = Size(metrics.boardWidth + bedPad * 2f, metrics.boardHeight + bedPad * 2f),
      cornerRadius = CornerRadius(metrics.cellW * 0.18f),
    )

    // 5. Individual Recessed Wooden 10x10 Cells with clear boundaries
    val slotGap = metrics.cellW * 0.055f
    for (r in 0 until 10) {
      for (c in 0 until 10) {
        val sx = metrics.boardLeft + c * metrics.cellW + slotGap
        val sy = metrics.boardTop + r * metrics.cellH + slotGap
        val sw = metrics.cellW - slotGap * 2f
        val sh = metrics.cellH - slotGap * 2f
        val corner = CornerRadius(metrics.cellW * 0.13f)

        val isPreviewLine = r in previewLines.rows || c in previewLines.cols
        val isClearingFlash = flashAlpha > 0.01f && (r in clearedLineFlashRows || c in clearedLineFlashCols)

        // Outer carved socket boundary
        drawRoundRect(
          color = theme.slotBorder,
          topLeft = Offset(sx - 1f, sy - 1f),
          size = Size(sw + 2f, sh + 2f),
          cornerRadius = corner,
        )

        // Top-left recessed inner shadow
        drawRoundRect(
          color = theme.slotInnerShadow,
          topLeft = Offset(sx, sy),
          size = Size(sw, sh),
          cornerRadius = corner,
        )

        // Warm bottom-right catchlight inside socket
        drawRoundRect(
          color = theme.slotBevelLight.copy(alpha = 0.55f),
          topLeft = Offset(sx + 2.2f, sy + 2.6f),
          size = Size(sw - 2.6f, sh - 3.0f),
          cornerRadius = corner,
        )

        // Recessed oak slot floor
        drawRoundRect(
          color =
            when {
              isClearingFlash -> theme.accentPrimary.copy(alpha = 0.45f * flashAlpha + 0.35f)
              isPreviewLine -> theme.accentPrimary.copy(alpha = 0.30f)
              else -> theme.slotBase
            },
          topLeft = Offset(sx + 1.8f, sy + 2.4f),
          size = Size(sw - 3.4f, sh - 4.0f),
          cornerRadius = corner,
        )

        // Subtle grain line inside empty wooden cell for tactile craftsmanship
        if (!isPreviewLine && sw > 16f && (r + c) % 2 == 0) {
          drawLine(
            color = theme.slotInnerShadow.copy(alpha = 0.32f),
            start = Offset(sx + sw * 0.22f, sy + sh * 0.52f),
            end = Offset(sx + sw * 0.78f, sy + sh * 0.56f),
            strokeWidth = 1.1f,
            cap = StrokeCap.Round,
          )
        }

        if (isPreviewLine || isClearingFlash) {
          drawRoundRect(
            color = theme.accentPrimary.copy(alpha = if (isClearingFlash) flashAlpha else 0.9f),
            topLeft = Offset(sx, sy),
            size = Size(sw, sh),
            cornerRadius = corner,
            style = Stroke(width = 2.2f),
          )
        }
      }
    }

    // 6. Ghost Placement Preview (valid 3D wooden ghost OR clear invalid placement indicator)
    if (ghostAnchor != null && ghostShape != null) {
      val ghostMat = theme.materialFor(ghostMaterialId)
      for (offset in ghostShape.cells) {
        val r = ghostAnchor.row + offset.row
        val c = ghostAnchor.col + offset.col
        if (r in 0 until 10 && c in 0 until 10) {
          val sx = metrics.boardLeft + c * metrics.cellW + slotGap
          val sy = metrics.boardTop + r * metrics.cellH + slotGap
          val sw = metrics.cellW - slotGap * 2f
          val sh = metrics.cellH - slotGap * 2f
          val corner = CornerRadius(metrics.cellW * 0.13f)

          if (ghostValid) {
            drawWoodenCube3D(
              topLeft = Offset(sx, sy),
              cellW = sw,
              cellH = sh,
              extrudeX = metrics.extrudeX * 0.7f,
              extrudeY = metrics.extrudeY * 0.7f,
              material = ghostMat,
              seed = r * 17 + c * 31 + ghostMaterialId,
              alpha = 0.54f,
            )
          } else {
            // Clear invalid indicator: crimson warning fill + crisp border + X mark
            drawRoundRect(
              color = theme.dangerColor.copy(alpha = 0.42f),
              topLeft = Offset(sx, sy),
              size = Size(sw, sh),
              cornerRadius = corner,
            )
            drawRoundRect(
              color = Color(0xFFFF8A80),
              topLeft = Offset(sx, sy),
              size = Size(sw, sh),
              cornerRadius = corner,
              style = Stroke(width = 2.2f),
            )
            val m = sw * 0.28f
            drawLine(
              color = Color.White.copy(alpha = 0.85f),
              start = Offset(sx + m, sy + m),
              end = Offset(sx + sw - m, sy + sh - m),
              strokeWidth = 2.2f,
              cap = StrokeCap.Round,
            )
            drawLine(
              color = Color.White.copy(alpha = 0.85f),
              start = Offset(sx + sw - m, sy + m),
              end = Offset(sx + m, sy + sh - m),
              strokeWidth = 2.2f,
              cap = StrokeCap.Round,
            )
          }
        }
      }
    }

    // 7. Occupied 3D Wooden Blocks (painter's order: top-to-bottom, left-to-right)
    for (r in 0 until 10) {
      for (c in 0 until 10) {
        val matId = cells[r * 10 + c]
        if (matId != 0) {
          val isPreviewLine = r in previewLines.rows || c in previewLines.cols
          val mat = theme.materialFor(matId)
          val sx = metrics.boardLeft + c * metrics.cellW + slotGap
          val sy = metrics.boardTop + r * metrics.cellH + slotGap
          val sw = metrics.cellW - slotGap * 2f
          val sh = metrics.cellH - slotGap * 2f

          val isRecent = recentPlacedCells.contains(CellOffset(r, c))
          val scale =
            if (isRecent && placeAnimProgress < 1f) {
              // Subtle overshoot spring settle: 0.76 -> 1.05 -> 1.0
              val t = placeAnimProgress
              0.76f + 0.24f * t + 0.06f * sin(t * Math.PI.toFloat())
            } else {
              1f
            }

          val adjW = sw * scale
          val adjH = sh * scale
          val adjX = sx + (sw - adjW) / 2f
          val adjY = sy + (sh - adjH) / 2f

          // Soft ambient contact shadow cast on board below-right
          drawRoundRect(
            color = Color.Black.copy(alpha = 0.36f),
            topLeft = Offset(adjX + metrics.extrudeX * 0.25f, adjY + metrics.extrudeY * 0.24f),
            size = Size(adjW, adjH),
            cornerRadius = CornerRadius(metrics.cellW * 0.14f),
          )

          drawWoodenCube3D(
            topLeft = Offset(adjX, adjY),
            cellW = adjW,
            cellH = adjH,
            extrudeX = metrics.extrudeX,
            extrudeY = metrics.extrudeY,
            material = mat,
            seed = r * 17 + c * 31 + matId * 7,
            alpha = 1f,
            glowOutline = isPreviewLine,
          )
        }
      }
    }

    // 8. Line-Clear Golden Polish Sweep
    if (flashAlpha > 0.01f) {
      for (r in clearedLineFlashRows) {
        drawRoundRect(
          color = theme.accentPrimary.copy(alpha = flashAlpha * 0.38f),
          topLeft = Offset(metrics.boardLeft, metrics.boardTop + r * metrics.cellH),
          size = Size(metrics.boardWidth, metrics.cellH),
          cornerRadius = CornerRadius(metrics.cellW * 0.15f),
        )
      }
      for (c in clearedLineFlashCols) {
        drawRoundRect(
          color = theme.accentPrimary.copy(alpha = flashAlpha * 0.38f),
          topLeft = Offset(metrics.boardLeft + c * metrics.cellW, metrics.boardTop),
          size = Size(metrics.cellW, metrics.boardHeight),
          cornerRadius = CornerRadius(metrics.cellW * 0.15f),
        )
      }
    }

    // 9. 3D Wooden Shatter Particles
    for (p in particles) {
      val pAlpha = p.life.coerceIn(0f, 1f)
      val pSize = p.size * (0.45f + 0.55f * pAlpha)
      val screenX = p.x - pSize / 2f
      val screenY = p.y - p.z * 0.45f - pSize / 2f
      drawWoodenCube3D(
        topLeft = Offset(screenX, screenY),
        cellW = pSize,
        cellH = pSize * 0.92f,
        extrudeX = pSize * 0.18f,
        extrudeY = pSize * 0.26f,
        material = p.material,
        seed = p.rotAngle.toInt(),
        alpha = pAlpha,
      )
    }
  }

  /**
   * Renders a realistic 3D wooden cube with extruded front/right faces, chamfered bevel edges,
   * natural deterministic wood grain streaks, and soft studio top-left lighting.
   */
  fun DrawScope.drawWoodenCube3D(
    topLeft: Offset,
    cellW: Float,
    cellH: Float,
    extrudeX: Float,
    extrudeY: Float,
    material: CubeMaterial,
    seed: Int = 1,
    alpha: Float = 1f,
    glowOutline: Boolean = false,
  ) {
    val bx = topLeft.x
    val by = topLeft.y
    val tx = bx - extrudeX
    val ty = by - extrudeY
    val cornerR = CornerRadius(cellW * 0.15f)

    // Front extruded wood face with vertical shading gradient
    val frontFace =
      Path().apply {
        moveTo(tx + cellW * 0.06f, ty + cellH)
        lineTo(tx + cellW - cellW * 0.04f, ty + cellH)
        lineTo(bx + cellW - cellW * 0.04f, by + cellH)
        lineTo(bx + cellW * 0.06f, by + cellH)
        close()
      }
    drawPath(
      path = frontFace,
      brush =
        Brush.verticalGradient(
          colors =
            listOf(
              material.frontColor.copy(alpha = alpha),
              material.bevelDarkColor.copy(alpha = alpha),
            ),
          startY = ty + cellH,
          endY = by + cellH,
        ),
    )

    // Right extruded wood face with horizontal depth shading
    val rightFace =
      Path().apply {
        moveTo(tx + cellW, ty + cellH * 0.06f)
        lineTo(bx + cellW, by + cellH * 0.06f)
        lineTo(bx + cellW, by + cellH - cellH * 0.06f)
        lineTo(tx + cellW, ty + cellH - cellH * 0.06f)
        close()
      }
    drawPath(
      path = rightFace,
      brush =
        Brush.horizontalGradient(
          colors =
            listOf(
              material.rightColor.copy(alpha = alpha),
              material.bevelDarkColor.copy(alpha = alpha),
            ),
          startX = tx + cellW,
          endX = bx + cellW,
        ),
    )

    // Top lit wooden face
    drawRoundRect(
      brush =
        Brush.linearGradient(
          colors =
            listOf(
              material.highlightColor.copy(alpha = alpha),
              material.topColor.copy(alpha = alpha),
              material.frontColor.copy(alpha = alpha * 0.96f),
            ),
          start = Offset(tx, ty),
          end = Offset(tx + cellW, ty + cellH),
        ),
      topLeft = Offset(tx, ty),
      size = Size(cellW, cellH),
      cornerRadius = cornerR,
    )

    // Chamfered inner bevel panel for tactile solid wood block depth
    if (cellW > 13f) {
      val bevel = cellW * 0.11f
      drawRoundRect(
        color = material.highlightColor.copy(alpha = alpha * 0.34f),
        topLeft = Offset(tx + bevel * 0.7f, ty + bevel * 0.65f),
        size = Size((cellW - bevel * 1.4f).coerceAtLeast(1f), (cellH - bevel * 1.4f).coerceAtLeast(1f)),
        cornerRadius = CornerRadius(cellW * 0.10f),
        style = Stroke(width = 1.4f),
      )

      // Top-left studio satin highlight strip
      drawRoundRect(
        color = Color.White.copy(alpha = alpha * 0.22f),
        topLeft = Offset(tx + bevel * 1.1f, ty + bevel * 0.85f),
        size = Size((cellW - bevel * 2.2f).coerceAtLeast(1f), (cellH * 0.16f).coerceAtLeast(1f)),
        cornerRadius = CornerRadius(cellW * 0.07f),
      )

      // Deterministic natural wood grain curves
      val shift = ((seed % 5) - 2) * 0.025f
      for (i in 0..2) {
        val yFrac = 0.30f + i * 0.22f + shift
        val grainPath =
          Path().apply {
            val xStart = tx + cellW * 0.13f
            val xMid = tx + cellW * 0.50f
            val xEnd = tx + cellW * 0.87f
            val yStart = ty + cellH * yFrac
            val yCurve = ty + cellH * (yFrac + if (i % 2 == 0) 0.06f else -0.05f)
            moveTo(xStart, yStart)
            quadraticTo(xMid, yCurve, xEnd, yStart + cellH * 0.02f)
          }
        drawPath(
          path = grainPath,
          color = material.grainColor.copy(alpha = alpha * 0.34f),
          style = Stroke(width = 1.35f, cap = StrokeCap.Round),
        )
      }
    }

    // Crisp outer chamfer edge or golden clear-line preview glow
    drawRoundRect(
      color =
        if (glowOutline) {
          Color(0xFFFFF3C4).copy(alpha = alpha * 0.95f)
        } else {
          material.bevelDarkColor.copy(alpha = alpha * 0.55f)
        },
      topLeft = Offset(tx, ty),
      size = Size(cellW, cellH),
      cornerRadius = cornerR,
      style = Stroke(width = if (glowOutline) 2.6f else 1.2f),
    )
  }

  /**
   * Draws a 3D wooden polyomino piece centered inside a tray slot or floating under the player's finger.
   */
  fun DrawScope.drawPieceCentered3D(
    shape: BlockShape,
    materialId: Int,
    boxSize: Size,
    boxTopLeft: Offset = Offset.Zero,
    fixedCellSize: Float? = null,
    alpha: Float = 1f,
    drawDropShadow: Boolean = false,
  ) {
    val theme = ClassicWoodenTheme.spec
    val maxDim = maxOf(shape.rows, shape.cols, 2)
    val cellW = fixedCellSize ?: (minOf(boxSize.width, boxSize.height) * 0.78f / maxDim)
    val cellH = cellW * 0.94f
    val extrudeX = cellW * 0.16f
    val extrudeY = cellW * 0.25f

    val totalW = shape.cols * cellW
    val totalH = shape.rows * cellH
    val startX = boxTopLeft.x + (boxSize.width - totalW) / 2f + extrudeX * 0.4f
    val startY = boxTopLeft.y + (boxSize.height - totalH) / 2f + extrudeY * 0.4f
    val gap = cellW * 0.055f
    val mat = theme.materialFor(materialId)

    val sortedCells = shape.cells.sortedWith(compareBy({ it.row }, { it.col }))

    if (drawDropShadow) {
      for (cell in sortedCells) {
        val x = startX + cell.col * cellW + gap + cellW * 0.22f
        val y = startY + cell.row * cellH + gap + cellW * 0.42f
        drawRoundRect(
          color = Color.Black.copy(alpha = 0.34f * alpha),
          topLeft = Offset(x, y),
          size = Size(cellW - gap * 2f, cellH - gap * 2f),
          cornerRadius = CornerRadius(cellW * 0.15f),
        )
      }
    }

    for (cell in sortedCells) {
      val x = startX + cell.col * cellW + gap
      val y = startY + cell.row * cellH + gap
      drawWoodenCube3D(
        topLeft = Offset(x, y),
        cellW = cellW - gap * 2f,
        cellH = cellH - gap * 2f,
        extrudeX = extrudeX,
        extrudeY = extrudeY,
        material = mat,
        seed = (cell.row * 13 + cell.col * 29 + materialId * 11),
        alpha = alpha,
      )
    }
  }
}
