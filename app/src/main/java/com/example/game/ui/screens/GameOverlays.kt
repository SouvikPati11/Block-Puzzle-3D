package com.example.game.ui.screens

import android.app.Activity
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.ads.AdsUiState
import com.example.game.ads.UnityBannerSlot
import com.example.game.ui.GameUiState
import com.example.game.ui.components.SettingToggleRow
import com.example.game.ui.components.Tactile3DButton
import com.example.ui.theme.LocalGameTheme

@Composable
fun SettingsOverlay(
  uiState: GameUiState,
  onDismiss: () -> Unit,
  onToggleSound: () -> Unit,
  onToggleMusic: () -> Unit,
  onToggleVibration: () -> Unit,
) {
  BackHandler(onBack = onDismiss)
  val theme = LocalGameTheme.current

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(Color(0xFF0D0703).copy(alpha = 0.78f))
        .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 440.dp)
          .fillMaxWidth()
          .clip(RoundedCornerShape(28.dp))
          .background(
            Brush.verticalGradient(
              colors = listOf(theme.surfaceCardLight, theme.bgTop),
            ),
          )
          .border(2.dp, theme.surfaceCardBorder, RoundedCornerShape(28.dp))
          .verticalScroll(rememberScrollState())
          .padding(22.dp)
          .testTag("settings_overlay"),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = stringResource(R.string.title_settings),
        style = MaterialTheme.typography.headlineMedium,
        color = theme.textPrimary,
      )

      SettingToggleRow(
        icon = if (uiState.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
        label = stringResource(R.string.label_sound),
        checked = uiState.soundEnabled,
        onCheckedChange = onToggleSound,
        testTag = "settings_sound_toggle",
      )
      SettingToggleRow(
        icon = if (uiState.musicEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
        label = stringResource(R.string.label_music),
        checked = uiState.musicEnabled,
        onCheckedChange = onToggleMusic,
        testTag = "settings_music_toggle",
      )
      SettingToggleRow(
        icon = Icons.Filled.Vibration,
        label = stringResource(R.string.label_vibration),
        checked = uiState.vibrationEnabled,
        onCheckedChange = onToggleVibration,
        testTag = "settings_vibration_toggle",
      )

      Text(
        text = stringResource(R.string.settings_offline_note),
        style = MaterialTheme.typography.bodyMedium,
        color = theme.textSecondary,
        textAlign = TextAlign.Center,
      )

      Tactile3DButton(
        text = stringResource(R.string.btn_close),
        icon = Icons.Filled.Check,
        onClick = onDismiss,
        modifier = Modifier.fillMaxWidth(),
        containerColor = theme.accentPrimary,
        contentColor = theme.bgTop,
        testTag = "settings_close_button",
      )
    }
  }
}

@Composable
fun PauseOverlay(
  uiState: GameUiState,
  onResume: () -> Unit,
  onRestart: () -> Unit,
  onHome: () -> Unit,
  onToggleSound: () -> Unit,
  onToggleMusic: () -> Unit,
  onToggleVibration: (View?) -> Unit,
) {
  BackHandler(onBack = onResume)

  val theme = LocalGameTheme.current
  val view = LocalView.current

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(Color(0xFF0D0703).copy(alpha = 0.78f))
        .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 440.dp)
          .fillMaxWidth()
          .clip(RoundedCornerShape(28.dp))
          .background(
            Brush.verticalGradient(
              colors = listOf(theme.surfaceCardLight, theme.bgTop),
            ),
          )
          .border(2.dp, theme.surfaceCardBorder, RoundedCornerShape(28.dp))
          .verticalScroll(rememberScrollState())
          .padding(20.dp)
          .testTag("pause_overlay"),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = stringResource(R.string.title_paused),
        style = MaterialTheme.typography.headlineMedium,
        color = theme.textPrimary,
      )

      Spacer(modifier = Modifier.height(2.dp))

      SettingToggleRow(
        icon = if (uiState.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
        label = stringResource(R.string.label_sound),
        checked = uiState.soundEnabled,
        onCheckedChange = onToggleSound,
        testTag = "pause_sound_toggle",
      )
      SettingToggleRow(
        icon = if (uiState.musicEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
        label = stringResource(R.string.label_music),
        checked = uiState.musicEnabled,
        onCheckedChange = onToggleMusic,
        testTag = "pause_music_toggle",
      )
      SettingToggleRow(
        icon = Icons.Filled.Vibration,
        label = stringResource(R.string.label_vibration),
        checked = uiState.vibrationEnabled,
        onCheckedChange = { onToggleVibration(view) },
        testTag = "pause_vibration_toggle",
      )

      Spacer(modifier = Modifier.height(4.dp))

      Tactile3DButton(
        text = stringResource(R.string.btn_resume),
        icon = Icons.Filled.PlayArrow,
        onClick = onResume,
        modifier = Modifier.fillMaxWidth(),
        containerColor = theme.accentPrimary,
        contentColor = theme.bgTop,
        testTag = "pause_resume_button",
      )
      Tactile3DButton(
        text = stringResource(R.string.btn_restart),
        icon = Icons.Filled.Refresh,
        onClick = onRestart,
        modifier = Modifier.fillMaxWidth(),
        containerColor = theme.accentSecondary,
        contentColor = theme.bgTop,
        testTag = "pause_restart_button",
      )
      Tactile3DButton(
        text = stringResource(R.string.btn_home),
        icon = Icons.Filled.Home,
        onClick = onHome,
        modifier = Modifier.fillMaxWidth(),
        containerColor = theme.surfaceCard,
        contentColor = theme.textPrimary,
        testTag = "pause_home_button",
      )
    }
  }
}

@Composable
fun GameOverOverlay(
  uiState: GameUiState,
  adsState: AdsUiState,
  bannerView: View?,
  onPlayAgain: (Activity?) -> Unit,
  onHome: () -> Unit,
  onWatchRewardedRevive: (Activity?) -> Unit,
  onWatchRewardedBonus: (Activity?) -> Unit,
) {
  BackHandler(onBack = onHome)

  val theme = LocalGameTheme.current
  val activity = LocalContext.current as? Activity
  val canShowRewarded = adsState.isConfigured && adsState.isOnline && adsState.isRewardedLoaded

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(Color(0xFF0D0703).copy(alpha = 0.82f))
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 24.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        modifier =
          Modifier
            .widthIn(max = 440.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
              Brush.verticalGradient(
                colors = listOf(theme.surfaceCardLight, theme.bgTop),
              ),
            )
            .border(2.dp, theme.surfaceCardBorder, RoundedCornerShape(28.dp))
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .testTag("game_over_overlay"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
      if (uiState.isNewBestThisRun) {
        Row(
          modifier =
            Modifier
              .clip(RoundedCornerShape(50))
              .background(theme.accentPrimary.copy(alpha = 0.2f))
              .border(1.dp, theme.accentPrimary, RoundedCornerShape(50))
              .padding(horizontal = 14.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Filled.EmojiEvents,
            contentDescription = null,
            tint = theme.accentPrimary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.msg_new_best),
            style = MaterialTheme.typography.labelSmall,
            color = theme.accentPrimary,
          )
        }
      }

      Text(
        text = stringResource(R.string.title_game_over),
        style = MaterialTheme.typography.headlineMedium,
        color = theme.textPrimary,
      )

      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(theme.boardBed)
            .border(1.2.dp, theme.surfaceCardBorder.copy(alpha = 0.75f), RoundedCornerShape(20.dp))
            .padding(vertical = 16.dp, horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = stringResource(R.string.label_score),
            style = MaterialTheme.typography.labelSmall,
            color = theme.textSecondary,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = uiState.boardState.score.toString(),
            style = MaterialTheme.typography.headlineMedium,
            color = theme.accentPrimary,
            modifier = Modifier.testTag("gameover_final_score"),
          )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = stringResource(R.string.label_best),
            style = MaterialTheme.typography.labelSmall,
            color = theme.textSecondary,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = uiState.boardState.bestScore.toString(),
            style = MaterialTheme.typography.headlineMedium,
            color = theme.accentSecondary,
            modifier = Modifier.testTag("gameover_best_score"),
          )
        }
      }

      if (!uiState.boardState.revivedThisRun && canShowRewarded) {
        Tactile3DButton(
          text = stringResource(R.string.btn_revive_ad),
          icon = Icons.Filled.PlayCircle,
          onClick = { onWatchRewardedRevive(activity) },
          modifier = Modifier.fillMaxWidth(),
          containerColor = Color(0xFF6B8E4E),
          contentColor = Color.White,
          testTag = "gameover_revive_ad_button",
        )
      }

      if (!uiState.bonusClaimedThisGameOver && canShowRewarded) {
        Tactile3DButton(
          text = stringResource(R.string.btn_bonus_ad),
          icon = Icons.Filled.Stars,
          onClick = { onWatchRewardedBonus(activity) },
          modifier = Modifier.fillMaxWidth(),
          containerColor = theme.accentSecondary,
          contentColor = theme.bgTop,
          testTag = "gameover_bonus_ad_button",
        )
      }

      if (!canShowRewarded && (!adsState.isOnline || !adsState.isConfigured)) {
        Text(
          text = stringResource(R.string.msg_offline_ads),
          style = MaterialTheme.typography.bodyMedium,
          color = theme.textSecondary,
          textAlign = TextAlign.Center,
        )
      }

      if (!uiState.transientNotice.isNullOrBlank()) {
        Text(
          text = uiState.transientNotice,
          style = MaterialTheme.typography.bodyMedium,
          color = theme.accentPrimary,
          fontWeight = FontWeight.SemiBold,
          textAlign = TextAlign.Center,
        )
      }

      Tactile3DButton(
        text = stringResource(R.string.btn_play_again),
        icon = Icons.Filled.Refresh,
        onClick = { onPlayAgain(activity) },
        modifier = Modifier.fillMaxWidth(),
        containerColor = theme.accentPrimary,
        contentColor = theme.bgTop,
        testTag = "gameover_play_again_button",
      )

      Tactile3DButton(
        text = stringResource(R.string.btn_home),
        icon = Icons.Filled.Home,
        onClick = onHome,
        modifier = Modifier.fillMaxWidth(),
        containerColor = theme.surfaceCard,
        contentColor = theme.textPrimary,
        testTag = "gameover_home_button",
      )
      }
    }

    UnityBannerSlot(
      adsUiState = adsState,
      bannerView = bannerView,
      modifier = Modifier.padding(top = 6.dp),
    )
  }
}
