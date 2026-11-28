package com.example.ui.theme

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.AppStrings
import com.example.ui.localization.EnglishStrings
import com.example.ui.localization.KhmerStrings

val SpringEasing = CubicBezierEasing(0.34f, 1.5f, 0.64f, 1f)
val EaseOutEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

val LocalQrTheme = compositionLocalOf { QrThemes.Azure }
val LocalAppStrings = staticCompositionLocalOf<AppStrings> { EnglishStrings }
val LocalReducedMotion = staticCompositionLocalOf { false }

val QrShapes = Shapes(
  extraSmall = RoundedCornerShape(10.dp),
  small = RoundedCornerShape(14.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(26.dp),
  extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun QrStudioTheme(
  selectedThemeId: QrThemeId?,
  appearanceMode: ThemeAppearanceMode,
  language: AppLanguage,
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val targetPalette = remember(selectedThemeId, appearanceMode, systemDark) {
    when {
      appearanceMode == ThemeAppearanceMode.DARK -> QrThemes.Midnight
      appearanceMode == ThemeAppearanceMode.LIGHT && selectedThemeId == QrThemeId.MIDNIGHT -> QrThemes.Azure
      appearanceMode == ThemeAppearanceMode.LIGHT && selectedThemeId != null -> QrThemes.byId(selectedThemeId)
      selectedThemeId != null -> QrThemes.byId(selectedThemeId)
      systemDark -> QrThemes.Midnight
      else -> QrThemes.Azure
    }
  }

  val context = LocalContext.current
  val reducedMotion = remember(context) {
    try {
      Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
      ) == 0f
    } catch (_: Exception) {
      false
    }
  }

  val colorScheme = remember(targetPalette) {
    if (targetPalette.isDark) {
      darkColorScheme(
        primary = targetPalette.accent,
        onPrimary = Color.White,
        primaryContainer = targetPalette.accent.copy(alpha = 0.16f),
        onPrimaryContainer = targetPalette.accent,
        background = targetPalette.background,
        onBackground = targetPalette.text,
        surface = targetPalette.card,
        onSurface = targetPalette.text,
        surfaceVariant = targetPalette.line.copy(alpha = 0.5f),
        onSurfaceVariant = targetPalette.muted,
        outline = targetPalette.line,
        error = targetPalette.danger,
      )
    } else {
      lightColorScheme(
        primary = targetPalette.accent,
        onPrimary = Color.White,
        primaryContainer = targetPalette.accent.copy(alpha = 0.14f),
        onPrimaryContainer = targetPalette.accent,
        background = targetPalette.background,
        onBackground = targetPalette.text,
        surface = targetPalette.card,
        onSurface = targetPalette.text,
        surfaceVariant = targetPalette.line.copy(alpha = 0.45f),
        onSurfaceVariant = targetPalette.muted,
        outline = targetPalette.line,
        error = targetPalette.danger,
      )
    }
  }

  val isKhmer = language == AppLanguage.KHMER
  val strings = if (isKhmer) KhmerStrings else EnglishStrings
  val typography = remember(isKhmer) { buildQrTypography(isKhmer = isKhmer) }

  CompositionLocalProvider(
    LocalQrTheme provides targetPalette,
    LocalAppStrings provides strings,
    LocalReducedMotion provides reducedMotion,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = typography,
      shapes = QrShapes,
      content = content,
    )
  }
}

val qrPalette: QrThemePalette
  @Composable @ReadOnlyComposable get() = LocalQrTheme.current

val appStrings: AppStrings
  @Composable @ReadOnlyComposable get() = LocalAppStrings.current

val isReducedMotion: Boolean
  @Composable @ReadOnlyComposable get() = LocalReducedMotion.current

@Composable
fun Modifier.qrCardElevation(shape: Shape = RoundedCornerShape(18.dp), elevation: Dp = 6.dp): Modifier {
  val palette = qrPalette
  return if (palette.isDark || elevation <= 6.dp) {
    // Use crisp hairline borders instead of expensive RenderNode shadow passes on list cards
    this
  } else {
    this.shadow(
      elevation = elevation.coerceAtMost(8.dp),
      shape = shape,
      ambientColor = Color(0xFF0F172A).copy(alpha = 0.08f),
      spotColor = Color(0xFF0F172A).copy(alpha = 0.12f),
    )
  }
}

@Composable
fun qrCardBorder(): BorderStroke {
  val palette = qrPalette
  return if (palette.isDark) {
    BorderStroke(1.dp, palette.line)
  } else {
    BorderStroke(1.dp, palette.line.copy(alpha = 0.65f))
  }
}
