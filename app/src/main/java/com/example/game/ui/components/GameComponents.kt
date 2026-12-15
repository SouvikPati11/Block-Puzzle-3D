package com.example.game.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGameTheme

@Composable
fun ThemeAtmosphereBackground(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val theme = LocalGameTheme.current
  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(theme.bgTop, theme.bgMid, theme.bgBottom),
          ),
        )
        .drawBehind {
          // Warm overhead studio light onto the wooden tabletop
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(theme.ambientGlow.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.28f),
                radius = size.width * 0.85f,
              ),
          )
          // Subtle warm tabletop wood grain lines
          val grainColor = Color(0xFF120A05).copy(alpha = 0.25f)
          for (i in 1..8) {
            val yBase = size.height * (i / 9f)
            val path =
              Path().apply {
                moveTo(0f, yBase)
                quadraticTo(
                  size.width * 0.5f,
                  yBase + if (i % 2 == 0) 18f else -16f,
                  size.width,
                  yBase + 6f,
                )
              }
            drawPath(
              path = path,
              color = grainColor,
              style = Stroke(width = 2.2f, cap = StrokeCap.Round),
            )
          }
        },
    content = content,
  )
}

@Composable
fun Tactile3DButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  containerColor: Color = LocalGameTheme.current.accentPrimary,
  contentColor: Color = LocalGameTheme.current.bgTop,
  enabled: Boolean = true,
  testTag: String? = null,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (pressed && enabled) 0.96f else 1f,
    animationSpec = spring(dampingRatio = 0.65f, stiffness = 450f),
    label = "btn_scale",
  )

  val effectiveContainer = if (enabled) containerColor else containerColor.copy(alpha = 0.42f)
  val lipColor = Color(0xFF140B05).copy(alpha = 0.65f)
  val shape = RoundedCornerShape(18.dp)

  Box(
    modifier =
      modifier
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .scale(scale)
        .defaultMinSize(minHeight = 54.dp)
        .clip(shape)
        .background(lipColor)
        .padding(bottom = 5.dp)
        .clip(shape)
        .background(
          Brush.verticalGradient(
            colors =
              listOf(
                effectiveContainer.copy(alpha = 1f),
                effectiveContainer.copy(alpha = 0.85f),
              ),
          ),
        )
        .border(1.2.dp, Color(0xFFFFF3DC).copy(alpha = 0.34f), shape)
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          enabled = enabled,
          onClick = onClick,
        )
        .padding(horizontal = 20.dp, vertical = 13.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = contentColor,
          modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
      }
      Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        color = contentColor,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
fun SettingToggleRow(
  icon: ImageVector,
  label: String,
  checked: Boolean,
  onCheckedChange: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val theme = LocalGameTheme.current
  val shape = RoundedCornerShape(16.dp)
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 52.dp)
        .clip(shape)
        .background(theme.surfaceCard.copy(alpha = 0.92f))
        .border(1.dp, theme.surfaceCardBorder.copy(alpha = 0.7f), shape)
        .clickable(onClick = onCheckedChange)
        .padding(horizontal = 16.dp, vertical = 6.dp)
        .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = if (checked) theme.accentPrimary else theme.textSecondary,
      modifier = Modifier.size(22.dp),
    )
    Spacer(modifier = Modifier.width(14.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.titleMedium,
        color = theme.textPrimary,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = { onCheckedChange() },
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = theme.bgTop,
          checkedTrackColor = theme.accentPrimary,
          uncheckedThumbColor = theme.textSecondary,
          uncheckedTrackColor = theme.boardBed,
        ),
    )
  }
}
