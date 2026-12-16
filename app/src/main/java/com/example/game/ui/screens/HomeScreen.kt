package com.example.game.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.ads.AdsUiState
import com.example.game.ads.UnityBannerSlot
import com.example.game.model.BlockCatalog
import com.example.game.render.Block3DRenderer.drawPieceCentered3D
import com.example.game.ui.GameUiState
import com.example.game.ui.components.Tactile3DButton
import com.example.game.ui.components.ThemeAtmosphereBackground
import com.example.ui.theme.LocalGameTheme

@Composable
fun HomeScreen(
  uiState: GameUiState,
  adsState: AdsUiState,
  bannerView: android.view.View?,
  onPlayOrContinue: () -> Unit,
  onStartNewGame: () -> Unit,
  onOpenSettings: () -> Unit,
  onCloseSettings: () -> Unit,
  onToggleSound: () -> Unit,
  onToggleMusic: () -> Unit,
  onToggleVibration: (android.view.View?) -> Unit,
) {
  val theme = LocalGameTheme.current
  val view = LocalView.current

  ThemeAtmosphereBackground {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier =
          Modifier
            .weight(1f)
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Classic Wooden 3D Logo & Title Hero Card
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(190.dp)
              .clip(RoundedCornerShape(26.dp))
              .border(2.dp, theme.surfaceCardBorder.copy(alpha = 0.85f), RoundedCornerShape(26.dp)),
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_wooden_hero_3d_1797340981213),
            contentDescription = stringResource(R.string.app_name),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier =
              Modifier
                .fillMaxSize()
                .background(
                  Brush.verticalGradient(
                    colors =
                      listOf(
                        Color(0xFF1A0E07).copy(alpha = 0.16f),
                        Color(0xFF1A0E07).copy(alpha = 0.90f),
                      ),
                  ),
                ),
          )

          Row(
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            // Carved 3D Wooden Emblem next to Title
            Box(
              modifier =
                Modifier
                  .size(54.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(theme.boardBed)
                  .border(1.5.dp, theme.boardInlayTrim.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
              contentAlignment = Alignment.Center,
            ) {
              val emblemShape = BlockCatalog.findById("l_small_tl") ?: BlockCatalog.allShapes.first()
              Canvas(modifier = Modifier.size(40.dp)) {
                drawPieceCentered3D(
                  shape = emblemShape,
                  materialId = 1,
                  boxSize = Size(size.width, size.height),
                  boxTopLeft = Offset.Zero,
                )
              }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
              Text(
                text = stringResource(R.string.home_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = theme.accentPrimary,
              )
              Text(
                text = stringResource(R.string.home_title),
                style = MaterialTheme.typography.headlineMedium,
                color = theme.textPrimary,
                fontWeight = FontWeight.ExtraBold,
              )
            }
          }
        }

        // Carved Wooden Best Score Card
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(20.dp))
              .background(
                Brush.horizontalGradient(
                  colors = listOf(theme.surfaceCard, theme.surfaceCardLight),
                ),
              )
              .border(1.5.dp, theme.surfaceCardBorder.copy(alpha = 0.8f), RoundedCornerShape(20.dp))
              .padding(horizontal = 20.dp, vertical = 16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier =
                Modifier
                  .size(46.dp)
                  .clip(CircleShape)
                  .background(theme.accentPrimary.copy(alpha = 0.18f))
                  .border(1.dp, theme.accentPrimary.copy(alpha = 0.5f), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = stringResource(R.string.label_best),
                tint = theme.accentPrimary,
                modifier = Modifier.size(26.dp),
              )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
              Text(
                text = stringResource(R.string.label_best),
                style = MaterialTheme.typography.labelSmall,
                color = theme.textSecondary,
              )
              Text(
                text = uiState.boardState.bestScore.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = theme.textPrimary,
                modifier = Modifier.testTag("home_best_score"),
              )
            }
          }

          Text(
            text = "10×10",
            style = MaterialTheme.typography.labelLarge,
            color = theme.accentPrimary,
            modifier =
              Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(theme.boardBed)
                .border(1.dp, theme.surfaceCardBorder.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }

        // Large Play / Continue Buttons (NO Theme Selection button)
        if (uiState.hasSavedRun) {
          Tactile3DButton(
            text = stringResource(R.string.btn_continue_game),
            icon = Icons.Filled.PlayArrow,
            onClick = onPlayOrContinue,
            modifier = Modifier.fillMaxWidth(),
            containerColor = theme.accentPrimary,
            contentColor = theme.bgTop,
            testTag = "home_continue_button",
          )
          Tactile3DButton(
            text = stringResource(R.string.btn_new_game),
            icon = Icons.Filled.Refresh,
            onClick = onStartNewGame,
            modifier = Modifier.fillMaxWidth(),
            containerColor = theme.surfaceCardLight,
            contentColor = theme.textPrimary,
            testTag = "home_new_game_button",
          )
        } else {
          Tactile3DButton(
            text = stringResource(R.string.btn_play),
            icon = Icons.Filled.PlayArrow,
            onClick = onStartNewGame,
            modifier = Modifier.fillMaxWidth(),
            containerColor = theme.accentPrimary,
            contentColor = theme.bgTop,
            testTag = "home_play_button",
          )
        }

        // Sound Toggle, Music Toggle, and Settings Button
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          HomeActionPill(
            icon = if (uiState.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
            label = stringResource(R.string.label_sound),
            active = uiState.soundEnabled,
            onClick = onToggleSound,
            testTag = "home_sound_toggle",
            modifier = Modifier.weight(1f),
          )
          HomeActionPill(
            icon = if (uiState.musicEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
            label = stringResource(R.string.label_music),
            active = uiState.musicEnabled,
            onClick = onToggleMusic,
            testTag = "home_music_toggle",
            modifier = Modifier.weight(1f),
          )
          HomeActionPill(
            icon = Icons.Filled.Settings,
            label = stringResource(R.string.btn_settings),
            active = true,
            onClick = onOpenSettings,
            testTag = "home_settings_button",
            modifier = Modifier.weight(1f),
          )
        }
      }

      // Unity Banner Ad safely anchored at bottom away from controls
      UnityBannerSlot(
        adsUiState = adsState,
        bannerView = bannerView,
        modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
      )
    }

    if (uiState.showSettingsDialog) {
      SettingsOverlay(
        uiState = uiState,
        onDismiss = onCloseSettings,
        onToggleSound = onToggleSound,
        onToggleMusic = onToggleMusic,
        onToggleVibration = { onToggleVibration(view) },
      )
    }
  }
}

@Composable
private fun HomeActionPill(
  icon: ImageVector,
  label: String,
  active: Boolean,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val theme = LocalGameTheme.current
  val shape = RoundedCornerShape(18.dp)
  Column(
    modifier =
      modifier
        .defaultMinSize(minHeight = 68.dp)
        .clip(shape)
        .background(
          if (active) theme.surfaceCardLight else theme.boardBed.copy(alpha = 0.8f),
        )
        .border(
          width = 1.2.dp,
          color = if (active) theme.accentPrimary.copy(alpha = 0.7f) else theme.surfaceCardBorder.copy(alpha = 0.45f),
          shape = shape,
        )
        .clickable(onClick = onClick)
        .padding(vertical = 10.dp, horizontal = 8.dp)
        .testTag(testTag),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = if (active) theme.accentPrimary else theme.textSecondary.copy(alpha = 0.6f),
      modifier = Modifier.size(24.dp),
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = if (active) theme.textPrimary else theme.textSecondary.copy(alpha = 0.7f),
      textAlign = TextAlign.Center,
      maxLines = 1,
    )
  }
}
