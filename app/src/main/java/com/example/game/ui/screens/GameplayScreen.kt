package com.example.game.ui.screens

import android.app.Activity
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.ads.AdsUiState
import com.example.game.model.BlockPiece
import com.example.game.model.BoardEngine
import com.example.game.model.CellOffset
import com.example.game.model.CompletedLines
import com.example.game.render.Block3DRenderer
import com.example.game.render.Block3DRenderer.drawBoard3D
import com.example.game.render.Block3DRenderer.drawPieceCentered3D
import com.example.game.render.BoardMetrics
import com.example.game.ui.GameUiState
import com.example.game.ui.components.ThemeAtmosphereBackground
import com.example.ui.theme.LocalGameTheme
import kotlinx.coroutines.delay

@Composable
fun GameplayScreen(
  uiState: GameUiState,
  adsState: AdsUiState,
  bannerView: View?,
  onPause: () -> Unit,
  onResume: () -> Unit,
  onRestart: () -> Unit,
  onHome: () -> Unit,
  onToggleSound: () -> Unit,
  onToggleMusic: () -> Unit,
  onToggleVibration: (View?) -> Unit,
  onPiecePickedUp: (View?) -> Unit,
  onInvalidDrop: () -> Unit,
  onTryPlacePiece: (Int, Int, Int, BoardMetrics?, View?) -> Boolean,
  onStepParticles: (Float) -> Unit,
  onClearFloatingBanner: (Long) -> Unit,
  onPlayAgain: (Activity?) -> Unit,
  onWatchRewardedRevive: (Activity?) -> Unit,
  onWatchRewardedBonus: (Activity?) -> Unit,
) {
  BackHandler(enabled = !uiState.isPaused && !uiState.showGameOverDialog) {
    onPause()
  }

  val theme = LocalGameTheme.current
  val view = LocalView.current

  var draggedTrayIndex by remember { mutableStateOf<Int?>(null) }
  var dragPointerRoot by remember { mutableStateOf(Offset.Zero) }
  var playfieldTopLeftRoot by remember { mutableStateOf(Offset.Zero) }
  var boardTopLeftRoot by remember { mutableStateOf(Offset.Zero) }
  var boardMetrics by remember { mutableStateOf<BoardMetrics?>(null) }
  val trayBounds = remember { mutableStateListOf<Rect?>(null, null, null) }

  val placeAnim = remember { Animatable(1f) }
  val flashAnim = remember { Animatable(0f) }

  LaunchedEffect(uiState.recentPlacedCells) {
    if (uiState.recentPlacedCells.isNotEmpty()) {
      placeAnim.snapTo(0f)
      placeAnim.animateTo(1f, animationSpec = tween(240))
    }
  }

  LaunchedEffect(uiState.floatingScoreBanner?.id) {
    val banner = uiState.floatingScoreBanner
    if (banner != null) {
      flashAnim.snapTo(1f)
      flashAnim.animateTo(0f, animationSpec = tween(320))
      delay(950)
      onClearFloatingBanner(banner.id)
    }
  }

  LaunchedEffect(uiState.particles.isNotEmpty()) {
    if (uiState.particles.isNotEmpty()) {
      var lastNanos = 0L
      while (uiState.particles.isNotEmpty()) {
        withFrameNanos { frameNanos ->
          if (lastNanos != 0L) {
            val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            onStepParticles(dt)
          }
          lastNanos = frameNanos
        }
      }
    }
  }

  val draggedPiece: BlockPiece? =
    draggedTrayIndex?.let { idx -> uiState.boardState.tray.getOrNull(idx) }

  val metricsSnapshot = boardMetrics
  val liftOffsetPx = (metricsSnapshot?.cellW ?: 64f) * 2.15f
  val liftedCenterRoot = Offset(dragPointerRoot.x, dragPointerRoot.y - liftOffsetPx)

  var ghostAnchor: CellOffset? = null
  var ghostValid = false
  var previewLines = CompletedLines(emptyList(), emptyList())

  if (draggedPiece != null && metricsSnapshot != null) {
    val centerInBoard = liftedCenterRoot - boardTopLeftRoot
    val candidate =
      Block3DRenderer.pieceCenterToAnchor(
        pieceCenterX = centerInBoard.x,
        pieceCenterY = centerInBoard.y,
        shape = draggedPiece.shape,
        metrics = metricsSnapshot,
      )
    if (candidate != null) {
      ghostAnchor = candidate
      ghostValid =
        BoardEngine.canPlace(
          cells = uiState.boardState.cells,
          shape = draggedPiece.shape,
          anchorRow = candidate.row,
          anchorCol = candidate.col,
        )
      if (ghostValid) {
        previewLines =
          BoardEngine.previewClearedLines(
            cells = uiState.boardState.cells,
            shape = draggedPiece.shape,
            anchorRow = candidate.row,
            anchorCol = candidate.col,
          )
      }
    }
  }

  ThemeAtmosphereBackground {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .widthIn(max = 600.dp)
          .align(Alignment.TopCenter),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // TOP HUD: Pause button, Score, Best Score
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(
          onClick = onPause,
          modifier =
            Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .clip(CircleShape)
              .background(
                Brush.verticalGradient(
                  colors = listOf(theme.surfaceCardLight, theme.surfaceCard),
                ),
              )
              .border(1.5.dp, theme.surfaceCardBorder.copy(alpha = 0.85f), CircleShape)
              .testTag("pause_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Pause,
            contentDescription = stringResource(R.string.title_paused),
            tint = theme.textPrimary,
          )
        }

        // Current Score Pill
        Column(
          modifier =
            Modifier
              .clip(RoundedCornerShape(18.dp))
              .background(
                Brush.verticalGradient(
                  colors = listOf(theme.surfaceCardLight, theme.surfaceCard),
                ),
              )
              .border(1.5.dp, theme.surfaceCardBorder.copy(alpha = 0.8f), RoundedCornerShape(18.dp))
              .padding(horizontal = 24.dp, vertical = 6.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = stringResource(R.string.label_score),
            style = MaterialTheme.typography.labelSmall,
            color = theme.textSecondary,
          )
          Text(
            text = uiState.boardState.score.toString(),
            style = MaterialTheme.typography.headlineMedium,
            color = theme.accentPrimary,
            modifier = Modifier.testTag("gameplay_score"),
          )
        }

        // Best Score Pill
        Row(
          modifier =
            Modifier
              .clip(RoundedCornerShape(18.dp))
              .background(
                Brush.verticalGradient(
                  colors = listOf(theme.surfaceCardLight, theme.surfaceCard),
                ),
              )
              .border(1.5.dp, theme.surfaceCardBorder.copy(alpha = 0.8f), RoundedCornerShape(18.dp))
              .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Filled.EmojiEvents,
            contentDescription = stringResource(R.string.label_best),
            tint = theme.accentPrimary,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = uiState.boardState.bestScore.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = theme.textPrimary,
            modifier = Modifier.testTag("gameplay_best_score"),
          )
        }
      }

      // Floating Combo / Line Clear Banner
      Box(
        modifier = Modifier.fillMaxWidth().height(30.dp),
        contentAlignment = Alignment.Center,
      ) {
        this@Column.AnimatedVisibility(
          visible = uiState.floatingScoreBanner != null,
          enter = scaleIn() + fadeIn(),
          exit = scaleOut() + fadeOut(),
        ) {
          val banner = uiState.floatingScoreBanner
          if (banner != null) {
            val comboText =
              if (banner.comboCount > 1) " • COMBO x${banner.comboCount}!" else ""
            val lineText =
              if (banner.linesCleared >= 2) " (${banner.linesCleared} LINES)" else ""
            Text(
              text = "+${banner.points}$lineText$comboText",
              style = MaterialTheme.typography.titleMedium,
              color = theme.accentPrimary,
              fontWeight = FontWeight.ExtraBold,
              modifier =
                Modifier
                  .clip(RoundedCornerShape(50))
                  .background(theme.surfaceCardLight)
                  .border(1.2.dp, theme.accentPrimary.copy(alpha = 0.8f), RoundedCornerShape(50))
                  .padding(horizontal = 16.dp, vertical = 3.dp),
            )
          }
        }
      }

      // CENTER & BOTTOM: Large Wooden 10x10 Board + Spacing + 3-Block Tray
      Box(
        modifier =
          Modifier
            .weight(1f)
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
              playfieldTopLeftRoot = coords.positionInRoot()
            }
            .pointerInput(uiState.boardState.tray, uiState.isPaused, uiState.showGameOverDialog) {
              if (uiState.isPaused || uiState.showGameOverDialog) return@pointerInput
              detectDragGestures(
                onDragStart = { localOffset ->
                  val rootPos = playfieldTopLeftRoot + localOffset
                  val hitIndex =
                    (0 until 3).firstOrNull { idx ->
                      val rect = trayBounds.getOrNull(idx)
                      val piece = uiState.boardState.tray.getOrNull(idx)
                      rect != null &&
                        piece != null &&
                        rect.inflate(22f).contains(rootPos)
                    }
                  if (hitIndex != null) {
                    draggedTrayIndex = hitIndex
                    dragPointerRoot = rootPos
                    onPiecePickedUp(view)
                  }
                },
                onDrag = { change, dragAmount ->
                  if (draggedTrayIndex != null) {
                    change.consume()
                    dragPointerRoot += dragAmount
                  }
                },
                onDragEnd = {
                  val idx = draggedTrayIndex
                  if (idx != null) {
                    val m = boardMetrics
                    val piece = uiState.boardState.tray.getOrNull(idx)
                    val anchor =
                      if (m != null && piece != null) {
                        val centerInBoard =
                          Offset(dragPointerRoot.x, dragPointerRoot.y - m.cellW * 2.15f) -
                            boardTopLeftRoot
                        Block3DRenderer.pieceCenterToAnchor(
                          centerInBoard.x,
                          centerInBoard.y,
                          piece.shape,
                          m,
                        )
                      } else {
                        null
                      }
                    if (anchor == null || !onTryPlacePiece(idx, anchor.row, anchor.col, m, view)) {
                      onInvalidDrop()
                    }
                  }
                  draggedTrayIndex = null
                },
                onDragCancel = {
                  draggedTrayIndex = null
                },
              )
            },
      ) {
        Column(
          modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 2.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          // Large Centered 3D Wooden 10x10 Board
          Canvas(
            modifier =
              Modifier
                .weight(0.71f)
                .fillMaxWidth()
                .onGloballyPositioned { coords ->
                  boardTopLeftRoot = coords.positionInRoot()
                  val w = coords.size.width.toFloat()
                  val h = coords.size.height.toFloat()
                  if (w > 0f && h > 0f) {
                    boardMetrics = Block3DRenderer.computeBoardMetrics(w, h)
                  }
                }
                .testTag("game_board_canvas"),
          ) {
            val m = boardMetrics ?: Block3DRenderer.computeBoardMetrics(size.width, size.height)
            drawBoard3D(
              cells = uiState.boardState.cells,
              metrics = m,
              ghostAnchor = ghostAnchor,
              ghostShape = draggedPiece?.shape,
              ghostMaterialId = draggedPiece?.materialId ?: 1,
              ghostValid = ghostValid,
              previewLines = previewLines,
              recentPlacedCells = uiState.recentPlacedCells,
              placeAnimProgress = placeAnim.value,
              clearedLineFlashRows = uiState.floatingScoreBanner?.clearedRows ?: emptyList(),
              clearedLineFlashCols = uiState.floatingScoreBanner?.clearedCols ?: emptyList(),
              particles = uiState.particles,
              flashAlpha = flashAnim.value,
            )
          }

          // Proper breathing space between the 3D wooden board and bottom tray
          Spacer(modifier = Modifier.height(14.dp))

          // Three Available Wooden Blocks Tray
          Row(
            modifier =
              Modifier
                .weight(0.24f)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                  Brush.verticalGradient(
                    colors = listOf(theme.surfaceCard, theme.boardBed),
                  ),
                )
                .border(1.5.dp, theme.surfaceCardBorder.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .testTag("block_tray_row"),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            for (idx in 0 until 3) {
              val piece = uiState.boardState.tray.getOrNull(idx)
              val isBeingDragged = draggedTrayIndex == idx
              val canFit =
                piece != null && BoardEngine.canPlaceAnywhere(uiState.boardState.cells, piece.shape)
              Box(
                modifier =
                  Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(theme.slotInnerShadow.copy(alpha = 0.55f))
                    .border(1.dp, theme.slotBorder.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                    .onGloballyPositioned { coords ->
                      trayBounds[idx] = coords.boundsInRoot()
                    }
                    .testTag("tray_slot_$idx"),
                contentAlignment = Alignment.Center,
              ) {
                if (piece != null && !isBeingDragged) {
                  Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                    drawPieceCentered3D(
                      shape = piece.shape,
                      materialId = piece.materialId,
                      boxSize = Size(size.width, size.height),
                      boxTopLeft = Offset.Zero,
                      alpha = if (canFit) 1f else 0.42f,
                    )
                  }
                }
              }
            }
          }
        }

        // Floating Dragged 3D Wooden Piece Layer
        if (draggedPiece != null && metricsSnapshot != null) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val localCenter = liftedCenterRoot - playfieldTopLeftRoot
            val boxW = draggedPiece.shape.cols * metricsSnapshot.cellW
            val boxH = draggedPiece.shape.rows * metricsSnapshot.cellH
            drawPieceCentered3D(
              shape = draggedPiece.shape,
              materialId = draggedPiece.materialId,
              boxSize = Size(boxW, boxH),
              boxTopLeft = Offset(localCenter.x - boxW / 2f, localCenter.y - boxH / 2f),
              fixedCellSize = metricsSnapshot.cellW,
              alpha = 0.97f,
              drawDropShadow = true,
            )
          }
        }
      }
    }

    if (uiState.isPaused) {
      PauseOverlay(
        uiState = uiState,
        onResume = onResume,
        onRestart = onRestart,
        onHome = onHome,
        onToggleSound = onToggleSound,
        onToggleMusic = onToggleMusic,
        onToggleVibration = onToggleVibration,
      )
    }

    if (uiState.showGameOverDialog) {
      GameOverOverlay(
        uiState = uiState,
        adsState = adsState,
        bannerView = bannerView,
        onPlayAgain = onPlayAgain,
        onHome = onHome,
        onWatchRewardedRevive = onWatchRewardedRevive,
        onWatchRewardedBonus = onWatchRewardedBonus,
      )
    }
  }
}
