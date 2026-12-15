package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.game.model.ClassicWoodenTheme
import com.example.game.model.GameThemeSpec

val LocalGameTheme = staticCompositionLocalOf { ClassicWoodenTheme.spec }

@Composable
fun BlockPuzzle3DTheme(
  content: @Composable () -> Unit,
) {
  val gameTheme: GameThemeSpec = ClassicWoodenTheme.spec
  val colorScheme =
    darkColorScheme(
      primary = gameTheme.accentPrimary,
      secondary = gameTheme.accentSecondary,
      background = gameTheme.bgTop,
      surface = gameTheme.surfaceCard,
      onPrimary = gameTheme.bgTop,
      onSecondary = gameTheme.bgTop,
      onBackground = gameTheme.textPrimary,
      onSurface = gameTheme.textPrimary,
      onSurfaceVariant = gameTheme.textSecondary,
      outline = gameTheme.surfaceCardBorder,
      error = gameTheme.dangerColor,
    )

  CompositionLocalProvider(LocalGameTheme provides gameTheme) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AppTypography,
      content = content,
    )
  }
}
