package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.model.QrLogoPreset
import com.example.model.QrPixelStyle
import com.example.ui.HistoryFilter
import com.example.ui.MainTab
import com.example.ui.theme.EaseOutEasing
import com.example.ui.theme.SpringEasing
import com.example.ui.theme.appStrings
import com.example.ui.theme.isReducedMotion
import com.example.ui.theme.qrPalette

@Composable
fun DynamicIslandNavigation(
  currentTab: MainTab,
  toolsVisible: Boolean,
  // Create tools
  currentStyle: QrPixelStyle,
  currentLogo: QrLogoPreset,
  onCycleStyle: () -> Unit,
  onCycleLogo: () -> Unit,
  onGenerateClick: () -> Unit,
  // Scan tools
  flashlightOn: Boolean,
  zoomRatio: Float,
  isPaused: Boolean,
  onToggleFlashlight: () -> Unit,
  onCycleZoom: () -> Unit,
  onOpenGallery: () -> Unit,
  onTogglePause: () -> Unit,
  // History tools
  historyFilter: HistoryFilter,
  onSelectHistoryFilter: (HistoryFilter) -> Unit,
  // Tab selection
  onSelectTab: (MainTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = qrPalette
  val strings = appStrings
  val reducedMotion = isReducedMotion
  val view = LocalView.current

  val showToolRow = currentTab != MainTab.HOME && toolsVisible

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .padding(bottom = 16.dp),
    contentAlignment = Alignment.BottomCenter,
  ) {
    val expandedWidth = min(346.dp, maxWidth - 24.dp)
    val targetWidth = if (currentTab == MainTab.HOME) 268.dp else expandedWidth
    val animatedWidth by animateDpAsState(
      targetValue = targetWidth,
      animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.78f, stiffness = 360f),
      label = "islandWidth",
    )

    Column(
      modifier = Modifier
        .width(animatedWidth)
        .shadow(
          elevation = 22.dp,
          shape = RoundedCornerShape(36.dp),
          ambientColor = Color.Black.copy(alpha = 0.45f),
          spotColor = Color.Black.copy(alpha = 0.45f),
        )
        .clip(RoundedCornerShape(36.dp))
        .background(palette.island)
        .border(
          width = 1.dp,
          color = Color.White.copy(alpha = 0.08f),
          shape = RoundedCornerShape(36.dp),
        )
        .padding(8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Context tool row above tabs
      AnimatedVisibility(
        visible = showToolRow,
        enter = expandVertically(
          animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.80f, stiffness = 380f),
          expandFrom = Alignment.Bottom,
        ) + fadeIn(tween(durationMillis = if (reducedMotion) 0 else 240, delayMillis = if (reducedMotion) 0 else 50)),
        exit = shrinkVertically(
          animationSpec = tween(durationMillis = if (reducedMotion) 0 else 260, easing = EaseOutEasing),
          shrinkTowards = Alignment.Bottom,
        ) + fadeOut(tween(durationMillis = if (reducedMotion) 0 else 150)),
      ) {
        Column {
          AnimatedContent(
            targetState = currentTab,
            transitionSpec = {
              val d = if (reducedMotion) 0 else 240
              (fadeIn(tween(d, delayMillis = if (reducedMotion) 0 else 60, easing = EaseOutEasing)))
                .togetherWith(fadeOut(tween(d / 2, easing = EaseOutEasing)))
            },
            label = "islandContextPane",
          ) { tab ->
            when (tab) {
              MainTab.CREATE -> CreateIslandToolRow(
                style = currentStyle,
                logo = currentLogo,
                onCycleStyle = {
                  view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                  onCycleStyle()
                },
                onCycleLogo = {
                  view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                  onCycleLogo()
                },
                onGenerate = {
                  view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                  onGenerateClick()
                },
              )
              MainTab.SCAN -> ScanIslandToolRow(
                flashlightOn = flashlightOn,
                zoomRatio = zoomRatio,
                isPaused = isPaused,
                onToggleFlash = {
                  view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                  onToggleFlashlight()
                },
                onCycleZoom = {
                  view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                  onCycleZoom()
                },
                onGallery = {
                  view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                  onOpenGallery()
                },
                onTogglePause = {
                  view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                  onTogglePause()
                },
              )
              MainTab.HISTORY -> HistoryIslandToolRow(
                selected = historyFilter,
                onSelect = {
                  view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                  onSelectHistoryFilter(it)
                },
              )
              MainTab.HOME -> Spacer(Modifier.height(0.dp))
            }
          }
          Spacer(Modifier.height(6.dp))
        }
      }

      // 4 Primary Tabs
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IslandTabItem(
          tab = MainTab.HOME,
          label = strings.tabHome,
          icon = Icons.Rounded.Home,
          selected = currentTab == MainTab.HOME,
          onClick = {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onSelectTab(MainTab.HOME)
          },
          modifier = Modifier.testTag("nav_tab_home"),
        )
        IslandTabItem(
          tab = MainTab.CREATE,
          label = strings.tabCreate,
          icon = Icons.Rounded.QrCode2,
          selected = currentTab == MainTab.CREATE,
          onClick = {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onSelectTab(MainTab.CREATE)
          },
          modifier = Modifier.testTag("nav_tab_create"),
        )
        IslandTabItem(
          tab = MainTab.SCAN,
          label = strings.tabScan,
          icon = Icons.Rounded.QrCodeScanner,
          selected = currentTab == MainTab.SCAN,
          onClick = {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onSelectTab(MainTab.SCAN)
          },
          modifier = Modifier.testTag("nav_tab_scan"),
        )
        IslandTabItem(
          tab = MainTab.HISTORY,
          label = strings.tabHistory,
          icon = Icons.Rounded.History,
          selected = currentTab == MainTab.HISTORY,
          onClick = {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onSelectTab(MainTab.HISTORY)
          },
          modifier = Modifier.testTag("nav_tab_history"),
        )
      }
    }
  }
}

@Composable
private fun IslandTabItem(
  tab: MainTab,
  label: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = qrPalette
  val reducedMotion = isReducedMotion

  val bgColor by animateColorAsState(
    targetValue = if (selected) palette.accent else Color.Transparent,
    animationSpec = tween(durationMillis = if (reducedMotion) 0 else 450, easing = EaseOutEasing),
    label = "tabBg",
  )
  val contentColor by animateColorAsState(
    targetValue = if (selected) Color.White else palette.inactiveTab,
    animationSpec = tween(durationMillis = if (reducedMotion) 0 else 350, easing = EaseOutEasing),
    label = "tabFg",
  )
  val horizontalPad by animateDpAsState(
    targetValue = if (selected) 17.dp else 12.dp,
    animationSpec = tween(durationMillis = if (reducedMotion) 0 else 550, easing = SpringEasing),
    label = "tabPad",
  )

  val iconScale = remember { Animatable(1f) }
  val iconRotation = remember { Animatable(0f) }

  LaunchedEffect(selected) {
    if (selected && !reducedMotion) {
      iconScale.snapTo(0.62f)
      iconRotation.snapTo(-14f)
      iconScale.animateTo(1f, tween(600, easing = SpringEasing))
    } else {
      iconScale.snapTo(1f)
      iconRotation.snapTo(0f)
    }
  }
  LaunchedEffect(selected) {
    if (selected && !reducedMotion) {
      iconRotation.animateTo(0f, tween(600, easing = SpringEasing))
    }
  }

  val glowMod = if (selected) {
    Modifier.shadow(
      elevation = 10.dp,
      shape = RoundedCornerShape(28.dp),
      ambientColor = palette.accent.copy(alpha = 0.55f),
      spotColor = palette.accent.copy(alpha = 0.65f),
    )
  } else Modifier

  Row(
    modifier = modifier
      .height(48.dp)
      .defaultMinSize(minWidth = 48.dp)
      .then(glowMod)
      .clip(RoundedCornerShape(28.dp))
      .background(bgColor)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onClick,
      )
      .padding(horizontal = horizontalPad),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = contentColor,
      modifier = Modifier
        .size(22.dp)
        .graphicsLayer {
          scaleX = iconScale.value
          scaleY = iconScale.value
          rotationZ = iconRotation.value
        },
    )
    AnimatedVisibility(
      visible = selected,
      enter = fadeIn(tween(if (reducedMotion) 0 else 300, delayMillis = 60)),
      exit = fadeOut(tween(if (reducedMotion) 0 else 180)),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.width(8.dp))
        Text(
          text = label,
          color = Color.White,
          fontSize = 13.5.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Clip,
        )
      }
    }
  }
}

@Composable
private fun CreateIslandToolRow(
  style: QrPixelStyle,
  logo: QrLogoPreset,
  onCycleStyle: () -> Unit,
  onCycleLogo: () -> Unit,
  onGenerate: () -> Unit,
) {
  val palette = qrPalette
  val strings = appStrings
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 4.dp, vertical = 2.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IslandToolPill(
      icon = Icons.Rounded.Style,
      text = style.label,
      onClick = onCycleStyle,
      modifier = Modifier.weight(1f).testTag("island_cycle_style"),
    )
    IslandToolPill(
      icon = Icons.Rounded.Star,
      text = logo.label,
      onClick = onCycleLogo,
      modifier = Modifier.weight(1f).testTag("island_cycle_logo"),
    )
    Row(
      modifier = Modifier
        .height(40.dp)
        .clip(RoundedCornerShape(20.dp))
        .background(palette.accent)
        .clickable(onClick = onGenerate)
        .padding(horizontal = 14.dp)
        .testTag("island_generate_btn"),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Rounded.AutoAwesome,
        contentDescription = strings.generate,
        tint = Color.White,
        modifier = Modifier.size(16.dp),
      )
      Spacer(Modifier.width(6.dp))
      Text(
        text = strings.generate,
        color = Color.White,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun IslandToolPill(
  icon: ImageVector,
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .height(40.dp)
      .clip(RoundedCornerShape(20.dp))
      .background(Color.White.copy(alpha = 0.1f))
      .clickable(onClick = onClick)
      .padding(horizontal = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.86f), modifier = Modifier.size(16.dp))
    Spacer(Modifier.width(5.dp))
    Text(
      text = text,
      color = Color.White,
      fontSize = 12.5.sp,
      fontWeight = FontWeight.Medium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun ScanIslandToolRow(
  flashlightOn: Boolean,
  zoomRatio: Float,
  isPaused: Boolean,
  onToggleFlash: () -> Unit,
  onCycleZoom: () -> Unit,
  onGallery: () -> Unit,
  onTogglePause: () -> Unit,
) {
  val palette = qrPalette
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 8.dp, vertical = 2.dp),
    horizontalArrangement = Arrangement.SpaceEvenly,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IslandRoundButton(
      active = flashlightOn,
      accent = palette.accent,
      onClick = onToggleFlash,
      modifier = Modifier.testTag("island_scan_flash"),
    ) {
      Icon(
        imageVector = if (flashlightOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
        contentDescription = "Flashlight",
        tint = Color.White,
        modifier = Modifier.size(20.dp),
      )
    }

    IslandRoundButton(
      active = zoomRatio > 1.2f,
      accent = palette.accent,
      onClick = onCycleZoom,
      modifier = Modifier.testTag("island_scan_zoom"),
    ) {
      Text(
        text = "${zoomRatio.toInt()}x",
        color = Color.White,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
      )
    }

    IslandRoundButton(
      active = false,
      accent = palette.accent,
      onClick = onGallery,
      modifier = Modifier.testTag("island_scan_gallery"),
    ) {
      Icon(
        imageVector = Icons.Rounded.PhotoLibrary,
        contentDescription = "Scan from gallery",
        tint = Color.White,
        modifier = Modifier.size(20.dp),
      )
    }

    IslandRoundButton(
      active = isPaused,
      accent = palette.accent,
      onClick = onTogglePause,
      modifier = Modifier.testTag("island_scan_pause"),
    ) {
      Icon(
        imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
        contentDescription = if (isPaused) "Resume scanning" else "Pause scanning",
        tint = Color.White,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

@Composable
private fun IslandRoundButton(
  active: Boolean,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val reducedMotion = isReducedMotion
  val bg by animateColorAsState(
    targetValue = if (active) accent else Color.White.copy(alpha = 0.12f),
    animationSpec = tween(if (reducedMotion) 0 else 220, easing = EaseOutEasing),
    label = "islandRoundBtnBg",
  )
  Box(
    modifier = modifier
      .size(44.dp)
      .clip(CircleShape)
      .background(bg)
      .qrPressFeedback(onClick),
    contentAlignment = Alignment.Center,
  ) {
    content()
  }
}

@Composable
private fun HistoryIslandToolRow(
  selected: HistoryFilter,
  onSelect: (HistoryFilter) -> Unit,
) {
  val strings = appStrings
  val reducedMotion = isReducedMotion
  val items = listOf(
    HistoryFilter.CREATED to strings.createdFilter,
    HistoryFilter.SCANNED to strings.scannedFilter,
    HistoryFilter.FAVORITES to strings.favoritesFilter,
  )
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 4.dp, vertical = 2.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    items.forEach { (filter, label) ->
      val isActive = selected == filter
      val bg by animateColorAsState(
        targetValue = if (isActive) Color.White else Color.White.copy(alpha = 0.1f),
        animationSpec = tween(if (reducedMotion) 0 else 220, easing = EaseOutEasing),
        label = "historyPillBg",
      )
      val fg by animateColorAsState(
        targetValue = if (isActive) Color(0xFF0F172A) else Color.White.copy(alpha = 0.85f),
        animationSpec = tween(if (reducedMotion) 0 else 220, easing = EaseOutEasing),
        label = "historyPillFg",
      )
      Box(
        modifier = Modifier
          .weight(1f)
          .height(38.dp)
          .clip(RoundedCornerShape(19.dp))
          .background(bg)
          .qrPressFeedback { onSelect(filter) }
          .testTag("island_history_${filter.name.lowercase()}"),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = label,
          color = fg,
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
        )
      }
    }
  }
}
