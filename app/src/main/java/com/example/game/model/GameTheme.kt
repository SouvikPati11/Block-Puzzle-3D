package com.example.game.model

import androidx.compose.ui.graphics.Color

data class CubeMaterial(
  val id: Int,
  val topColor: Color,
  val frontColor: Color,
  val rightColor: Color,
  val highlightColor: Color,
  val bevelDarkColor: Color,
  val grainColor: Color,
)

data class GameThemeSpec(
  val name: String,
  val bgTop: Color,
  val bgMid: Color,
  val bgBottom: Color,
  val ambientGlow: Color,
  val boardRimTop: Color,
  val boardRimHighlight: Color,
  val boardRimFront: Color,
  val boardRimRight: Color,
  val boardInlayTrim: Color,
  val boardBed: Color,
  val slotBase: Color,
  val slotInnerShadow: Color,
  val slotBevelLight: Color,
  val slotBorder: Color,
  val surfaceCard: Color,
  val surfaceCardLight: Color,
  val surfaceCardBorder: Color,
  val accentPrimary: Color,
  val accentSecondary: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val dangerColor: Color,
  val materials: List<CubeMaterial>,
) {
  fun materialFor(id: Int): CubeMaterial =
    materials.getOrElse((id - 1).coerceAtLeast(0)) { materials.first() }
}

/**
 * Single unified Classic Wooden visual theme used consistently across the entire game.
 * Combines warm walnut board framing, recessed oak sockets, brass inlay accents, and
 * six distinct natural wood block finishes for clear piece readability.
 */
object ClassicWoodenTheme {
  val spec =
    GameThemeSpec(
      name = "Classic Wooden",
      bgTop = Color(0xFF23150D),
      bgMid = Color(0xFF331F14),
      bgBottom = Color(0xFF1A0F09),
      ambientGlow = Color(0xFFE5A95E),
      boardRimTop = Color(0xFF8B5A36),
      boardRimHighlight = Color(0xFFB37B4E),
      boardRimFront = Color(0xFF5D3A21),
      boardRimRight = Color(0xFF422714),
      boardInlayTrim = Color(0xFFD9A660),
      boardBed = Color(0xFF352013),
      slotBase = Color(0xFF4B2E1C),
      slotInnerShadow = Color(0xFF21130A),
      slotBevelLight = Color(0xFF6B452C),
      slotBorder = Color(0xFF2C190E),
      surfaceCard = Color(0xFF3E2618),
      surfaceCardLight = Color(0xFF533422),
      surfaceCardBorder = Color(0xFF9C6B43),
      accentPrimary = Color(0xFFF3B764),
      accentSecondary = Color(0xFFE07A4F),
      textPrimary = Color(0xFFFFF7EC),
      textSecondary = Color(0xFFD8BE9E),
      dangerColor = Color(0xFFE05245),
      materials =
        listOf(
          // 1. Honey Maple
          CubeMaterial(
            id = 1,
            topColor = Color(0xFFE8B46B),
            frontColor = Color(0xFFC99047),
            rightColor = Color(0xFF9C692B),
            highlightColor = Color(0xFFF9DCAA),
            bevelDarkColor = Color(0xFF85561E),
            grainColor = Color(0xFFB37934),
          ),
          // 2. Warm Cherry
          CubeMaterial(
            id = 2,
            topColor = Color(0xFFD97C54),
            frontColor = Color(0xFFB85C37),
            rightColor = Color(0xFF8C3F21),
            highlightColor = Color(0xFFF3AB89),
            bevelDarkColor = Color(0xFF733016),
            grainColor = Color(0xFF9D4726),
          ),
          // 3. Golden Oak
          CubeMaterial(
            id = 3,
            topColor = Color(0xFFE2C478),
            frontColor = Color(0xFFC2A255),
            rightColor = Color(0xFF947733),
            highlightColor = Color(0xFFF7E5B2),
            bevelDarkColor = Color(0xFF7B6124),
            grainColor = Color(0xFFA98B42),
          ),
          // 4. Olive Bamboo
          CubeMaterial(
            id = 4,
            topColor = Color(0xFFA7B879),
            frontColor = Color(0xFF849657),
            rightColor = Color(0xFF5F6F3A),
            highlightColor = Color(0xFFD1DFAA),
            bevelDarkColor = Color(0xFF4B592B),
            grainColor = Color(0xFF6F8145),
          ),
          // 5. Roasted Teak
          CubeMaterial(
            id = 5,
            topColor = Color(0xFFC48B5E),
            frontColor = Color(0xFFA1693E),
            rightColor = Color(0xFF784926),
            highlightColor = Color(0xFFE4B995),
            bevelDarkColor = Color(0xFF60381B),
            grainColor = Color(0xFF8A542C),
          ),
          // 6. Amber Cedar
          CubeMaterial(
            id = 6,
            topColor = Color(0xFFDC6E56),
            frontColor = Color(0xFFB94E38),
            rightColor = Color(0xFF8D3321),
            highlightColor = Color(0xFFF5A391),
            bevelDarkColor = Color(0xFF722616),
            grainColor = Color(0xFFA13E29),
          ),
        ),
    )
}
