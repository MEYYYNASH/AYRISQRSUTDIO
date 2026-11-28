package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.QrDesignConfig
import com.example.model.QrFrameStyle
import com.example.qr.QrReadabilityChecker
import com.example.ui.theme.EaseOutEasing
import com.example.ui.theme.appStrings
import com.example.ui.theme.isReducedMotion
import com.example.ui.theme.qrCardBorder
import com.example.ui.theme.qrPalette
import java.util.Locale

private enum class ExportStyleTab(val label: String) {
  COLORS("Colors"),
  FRAMES("Frame Pattern"),
}

private enum class ExportColorTarget(val title: String) {
  FOREGROUND("Foreground color"),
  BACKGROUND("Background color"),
  FRAME("Frame color"),
}

@Composable
fun QrExportStyleCustomizer(
  design: QrDesignConfig,
  initialDesign: QrDesignConfig,
  transparentBackground: Boolean,
  isKhmer: Boolean,
  onUpdateDesign: ((QrDesignConfig) -> QrDesignConfig) -> Unit,
  onTransparentBackgroundChange: (Boolean) -> Unit,
  onReset: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = qrPalette
  val reducedMotion = isReducedMotion
  var activeTab by remember { mutableStateOf(ExportStyleTab.COLORS) }
  var customColorTarget by remember { mutableStateOf<ExportColorTarget?>(null) }

  val isModified = remember(design, initialDesign, transparentBackground) {
    design.foregroundColor != initialDesign.foregroundColor ||
      design.backgroundColor != initialDesign.backgroundColor ||
      transparentBackground != initialDesign.transparentBackground ||
      design.frameStyle != initialDesign.frameStyle ||
      design.frameColor != initialDesign.frameColor ||
      design.frameThicknessDp != initialDesign.frameThicknessDp ||
      design.captionText != initialDesign.captionText
  }

  val contrastRatio = remember(design.foregroundColor, design.backgroundColor) {
    QrReadabilityChecker.contrastRatio(design.foregroundColor.toInt(), design.backgroundColor.toInt())
  }
  val lowContrast = !transparentBackground && contrastRatio < 4.5
  val veryLowContrast = !transparentBackground && contrastRatio < 2.4

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = palette.background,
    border = qrCardBorder(),
    modifier = modifier
      .fillMaxWidth()
      .testTag("export_style_customizer"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Header Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.Palette,
          contentDescription = null,
          tint = palette.accent,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Customize before export",
            color = palette.text,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold,
          )
          val statusColor = when {
            transparentBackground -> palette.muted
            veryLowContrast -> palette.danger
            lowContrast -> palette.warning
            else -> palette.success
          }
          val statusText = when {
            transparentBackground -> "Transparent PNG backdrop"
            veryLowContrast -> String.format(Locale.US, "Contrast %.1f:1 · Low scan reliability", contrastRatio)
            lowContrast -> String.format(Locale.US, "Contrast %.1f:1 · Moderate", contrastRatio)
            else -> String.format(Locale.US, "Contrast %.1f:1 · Crisp scan", contrastRatio)
          }
          Text(
            text = statusText,
            color = statusColor,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
          )
        }

        if (lowContrast) {
          Surface(
            shape = CircleShape,
            color = palette.warning.copy(alpha = 0.16f),
            modifier = Modifier
              .qrPressFeedback {
                val darkBg = QrReadabilityChecker.contrastRatio(0xFFFFFFFF.toInt(), design.backgroundColor.toInt()) >= 4.5
                val safeFg = if (darkBg) 0xFFFFFFFFL else 0xFF0F172AL
                onUpdateDesign { it.copy(foregroundColor = safeFg, gradientEnabled = false) }
              }
              .testTag("export_style_fix_contrast"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Rounded.AutoFixHigh, contentDescription = "Fix contrast", tint = palette.warning, modifier = Modifier.size(14.dp))
              Spacer(Modifier.width(4.dp))
              Text("Fix", color = palette.warning, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
          }
          Spacer(Modifier.width(6.dp))
        }

        Surface(
          shape = CircleShape,
          color = palette.card,
          border = qrCardBorder(),
          modifier = Modifier
            .size(36.dp)
            .qrPressFeedback {
              onTransparentBackgroundChange(false)
              onUpdateDesign {
                it.copy(
                  foregroundColor = it.backgroundColor,
                  backgroundColor = it.foregroundColor,
                  transparentBackground = false,
                  gradientEnabled = false,
                )
              }
            }
            .testTag("export_style_swap_colors"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.SwapHoriz,
              contentDescription = "Swap foreground and background colors",
              tint = palette.text,
              modifier = Modifier.size(18.dp),
            )
          }
        }

        AnimatedVisibility(visible = isModified) {
          Row {
            Spacer(Modifier.width(6.dp))
            Surface(
              shape = CircleShape,
              color = palette.card,
              border = qrCardBorder(),
              modifier = Modifier
                .size(36.dp)
                .qrPressFeedback(onReset)
                .testTag("export_style_reset"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Rounded.RestartAlt,
                  contentDescription = "Reset export style",
                  tint = palette.muted,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
      }

      // Segmented Tabs: Colors | Frame Pattern
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(palette.card)
          .border(1.dp, palette.line.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
          .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        ExportStyleTab.entries.forEach { tab ->
          val selected = activeTab == tab
          val pillBg by animateColorAsState(
            targetValue = if (selected) palette.accent else Color.Transparent,
            animationSpec = tween(if (reducedMotion) 0 else 200, easing = EaseOutEasing),
            label = "exportStyleTabBg",
          )
          val pillFg by animateColorAsState(
            targetValue = if (selected) Color.White else palette.muted,
            animationSpec = tween(if (reducedMotion) 0 else 200, easing = EaseOutEasing),
            label = "exportStyleTabFg",
          )
          Row(
            modifier = Modifier
              .weight(1f)
              .height(38.dp)
              .clip(RoundedCornerShape(11.dp))
              .background(pillBg)
              .clickable { activeTab = tab }
              .testTag("export_style_tab_${tab.name.lowercase()}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = if (tab == ExportStyleTab.COLORS) Icons.Rounded.Palette else Icons.Rounded.CropFree,
              contentDescription = null,
              tint = pillFg,
              modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = tab.label,
              color = pillFg,
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      // Tab Content
      AnimatedContent(
        targetState = activeTab,
        transitionSpec = {
          val dur = if (reducedMotion) 0 else 180
          fadeIn(tween(dur)) togetherWith fadeOut(tween(dur / 2))
        },
        label = "exportStyleContent",
      ) { tab ->
        when (tab) {
          ExportStyleTab.COLORS -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              // Curated high-contrast color pairs
              LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
              ) {
                items(QrDesignConfig.ColorPairPresets, key = { it.id }) { preset ->
                  val active = !transparentBackground &&
                    design.foregroundColor == preset.foregroundColor &&
                    design.backgroundColor == preset.backgroundColor
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) palette.accent.copy(alpha = 0.14f) else palette.card,
                    border = BorderStroke(
                      width = if (active) 1.5.dp else 1.dp,
                      color = if (active) palette.accent else palette.line.copy(alpha = 0.8f),
                    ),
                    modifier = Modifier
                      .qrPressFeedback {
                        onTransparentBackgroundChange(false)
                        onUpdateDesign {
                          it.copy(
                            foregroundColor = preset.foregroundColor,
                            backgroundColor = preset.backgroundColor,
                            frameColor = preset.frameColor,
                            transparentBackground = false,
                            gradientEnabled = false,
                          )
                        }
                      }
                      .testTag("export_preset_${preset.id}"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Box(
                        modifier = Modifier
                          .size(18.dp)
                          .clip(CircleShape)
                          .background(Color(preset.backgroundColor))
                          .border(1.dp, palette.line, CircleShape),
                        contentAlignment = Alignment.Center,
                      ) {
                        Box(
                          modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(Color(preset.foregroundColor)),
                        )
                      }
                      Text(
                        text = preset.label,
                        color = if (active) palette.accent else palette.text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                  }
                }
              }

              // Foreground color row
              ColorSwatchSection(
                label = "Foreground",
                selectedColor = design.foregroundColor,
                swatches = QrDesignConfig.SwatchColors,
                hexBadge = formatHexColor(design.foregroundColor),
                onSelect = { color ->
                  onUpdateDesign { it.copy(foregroundColor = color, gradientEnabled = false) }
                },
                onOpenCustom = { customColorTarget = ExportColorTarget.FOREGROUND },
                testTagPrefix = "export_fg",
              )

              // Background color row
              ColorSwatchSection(
                label = "Background",
                selectedColor = if (transparentBackground) -1L else design.backgroundColor,
                swatches = QrDesignConfig.BackgroundSwatchColors,
                hexBadge = if (transparentBackground) "Transparent" else formatHexColor(design.backgroundColor),
                onSelect = { color ->
                  onTransparentBackgroundChange(false)
                  onUpdateDesign { it.copy(backgroundColor = color, transparentBackground = false) }
                },
                onOpenCustom = { customColorTarget = ExportColorTarget.BACKGROUND },
                testTagPrefix = "export_bg",
              )
            }
          }

          ExportStyleTab.FRAMES -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              QrFramePatternSelector(
                selectedStyle = design.frameStyle,
                accentPreviewColor = Color(design.frameColor),
                isKhmer = isKhmer,
                onSelect = { style ->
                  onUpdateDesign { it.copy(frameStyle = style) }
                },
                testTagPrefix = "export_frame",
              )

              AnimatedVisibility(
                visible = design.frameStyle != QrFrameStyle.NONE,
                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
              ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "Frame color",
                      color = palette.text,
                      fontSize = 13.sp,
                      fontWeight = FontWeight.SemiBold,
                      modifier = Modifier.weight(1f),
                    )
                    if (design.frameColor != design.foregroundColor) {
                      Surface(
                        shape = CircleShape,
                        color = palette.card,
                        border = qrCardBorder(),
                        modifier = Modifier
                          .qrPressFeedback {
                            onUpdateDesign { it.copy(frameColor = it.foregroundColor) }
                          }
                          .testTag("export_frame_match_fg"),
                      ) {
                        Text(
                          text = "Match FG",
                          color = palette.accent,
                          fontSize = 11.5.sp,
                          fontWeight = FontWeight.Bold,
                          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                      }
                    }
                  }

                  ColorSwatchSection(
                    label = null,
                    selectedColor = design.frameColor,
                    swatches = QrDesignConfig.SwatchColors,
                    hexBadge = formatHexColor(design.frameColor),
                    onSelect = { color ->
                      onUpdateDesign { it.copy(frameColor = color) }
                    },
                    onOpenCustom = { customColorTarget = ExportColorTarget.FRAME },
                    testTagPrefix = "export_frame_color",
                  )

                  Column {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = "Stroke weight",
                        color = palette.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                      )
                      Text(
                        text = "${design.frameThicknessDp.toInt()} dp",
                        color = palette.muted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                    Slider(
                      value = design.frameThicknessDp,
                      onValueChange = { v -> onUpdateDesign { it.copy(frameThicknessDp = v.coerceIn(1f, 8f)) } },
                      valueRange = 1f..8f,
                      colors = SliderDefaults.colors(
                        thumbColor = palette.accent,
                        activeTrackColor = palette.accent,
                      ),
                      modifier = Modifier.testTag("export_frame_thickness_slider"),
                    )
                  }

                  if (design.frameStyle == QrFrameStyle.SCAN_BADGE) {
                    OutlinedTextField(
                      value = design.captionText,
                      onValueChange = { raw ->
                        onUpdateDesign { it.copy(captionText = raw.take(28)) }
                      },
                      label = { Text("Badge label") },
                      placeholder = { Text("SCAN ME") },
                      singleLine = true,
                      shape = RoundedCornerShape(14.dp),
                      colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.line,
                        focusedTextColor = palette.text,
                        unfocusedTextColor = palette.text,
                      ),
                      modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_frame_badge_input"),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  customColorTarget?.let { target ->
    val initialColor = when (target) {
      ExportColorTarget.FOREGROUND -> design.foregroundColor
      ExportColorTarget.BACKGROUND -> design.backgroundColor
      ExportColorTarget.FRAME -> design.frameColor
    }
    QrCustomColorPickerDialog(
      title = target.title,
      initialColor = initialColor,
      onApply = { argb ->
        when (target) {
          ExportColorTarget.FOREGROUND -> onUpdateDesign { it.copy(foregroundColor = argb, gradientEnabled = false) }
          ExportColorTarget.BACKGROUND -> {
            onTransparentBackgroundChange(false)
            onUpdateDesign { it.copy(backgroundColor = argb, transparentBackground = false) }
          }
          ExportColorTarget.FRAME -> onUpdateDesign { it.copy(frameColor = argb) }
        }
        customColorTarget = null
      },
      onDismiss = { customColorTarget = null },
    )
  }
}

@Composable
fun QrFramePatternSelector(
  selectedStyle: QrFrameStyle,
  accentPreviewColor: Color,
  isKhmer: Boolean,
  onSelect: (QrFrameStyle) -> Unit,
  modifier: Modifier = Modifier,
  testTagPrefix: String = "frame_pattern",
) {
  val palette = qrPalette
  LazyRow(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(vertical = 2.dp),
  ) {
    items(QrFrameStyle.entries, key = { it.name }) { style ->
      val active = selectedStyle == style
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (active) palette.accent.copy(alpha = 0.14f) else palette.card,
        border = BorderStroke(
          width = if (active) 2.dp else 1.dp,
          color = if (active) palette.accent else palette.line.copy(alpha = 0.8f),
        ),
        modifier = Modifier
          .width(74.dp)
          .qrPressFeedback { onSelect(style) }
          .testTag("${testTagPrefix}_${style.name.lowercase()}"),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          FramePatternMiniIcon(
            style = style,
            strokeColor = if (active) accentPreviewColor else palette.text.copy(alpha = 0.72f),
            qrGlyphColor = palette.muted.copy(alpha = 0.5f),
          )
          Text(
            text = if (isKhmer) style.labelKm else style.label,
            color = if (active) palette.accent else palette.text,
            fontSize = 11.5.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun FramePatternMiniIcon(
  style: QrFrameStyle,
  strokeColor: Color,
  qrGlyphColor: Color,
) {
  Canvas(modifier = Modifier.size(34.dp)) {
    val w = size.width
    val h = size.height
    val strokeW = 2.2.dp.toPx()

    // Miniature 2x2 QR finder dots inside the preview icon
    val innerPad = w * 0.28f
    val dot = w * 0.16f
    val qrBottom = if (style == QrFrameStyle.SCAN_BADGE) h * 0.66f else h - innerPad
    drawRoundRect(qrGlyphColor, Offset(innerPad, innerPad), Size(dot, dot), CornerRadius(2f, 2f))
    drawRoundRect(qrGlyphColor, Offset(w - innerPad - dot, innerPad), Size(dot, dot), CornerRadius(2f, 2f))
    drawRoundRect(qrGlyphColor, Offset(innerPad, qrBottom - dot), Size(dot, dot), CornerRadius(2f, 2f))
    drawCircle(qrGlyphColor, radius = dot * 0.42f, center = Offset(w - innerPad - dot / 2f, qrBottom - dot / 2f))

    when (style) {
      QrFrameStyle.NONE -> {
        // Subtle diagonal slash to indicate frameless
        drawLine(
          color = strokeColor.copy(alpha = 0.35f),
          start = Offset(w * 0.16f, h * 0.84f),
          end = Offset(w * 0.84f, h * 0.16f),
          strokeWidth = 1.6.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }
      QrFrameStyle.ROUNDED -> {
        drawRoundRect(
          color = strokeColor,
          topLeft = Offset(strokeW / 2f, strokeW / 2f),
          size = Size(w - strokeW, h - strokeW),
          cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
          style = Stroke(width = strokeW),
        )
      }
      QrFrameStyle.BORDER -> {
        drawRoundRect(
          color = strokeColor,
          topLeft = Offset(strokeW / 2f, strokeW / 2f),
          size = Size(w - strokeW, h - strokeW),
          cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
          style = Stroke(width = strokeW),
        )
      }
      QrFrameStyle.DASHED -> {
        drawRoundRect(
          color = strokeColor,
          topLeft = Offset(strokeW / 2f, strokeW / 2f),
          size = Size(w - strokeW, h - strokeW),
          cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
          style = Stroke(
            width = strokeW,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 3.5.dp.toPx()), 0f),
          ),
        )
      }
      QrFrameStyle.DOUBLE -> {
        drawRoundRect(
          color = strokeColor,
          topLeft = Offset(1.5f, 1.5f),
          size = Size(w - 3f, h - 3f),
          cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
          style = Stroke(width = 1.5.dp.toPx()),
        )
        val inset = 4.2.dp.toPx()
        drawRoundRect(
          color = strokeColor,
          topLeft = Offset(inset, inset),
          size = Size(w - inset * 2f, h - inset * 2f),
          cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
          style = Stroke(width = 1.1.dp.toPx()),
        )
      }
      QrFrameStyle.CORNERS -> {
        val arm = w * 0.28f
        val pad = 2.dp.toPx()
        val r = w - pad
        val b = h - pad
        val path = Path().apply {
          moveTo(pad, pad + arm); lineTo(pad, pad); lineTo(pad + arm, pad)
          moveTo(r - arm, pad); lineTo(r, pad); lineTo(r, pad + arm)
          moveTo(pad, b - arm); lineTo(pad, b); lineTo(pad + arm, b)
          moveTo(r - arm, b); lineTo(r, b); lineTo(r, b - arm)
        }
        drawPath(
          path = path,
          color = strokeColor,
          style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
      }
      QrFrameStyle.SCAN_BADGE -> {
        drawRoundRect(
          color = strokeColor,
          topLeft = Offset(strokeW / 2f, strokeW / 2f),
          size = Size(w - strokeW, h - strokeW),
          cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
          style = Stroke(width = 1.8.dp.toPx()),
        )
        drawRoundRect(
          color = strokeColor,
          topLeft = Offset(4.dp.toPx(), h * 0.72f),
          size = Size(w - 8.dp.toPx(), h * 0.2f),
          cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        )
      }
    }
  }
}

@Composable
private fun ColorSwatchSection(
  label: String?,
  selectedColor: Long,
  swatches: List<Color>,
  hexBadge: String,
  onSelect: (Long) -> Unit,
  onOpenCustom: () -> Unit,
  testTagPrefix: String,
) {
  val palette = qrPalette
  val reducedMotion = isReducedMotion
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    if (label != null) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = label,
          color = palette.text,
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.weight(1f),
        )
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = palette.card,
          border = qrCardBorder(),
        ) {
          Text(
            text = hexBadge,
            color = palette.muted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }
    }

    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(9.dp),
      contentPadding = PaddingValues(vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      item(key = "custom") {
        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(palette.card)
            .border(1.5.dp, palette.accent, CircleShape)
            .clickable(onClick = onOpenCustom)
            .testTag("${testTagPrefix}_custom"),
          contentAlignment = Alignment.Center,
        ) {
          Text("+", color = palette.accent, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
      }
      items(swatches, key = { it.toArgb() }) { swatch ->
        val argb = swatch.toArgb().toLong() and 0xFFFFFFFFL
        val selected = argb == selectedColor
        val scale by animateFloatAsState(
          targetValue = if (selected) 1.14f else 1f,
          animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.65f, stiffness = 480f),
          label = "exportSwatchScale",
        )
        val checkTint = if (QrReadabilityChecker.contrastRatio(0xFFFFFFFF.toInt(), argb.toInt()) >= 3.5) {
          Color.White
        } else {
          Color(0xFF0F172A)
        }
        Box(
          modifier = Modifier
            .size(32.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(swatch)
            .border(
              width = if (selected) 2.5.dp else 1.dp,
              color = if (selected) palette.accent else palette.line,
              shape = CircleShape,
            )
            .clickable { onSelect(argb) }
            .testTag("${testTagPrefix}_${String.format(Locale.US, "%06X", 0xFFFFFF and argb.toInt())}"),
          contentAlignment = Alignment.Center,
        ) {
          if (selected) {
            Icon(
              imageVector = Icons.Rounded.Check,
              contentDescription = null,
              tint = checkTint,
              modifier = Modifier.size(15.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
fun QrCustomColorPickerDialog(
  title: String,
  initialColor: Long,
  onApply: (Long) -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = qrPalette
  val strings = appStrings
  var hexInput by remember(initialColor) {
    mutableStateOf(String.format(Locale.US, "%06X", 0xFFFFFF and initialColor.toInt()))
  }
  var r by remember(initialColor) { mutableIntStateOf(((initialColor shr 16) and 0xFF).toInt()) }
  var g by remember(initialColor) { mutableIntStateOf(((initialColor shr 8) and 0xFF).toInt()) }
  var b by remember(initialColor) { mutableIntStateOf((initialColor and 0xFF).toInt()) }
  val previewColor = Color(r, g, b)

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.card,
    title = { Text(title, color = palette.text, fontWeight = FontWeight.Bold) },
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
        OutlinedTextField(
          value = hexInput,
          onValueChange = { raw ->
            val clean = raw.uppercase(Locale.US).filter { it in "0123456789ABCDEF" }.take(6)
            hexInput = clean
            if (clean.length == 6) {
              val parsed = clean.toInt(16)
              r = (parsed shr 16) and 0xFF
              g = (parsed shr 8) and 0xFF
              b = parsed and 0xFF
            }
          },
          label = { Text("Hex (#RRGGBB)") },
          placeholder = { Text("2563EB") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_color_hex_input"),
        )
        Text("Red: $r", color = palette.muted, fontSize = 12.sp)
        Slider(
          value = r.toFloat(),
          onValueChange = {
            r = it.toInt()
            hexInput = String.format(Locale.US, "%02X%02X%02X", r, g, b)
          },
          valueRange = 0f..255f,
        )
        Text("Green: $g", color = palette.muted, fontSize = 12.sp)
        Slider(
          value = g.toFloat(),
          onValueChange = {
            g = it.toInt()
            hexInput = String.format(Locale.US, "%02X%02X%02X", r, g, b)
          },
          valueRange = 0f..255f,
        )
        Text("Blue: $b", color = palette.muted, fontSize = 12.sp)
        Slider(
          value = b.toFloat(),
          onValueChange = {
            b = it.toInt()
            hexInput = String.format(Locale.US, "%02X%02X%02X", r, g, b)
          },
          valueRange = 0f..255f,
        )
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          val argb = (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
          onApply(argb)
        },
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("custom_color_apply"),
      ) {
        Text("Apply", color = palette.accent, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Text(strings.cancel, color = palette.muted)
      }
    },
  )
}

private fun formatHexColor(argb: Long): String {
  return String.format(Locale.US, "#%06X", 0xFFFFFF and argb.toInt())
}
