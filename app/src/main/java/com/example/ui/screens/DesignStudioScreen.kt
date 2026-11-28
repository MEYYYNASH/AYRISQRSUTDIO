package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BuiltInTemplates
import com.example.model.CaptionAlignment
import com.example.model.GradientDirection
import com.example.model.QrDesignConfig
import com.example.model.QrEyeStyle
import com.example.model.QrFrameStyle
import com.example.model.QrLogoPreset
import com.example.model.QrPixelStyle
import com.example.qr.QrEngine
import com.example.qr.ReadabilityReport
import com.example.ui.components.QrCodePreviewCard
import com.example.ui.components.QrSharedKeys
import com.example.ui.components.QrStaggeredReveal
import com.example.ui.components.ReadabilityStatusBanner
import com.example.ui.components.qrPressFeedback
import com.example.ui.components.qrSharedBounds
import com.example.ui.localization.AppLanguage
import com.example.ui.theme.EaseOutEasing
import com.example.ui.theme.appStrings
import com.example.ui.theme.isReducedMotion
import com.example.ui.theme.qrCardBorder
import com.example.ui.theme.qrCardElevation
import com.example.ui.theme.qrPalette

@Composable
fun DesignStudioScreen(
  payload: String,
  design: QrDesignConfig,
  readability: ReadabilityReport?,
  language: AppLanguage,
  onUpdateDesign: ((QrDesignConfig) -> QrDesignConfig) -> Unit,
  onSaveTemplate: (name: String, category: String) -> Unit,
  onExport: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val palette = qrPalette
  val strings = appStrings
  val isKhmer = language == AppLanguage.KHMER
  val effectivePayload = payload.ifBlank { "https://qrstudio.app" }
  val matrix = remember(effectivePayload, design.effectiveErrorCorrectionIsHigh) {
    QrEngine.encode(effectivePayload, design.effectiveErrorCorrectionIsHigh)
  }

  var activeTab by remember { mutableIntStateOf(0) }
  var showSaveTemplateDialog by remember { mutableStateOf(false) }
  var showCustomColorDialogFor by remember { mutableStateOf<String?>(null) } // "FG", "BG", "GRAD", "EYE", "FRAME", "CAPTION"

  val logoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      onUpdateDesign {
        it.copy(logoPreset = QrLogoPreset.CUSTOM, customLogoUri = uri.toString())
      }
    }
  }

  val bgImagePicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      onUpdateDesign {
        it.copy(backgroundImageUri = uri.toString(), transparentBackground = false)
      }
    }
  }

  val tabs = listOf(
    strings.style,
    strings.eyes,
    strings.color,
    strings.logo,
    strings.frame,
    strings.text,
  )

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.background)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    // Top bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("design_back")) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.text)
      }
      Text(
        text = strings.designStudio,
        color = palette.text,
        fontSize = 18.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier
          .qrSharedBounds(QrSharedKeys.DESIGN_STUDIO_CTA)
          .weight(1f),
      )
      IconButton(onClick = { showSaveTemplateDialog = true }, modifier = Modifier.testTag("design_save_template")) {
        Icon(Icons.Rounded.BookmarkAdd, contentDescription = strings.saveTemplate, tint = palette.accent)
      }
      Row(
        modifier = Modifier
          .height(38.dp)
          .clip(CircleShape)
          .background(palette.accent)
          .qrPressFeedback(onExport)
          .padding(horizontal = 14.dp)
          .testTag("design_export"),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(strings.export, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
      }
    }

    val reducedMotion = isReducedMotion

    // Pinned QR Preview at top
    QrStaggeredReveal(index = 0) {
    Surface(
      shape = RoundedCornerShape(26.dp),
      color = palette.card,
      border = qrCardBorder(),
      modifier = Modifier
        .qrSharedBounds(QrSharedKeys.QR_PREVIEW_SURFACE)
        .fillMaxWidth()
        .padding(horizontal = 18.dp)
        .qrCardElevation(RoundedCornerShape(26.dp), 12.dp),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        QrCodePreviewCard(
          matrix = matrix,
          design = design,
          maxQrWidth = 178.dp,
        )
        readability?.let { report ->
          Spacer(Modifier.height(10.dp))
          ReadabilityStatusBanner(report = report, isKhmer = isKhmer)
        }
      }
    }
    }

    Spacer(Modifier.height(12.dp))

    // Bottom Control Tabs
    QrStaggeredReveal(index = 1) {
    LazyRow(
      contentPadding = PaddingValues(horizontal = 18.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(tabs.size) { index ->
        val selected = activeTab == index
        val tabBg by animateColorAsState(
          targetValue = if (selected) palette.island else palette.card,
          animationSpec = tween(if (reducedMotion) 0 else 220, easing = EaseOutEasing),
          label = "designTabBg",
        )
        val tabFg by animateColorAsState(
          targetValue = if (selected) Color.White else palette.text,
          animationSpec = tween(if (reducedMotion) 0 else 220, easing = EaseOutEasing),
          label = "designTabFg",
        )
        Surface(
          shape = RoundedCornerShape(19.dp),
          color = tabBg,
          border = if (selected) null else qrCardBorder(),
          modifier = Modifier
            .height(38.dp)
            .qrPressFeedback { activeTab = index }
            .testTag("design_tab_$index"),
        ) {
          Box(modifier = Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Text(
              text = tabs[index],
              color = tabFg,
              fontSize = 13.5.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }
    }

    Spacer(Modifier.height(10.dp))

    // Tab Editor Panel with directional smooth AnimatedContent
    Surface(
      shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
      color = palette.card,
      border = qrCardBorder(),
      modifier = Modifier.fillMaxWidth().weight(1f),
    ) {
      AnimatedContent(
        targetState = activeTab,
        transitionSpec = {
          val dur = if (reducedMotion) 0 else 240
          val forward = targetState >= initialState
          val enter = slideInHorizontally(tween(dur, easing = EaseOutEasing)) { if (forward) 48 else -48 } +
            fadeIn(tween(dur, easing = EaseOutEasing))
          val exit = slideOutHorizontally(tween(dur / 2, easing = EaseOutEasing)) { if (forward) -36 else 36 } +
            fadeOut(tween(dur / 2))
          enter togetherWith exit
        },
        label = "designTabPanel",
      ) { tabIdx ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        when (tabIdx) {
          0 -> {
            // Style & Quiet Zone
            Text("Module shape", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            LazyVerticalGrid(
              columns = GridCells.Fixed(3),
              modifier = Modifier.height(132.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(QrPixelStyle.entries, key = { it.name }) { style ->
                val selected = design.pixelStyle == style
                Surface(
                  shape = RoundedCornerShape(16.dp),
                  color = if (selected) palette.accent.copy(alpha = 0.14f) else palette.background,
                  border = if (selected) androidx.compose.foundation.BorderStroke(2.dp, palette.accent) else null,
                  modifier = Modifier
                    .height(56.dp)
                    .qrPressFeedback { onUpdateDesign { it.copy(pixelStyle = style) } },
                ) {
                  Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    Text(
                      text = when (style) {
                        QrPixelStyle.SQUARES -> "▪ ▪"
                        QrPixelStyle.DOTS -> "● ●"
                        QrPixelStyle.ROUNDED -> "▢ ▢"
                        QrPixelStyle.DIAMOND -> "◆ ◆"
                        QrPixelStyle.BARS -> "▮ ▮"
                        QrPixelStyle.PLUS -> "+ +"
                      },
                      color = palette.accent,
                      fontSize = 15.sp,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = if (isKhmer) style.labelKm else style.label,
                      color = palette.text,
                      fontSize = 12.sp,
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                }
              }
            }
            if (design.pixelStyle.isThinWarning) {
              Text(
                text = "Note: ${design.pixelStyle.label} modules have finer strokes and may scan slightly slower at small sizes.",
                color = palette.warning,
                fontSize = 12.5.sp,
              )
            }
            Text("Quiet zone: ${design.quietZoneModules} modules (min 4)", color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Slider(
              value = design.quietZoneModules.toFloat(),
              onValueChange = { v -> onUpdateDesign { it.copy(quietZoneModules = v.toInt().coerceIn(4, 10)) } },
              valueRange = 4f..10f,
              steps = 5,
              colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
            )
          }

          1 -> {
            // Eyes
            Text("Finder eye shape", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              QrEyeStyle.entries.forEach { eye ->
                val active = design.eyeStyle == eye
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (active) palette.island else palette.background)
                    .clickable { onUpdateDesign { it.copy(eyeStyle = eye) } },
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = if (isKhmer) eye.labelKm else eye.label,
                    color = if (active) Color.White else palette.text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text("Eye color", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
              if (design.eyeColor != null) {
                TextButton(onClick = { onUpdateDesign { it.copy(eyeColor = null) } }) {
                  Text("Match foreground", color = palette.accent)
                }
              }
            }
            SwatchRow(
              selectedColor = design.eyeColor ?: design.foregroundColor,
              onSelect = { c -> onUpdateDesign { it.copy(eyeColor = c) } },
              onOpenCustom = { showCustomColorDialogFor = "EYE" },
            )
          }

          2 -> {
            // Color, Gradient, Background & Image
            Text("Foreground color", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            SwatchRow(
              selectedColor = design.foregroundColor,
              onSelect = { c -> onUpdateDesign { it.copy(foregroundColor = c) } },
              onOpenCustom = { showCustomColorDialogFor = "FG" },
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
              Text("Two-color gradient", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
              Switch(
                checked = design.gradientEnabled,
                onCheckedChange = { on -> onUpdateDesign { it.copy(gradientEnabled = on) } },
                colors = SwitchDefaults.colors(checkedTrackColor = palette.accent),
              )
            }
            if (design.gradientEnabled) {
              SwatchRow(
                selectedColor = design.gradientEndColor,
                onSelect = { c -> onUpdateDesign { it.copy(gradientEndColor = c) } },
                onOpenCustom = { showCustomColorDialogFor = "GRAD" },
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GradientDirection.entries.forEach { dir ->
                  val active = design.gradientDirection == dir
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .height(38.dp)
                      .clip(RoundedCornerShape(12.dp))
                      .background(if (active) palette.accent else palette.background)
                      .clickable { onUpdateDesign { it.copy(gradientDirection = dir) } },
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(dir.label, color = if (active) Color.White else palette.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                  }
                }
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              Text("Transparent background", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
              Switch(
                checked = design.transparentBackground,
                onCheckedChange = { on -> onUpdateDesign { it.copy(transparentBackground = on) } },
                colors = SwitchDefaults.colors(checkedTrackColor = palette.accent),
              )
            }
            if (!design.transparentBackground) {
              Text("Background tint", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
              SwatchRow(
                selectedColor = design.backgroundColor,
                onSelect = { c -> onUpdateDesign { it.copy(backgroundColor = c) } },
                onOpenCustom = { showCustomColorDialogFor = "BG" },
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.background)
                    .clickable {
                      bgImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    .padding(horizontal = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                ) {
                  Icon(Icons.Rounded.Image, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Background image", color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                if (design.backgroundImageUri != null) {
                  IconButton(onClick = { onUpdateDesign { it.copy(backgroundImageUri = null) } }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remove background image", tint = palette.danger)
                  }
                }
              }
              if (design.backgroundImageUri != null) {
                Text("Image opacity: ${(design.backgroundImageOpacity * 100).toInt()}%", color = palette.muted, fontSize = 12.5.sp)
                Slider(
                  value = design.backgroundImageOpacity,
                  onValueChange = { v -> onUpdateDesign { it.copy(backgroundImageOpacity = v) } },
                  valueRange = 0.08f..0.60f,
                  colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
                )
              }
            }
          }

          3 -> {
            // Logo
            Text("Center logo (auto ECC-H)", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(QrLogoPreset.NONE, QrLogoPreset.LINK, QrLogoPreset.WIFI, QrLogoPreset.STAR).forEach { logo ->
                val active = design.logoPreset == logo
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (active) palette.island else palette.background)
                    .clickable { onUpdateDesign { it.copy(logoPreset = logo) } },
                  contentAlignment = Alignment.Center,
                ) {
                  Text(if (isKhmer) logo.labelKm else logo.label, color = if (active) Color.White else palette.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
              }
            }
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.accent.copy(alpha = 0.14f))
                .clickable {
                  logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(Icons.Rounded.Image, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Import logo from Gallery", color = palette.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            if (design.logoPreset != QrLogoPreset.NONE) {
              val areaPct = (design.logoScaleFraction * design.logoScaleFraction * 100).toInt()
              Text("Logo size ($areaPct% area — kept under 8%)", color = palette.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
              Slider(
                value = design.logoScaleFraction,
                onValueChange = { v -> onUpdateDesign { it.copy(logoScaleFraction = v.coerceIn(0.14f, 0.27f)) } },
                valueRange = 0.14f..0.27f,
                colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
              )
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Clear modules behind logo", color = palette.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Switch(
                  checked = design.logoClearZone,
                  onCheckedChange = { on -> onUpdateDesign { it.copy(logoClearZone = on) } },
                  colors = SwitchDefaults.colors(checkedTrackColor = palette.accent),
                )
              }
            }
          }

          4 -> {
            // Frame
            Text("Frame style", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              QrFrameStyle.entries.forEach { frame ->
                val active = design.frameStyle == frame
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (active) palette.island else palette.background)
                    .clickable { onUpdateDesign { it.copy(frameStyle = frame) } },
                  contentAlignment = Alignment.Center,
                ) {
                  Text(if (isKhmer) frame.labelKm else frame.label, color = if (active) Color.White else palette.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
              }
            }
            if (design.frameStyle != QrFrameStyle.NONE) {
              Text("Frame thickness: ${design.frameThicknessDp.toInt()}dp", color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
              Slider(
                value = design.frameThicknessDp,
                onValueChange = { v -> onUpdateDesign { it.copy(frameThicknessDp = v) } },
                valueRange = 1f..8f,
                colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
              )
              Text("Frame color", color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
              SwatchRow(
                selectedColor = design.frameColor,
                onSelect = { c -> onUpdateDesign { it.copy(frameColor = c) } },
                onOpenCustom = { showCustomColorDialogFor = "FRAME" },
              )
            }
          }

          5 -> {
            // Text / Caption
            QrLabeledInput(
              label = "Caption below QR",
              required = false,
              value = design.captionText,
              onValueChange = { txt -> onUpdateDesign { it.copy(captionText = txt) } },
              placeholder = "Scan to visit",
            )
            Text("Caption size: ${design.captionSizeSp.toInt()}sp", color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Slider(
              value = design.captionSizeSp,
              onValueChange = { v -> onUpdateDesign { it.copy(captionSizeSp = v) } },
              valueRange = 11f..22f,
              colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text("Bold caption", color = palette.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
              Switch(
                checked = design.captionBold,
                onCheckedChange = { b -> onUpdateDesign { it.copy(captionBold = b) } },
                colors = SwitchDefaults.colors(checkedTrackColor = palette.accent),
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              CaptionAlignment.entries.forEach { align ->
                val active = design.captionAlignment == align
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) palette.island else palette.background)
                    .clickable { onUpdateDesign { it.copy(captionAlignment = align) } },
                  contentAlignment = Alignment.Center,
                ) {
                  Text(align.label, color = if (active) Color.White else palette.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
              }
            }
            Text("Caption color", color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            SwatchRow(
              selectedColor = design.captionColor,
              onSelect = { c -> onUpdateDesign { it.copy(captionColor = c) } },
              onOpenCustom = { showCustomColorDialogFor = "CAPTION" },
            )
          }
        }
      }
      }
    }
  }

  if (showSaveTemplateDialog) {
    var tplName by remember { mutableStateOf("") }
    var tplCat by remember { mutableStateOf("Custom") }
    AlertDialog(
      onDismissRequest = { showSaveTemplateDialog = false },
      containerColor = palette.card,
      title = { Text("Save custom template", color = palette.text, fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          QrLabeledInput(
            label = "Template name",
            required = true,
            value = tplName,
            onValueChange = { tplName = it },
            placeholder = "My Brand Style",
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(BuiltInTemplates.categories.drop(1)) { cat ->
              val sel = tplCat == cat
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (sel) palette.accent else palette.background)
                  .clickable { tplCat = cat }
                  .padding(horizontal = 10.dp, vertical = 6.dp),
              ) {
                Text(cat, color = if (sel) Color.White else palette.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = {
          if (tplName.isNotBlank()) {
            onSaveTemplate(tplName, tplCat)
            showSaveTemplateDialog = false
          }
        }) { Text("Save", color = palette.accent, fontWeight = FontWeight.Bold) }
      },
      dismissButton = {
        TextButton(onClick = { showSaveTemplateDialog = false }) { Text(strings.cancel, color = palette.muted) }
      },
    )
  }

  showCustomColorDialogFor?.let { target ->
    val initialColor = when (target) {
      "FG" -> design.foregroundColor
      "BG" -> design.backgroundColor
      "GRAD" -> design.gradientEndColor
      "EYE" -> design.eyeColor ?: design.foregroundColor
      "FRAME" -> design.frameColor
      else -> design.captionColor
    }
    var hexInput by remember { mutableStateOf(String.format("%06X", 0xFFFFFF and initialColor.toInt())) }
    var r by remember { mutableIntStateOf(((initialColor shr 16) and 0xFF).toInt()) }
    var g by remember { mutableIntStateOf(((initialColor shr 8) and 0xFF).toInt()) }
    var b by remember { mutableIntStateOf((initialColor and 0xFF).toInt()) }
    val previewColor = Color(r, g, b)

    AlertDialog(
      onDismissRequest = { showCustomColorDialogFor = null },
      containerColor = palette.card,
      title = { Text("Custom color", color = palette.text, fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(previewColor)
              .border(1.dp, palette.line, RoundedCornerShape(14.dp)),
          )
          QrLabeledInput(
            label = "Hex (#RRGGBB)",
            required = false,
            value = hexInput,
            onValueChange = { raw ->
              val clean = raw.uppercase().filter { it in "0123456789ABCDEF" }.take(6)
              hexInput = clean
              if (clean.length == 6) {
                val parsed = clean.toInt(16)
                r = (parsed shr 16) and 0xFF
                g = (parsed shr 8) and 0xFF
                b = parsed and 0xFF
              }
            },
            placeholder = "2563EB",
          )
          Text("Red: $r", color = palette.muted, fontSize = 12.sp)
          Slider(value = r.toFloat(), onValueChange = {
            r = it.toInt(); hexInput = String.format("%02X%02X%02X", r, g, b)
          }, valueRange = 0f..255f)
          Text("Green: $g", color = palette.muted, fontSize = 12.sp)
          Slider(value = g.toFloat(), onValueChange = {
            g = it.toInt(); hexInput = String.format("%02X%02X%02X", r, g, b)
          }, valueRange = 0f..255f)
          Text("Blue: $b", color = palette.muted, fontSize = 12.sp)
          Slider(value = b.toFloat(), onValueChange = {
            b = it.toInt(); hexInput = String.format("%02X%02X%02X", r, g, b)
          }, valueRange = 0f..255f)
        }
      },
      confirmButton = {
        TextButton(onClick = {
          val argb = (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
          onUpdateDesign {
            when (target) {
              "FG" -> it.copy(foregroundColor = argb)
              "BG" -> it.copy(backgroundColor = argb)
              "GRAD" -> it.copy(gradientEndColor = argb)
              "EYE" -> it.copy(eyeColor = argb)
              "FRAME" -> it.copy(frameColor = argb)
              else -> it.copy(captionColor = argb)
            }
          }
          showCustomColorDialogFor = null
        }) { Text("Apply", color = palette.accent, fontWeight = FontWeight.Bold) }
      },
      dismissButton = {
        TextButton(onClick = { showCustomColorDialogFor = null }) { Text(strings.cancel, color = palette.muted) }
      },
    )
  }
}

@Composable
private fun SwatchRow(
  selectedColor: Long,
  onSelect: (Long) -> Unit,
  onOpenCustom: () -> Unit,
) {
  val palette = qrPalette
  LazyRow(
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    contentPadding = PaddingValues(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    item {
      Box(
        modifier = Modifier
          .size(34.dp)
          .clip(CircleShape)
          .background(palette.background)
          .border(1.5.dp, palette.accent, CircleShape)
          .clickable(onClick = onOpenCustom),
        contentAlignment = Alignment.Center,
      ) {
        Text("+", color = palette.accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
      }
    }
    items(QrDesignConfig.SwatchColors, key = { it.toArgb() }) { color ->
      val argb = color.toArgb().toLong() and 0xFFFFFFFFL
      val selected = argb == selectedColor
      val reducedMotion = isReducedMotion
      val swatchScale by animateFloatAsState(
        targetValue = if (selected) 1.16f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.65f, stiffness = 480f),
        label = "swatchScale",
      )
      Box(
        modifier = Modifier
          .size(32.dp)
          .scale(swatchScale)
          .clip(CircleShape)
          .background(color)
          .border(
            width = if (selected) 2.5.dp else 1.dp,
            color = if (selected) palette.accent else palette.line,
            shape = CircleShape,
          )
          .clickable { onSelect(argb) },
        contentAlignment = Alignment.Center,
      ) {
        if (selected) {
          Icon(
            Icons.Rounded.Check,
            contentDescription = null,
            tint = if (argb == 0xFFFFFFFFL || argb == 0xFFF3F6FCL || argb == 0xFFEAF0FFL || argb == 0xFFFFF1DBL) {
              Color(0xFF0F172A)
            } else Color.White,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
  }
}
