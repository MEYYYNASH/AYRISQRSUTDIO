package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qr.ReadabilityReport
import com.example.qr.ReadabilityStatus
import com.example.ui.ToastBanner
import com.example.ui.localization.AppLanguage
import com.example.ui.theme.EaseOutEasing
import com.example.ui.theme.QrThemeId
import com.example.ui.theme.QrThemePalette
import com.example.ui.theme.QrThemes
import com.example.ui.theme.SpringEasing
import com.example.ui.theme.appStrings
import com.example.ui.theme.isReducedMotion
import com.example.ui.theme.qrPalette

@Composable
fun QrToastHost(
  toast: ToastBanner?,
  modifier: Modifier = Modifier,
) {
  val palette = qrPalette
  val reducedMotion = isReducedMotion
  Box(
    modifier = modifier
      .fillMaxWidth()
      .statusBarsPadding()
      .padding(top = 12.dp, start = 20.dp, end = 20.dp),
    contentAlignment = Alignment.TopCenter,
  ) {
    AnimatedVisibility(
      visible = toast != null,
      enter = slideInVertically(
        animationSpec = tween(if (reducedMotion) 0 else 320, easing = SpringEasing),
        initialOffsetY = { -it * 2 },
      ) + fadeIn(tween(if (reducedMotion) 0 else 200)),
      exit = slideOutVertically(
        animationSpec = tween(if (reducedMotion) 0 else 220, easing = EaseOutEasing),
        targetOffsetY = { -it * 2 },
      ) + fadeOut(tween(if (reducedMotion) 0 else 160)),
    ) {
      toast?.let { banner ->
        Row(
          modifier = Modifier
            .shadow(12.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))
            .background(if (banner.isError) palette.danger else palette.island)
            .padding(horizontal = 16.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = if (banner.isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = banner.message,
            color = Color.White,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
fun Modifier.qrPressFeedback(onClick: () -> Unit): Modifier {
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val reducedMotion = isReducedMotion
  val view = LocalView.current
  val scale by animateFloatAsState(
    targetValue = if (pressed && !reducedMotion) 0.955f else 1f,
    animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.68f, stiffness = 560f),
    label = "pressScale",
  )
  val alpha by animateFloatAsState(
    targetValue = if (pressed && !reducedMotion) 0.92f else 1f,
    animationSpec = tween(durationMillis = if (reducedMotion) 0 else 120),
    label = "pressAlpha",
  )
  return this
    .graphicsLayer {
      scaleX = scale
      scaleY = scale
      this.alpha = alpha
    }
    .clickable(
      interactionSource = interactionSource,
      indication = null,
      onClick = {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        onClick()
      },
    )
}

@Composable
fun ReadabilityStatusBanner(
  report: ReadabilityReport,
  isKhmer: Boolean,
  modifier: Modifier = Modifier,
) {
  val palette = qrPalette
  val reducedMotion = isReducedMotion
  val (targetTint, icon) = when (report.status) {
    ReadabilityStatus.GOOD -> palette.success to Icons.Rounded.CheckCircle
    ReadabilityStatus.NEEDS_ATTENTION -> palette.warning to Icons.Rounded.WarningAmber
    ReadabilityStatus.POOR_RISK -> palette.danger to Icons.Rounded.ErrorOutline
  }
  val tint by animateColorAsState(
    targetValue = targetTint,
    animationSpec = tween(if (reducedMotion) 0 else 260, easing = EaseOutEasing),
    label = "readabilityTint",
  )
  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(tint.copy(alpha = 0.12f))
      .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = if (isKhmer) report.status.labelKm else report.status.label,
        color = tint,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = report.reason,
        color = palette.text.copy(alpha = 0.85f),
        fontSize = 12.sp,
        maxLines = 2,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemePickerSheet(
  selectedThemeId: QrThemeId,
  language: AppLanguage,
  onSelectTheme: (QrThemeId) -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = qrPalette
  val strings = appStrings
  val isKhmer = language == AppLanguage.KHMER
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = palette.card,
    scrimColor = Color.Black.copy(alpha = 0.45f),
    shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    dragHandle = {
      Box(
        modifier = Modifier
          .padding(top = 12.dp, bottom = 8.dp)
          .size(width = 40.dp, height = 5.dp)
          .clip(CircleShape)
          .background(palette.line),
      )
    },
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
    ) {
      Text(
        text = strings.chooseTheme,
        color = palette.text,
        fontSize = 20.sp,
        fontWeight = FontWeight.ExtraBold,
      )
      Spacer(Modifier.height(16.dp))

      LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(QrThemes.all, key = { it.id.name }) { theme ->
          ThemePreviewTile(
            theme = theme,
            isSelected = theme.id == selectedThemeId,
            isKhmer = isKhmer,
            onClick = {
              onSelectTheme(theme.id)
            },
          )
        }
      }
    }
  }
}

@Composable
private fun ThemePreviewTile(
  theme: QrThemePalette,
  isSelected: Boolean,
  isKhmer: Boolean,
  onClick: () -> Unit,
) {
  val activePalette = qrPalette
  Column(
    modifier = Modifier
      .clip(RoundedCornerShape(18.dp))
      .background(activePalette.background)
      .then(
        if (isSelected) Modifier.border(2.dp, activePalette.accent, RoundedCornerShape(18.dp))
        else Modifier.border(1.dp, activePalette.line, RoundedCornerShape(18.dp))
      )
      .qrPressFeedback(onClick)
      .padding(8.dp)
      .testTag("theme_tile_${theme.id.name.lowercase()}"),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Mini UI preview: background + card strip + island pill with accent dot
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(74.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(theme.background)
        .padding(8.dp),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(24.dp)
          .align(Alignment.TopCenter)
          .clip(RoundedCornerShape(7.dp))
          .background(theme.card),
      )
      Row(
        modifier = Modifier
          .width(46.dp)
          .height(16.dp)
          .align(Alignment.BottomCenter)
          .clip(RoundedCornerShape(8.dp))
          .background(theme.island)
          .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(theme.accent),
        )
      }
    }
    Spacer(Modifier.height(6.dp))
    Text(
      text = if (isKhmer) theme.id.displayNameKm else theme.id.displayName,
      color = activePalette.text,
      fontSize = 12.5.sp,
      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
