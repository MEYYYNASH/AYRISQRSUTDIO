package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.QrDesignConfig
import com.example.model.QrFormState
import com.example.model.QrLogoPreset
import com.example.model.QrPixelStyle
import com.example.model.QrTemplateModel
import com.example.model.QrType
import com.example.ui.CreateUiState
import com.example.ui.components.QrCodePreviewCard
import com.example.ui.components.QrSharedKeys
import com.example.ui.components.QrStaggeredReveal
import com.example.ui.components.QrThumbnail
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
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateScreen(
  state: CreateUiState,
  templates: List<QrTemplateModel>,
  language: AppLanguage,
  onSelectType: (QrType) -> Unit,
  onUpdateForm: ((QrFormState) -> QrFormState) -> Unit,
  onUpdateDesign: ((QrDesignConfig) -> QrDesignConfig) -> Unit,
  onApplyTemplate: (QrTemplateModel) -> Unit,
  onGenerateAndSave: (onScrollToQr: () -> Unit) -> Unit,
  onOpenDesignStudio: () -> Unit,
  onOpenExport: () -> Unit,
  onOpenTemplatesLibrary: () -> Unit,
  onScrollDirectionChanged: (Boolean) -> Unit,
) {
  val palette = qrPalette
  val strings = appStrings
  val isKhmer = language == AppLanguage.KHMER
  val listState = rememberLazyListState()
  val scope = rememberCoroutineScope()
  var showTypeSearchSheet by remember { mutableStateOf(false) }

  // Collapse island tools when scrolling down, return on scroll up
  var prevIndex by remember { mutableIntStateOf(0) }
  var prevOffset by remember { mutableIntStateOf(0) }
  val scrollTick by remember {
    derivedStateOf { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
  }
  LaunchedEffect(scrollTick) {
    val (idx, off) = scrollTick
    if (idx > prevIndex || (idx == prevIndex && off > prevOffset + 18)) {
      onScrollDirectionChanged(false)
    } else if (idx < prevIndex || (idx == prevIndex && off < prevOffset - 18) || (idx == 0 && off == 0)) {
      onScrollDirectionChanged(true)
    }
    prevIndex = idx
    prevOffset = off
  }

  // Shake offset on validation failure
  val shakeOffset = remember { Animatable(0f) }
  val reducedMotion = isReducedMotion
  LaunchedEffect(state.shakeNonce) {
    if (state.shakeNonce > 0 && !reducedMotion) {
      val deltas = listOf(-14f, 14f, -10f, 10f, -5f, 5f, 0f)
      deltas.forEach { d ->
        shakeOffset.animateTo(d, tween(45))
      }
    }
  }

  LazyColumn(
    state = listState,
    modifier = Modifier
      .fillMaxSize()
      .background(palette.background)
      .statusBarsPadding(),
    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 24.dp, bottom = 170.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Title
    item {
      QrStaggeredReveal(index = 0) {
      Row(
        modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.tabCreate,
          color = palette.text,
          fontSize = 30.sp,
          fontWeight = FontWeight.ExtraBold,
          letterSpacing = (-0.9).sp,
          modifier = Modifier.weight(1f),
        )
        Surface(
          shape = CircleShape,
          color = palette.card,
          border = qrCardBorder(),
          modifier = Modifier
            .qrSharedBounds(QrSharedKeys.DESIGN_STUDIO_CTA)
            .height(38.dp)
            .qrCardElevation(CircleShape, 5.dp)
            .qrPressFeedback(onOpenDesignStudio)
            .testTag("create_open_design_studio"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.Tune, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.designStudio, color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
          }
        }
      }
      }
    }

    // Scrollable QR Type chip row + search chip
    item {
      QrStaggeredReveal(index = 1) {
      LazyRow(
        modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        item {
          Surface(
            shape = RoundedCornerShape(19.dp),
            color = palette.card,
            border = qrCardBorder(),
            modifier = Modifier
              .height(38.dp)
              .qrCardElevation(RoundedCornerShape(19.dp), 4.dp)
              .qrPressFeedback { showTypeSearchSheet = true }
              .testTag("create_type_search_chip"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Rounded.Search, contentDescription = "All QR types", tint = palette.accent, modifier = Modifier.size(18.dp))
            }
          }
        }
        items(QrType.entries, key = { it.name }) { type ->
          val selected = state.selectedType == type
          val chipBg by animateColorAsState(
            targetValue = if (selected) palette.island else palette.card,
            animationSpec = tween(if (reducedMotion) 0 else 220, easing = EaseOutEasing),
            label = "typeChipBg",
          )
          val chipFg by animateColorAsState(
            targetValue = if (selected) Color.White else palette.text,
            animationSpec = tween(if (reducedMotion) 0 else 220, easing = EaseOutEasing),
            label = "typeChipFg",
          )
          val iconTint by animateColorAsState(
            targetValue = if (selected) Color.White else palette.accent,
            animationSpec = tween(if (reducedMotion) 0 else 220, easing = EaseOutEasing),
            label = "typeChipIcon",
          )
          Surface(
            shape = RoundedCornerShape(19.dp),
            color = chipBg,
            border = if (selected) null else qrCardBorder(),
            modifier = Modifier
              .height(38.dp)
              .qrCardElevation(RoundedCornerShape(19.dp), 4.dp)
              .qrPressFeedback { onSelectType(type) }
              .testTag("qr_type_chip_${type.name.lowercase()}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 13.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = type.icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = type.label(isKhmer),
                color = chipFg,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
              )
            }
          }
        }
      }
      }
    }

    // QR Preview Card (always prominent)
    item(key = "qr_preview_card") {
      QrStaggeredReveal(index = 2) {
      Surface(
        shape = RoundedCornerShape(26.dp),
        color = palette.card,
        border = qrCardBorder(),
        modifier = Modifier
          .qrSharedBounds(QrSharedKeys.QR_PREVIEW_SURFACE)
          .widthIn(max = 600.dp)
          .fillMaxWidth()
          .qrCardElevation(RoundedCornerShape(26.dp), 12.dp),
      ) {
        AnimatedContent(
          targetState = state.matrix != null && state.payload.isNotBlank(),
          transitionSpec = {
            val dur = if (reducedMotion) 0 else 260
            (fadeIn(tween(dur, easing = EaseOutEasing)) + scaleIn(tween(dur, easing = EaseOutEasing), initialScale = 0.94f)) togetherWith
              (fadeOut(tween(dur / 2)) + scaleOut(tween(dur / 2), targetScale = 0.96f))
          },
          label = "createQrPreviewSwap",
        ) { hasQr ->
          Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            if (hasQr && state.matrix != null) {
              QrCodePreviewCard(
                matrix = state.matrix,
                design = state.design,
                maxQrWidth = 220.dp,
                revealNonce = state.generateAnimationNonce,
              )
              state.readability?.let { report ->
                Spacer(Modifier.height(12.dp))
                ReadabilityStatusBanner(report = report, isKhmer = isKhmer)
              }
              Spacer(Modifier.height(14.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = 0.14f))
                    .qrPressFeedback {
                      onGenerateAndSave {
                        scope.launch { listState.animateScrollToItem(2) }
                      }
                    }
                    .testTag("create_save_btn"),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                ) {
                  Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(strings.saveToHistory, color = palette.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Row(
                  modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(palette.accent)
                    .qrPressFeedback(onOpenExport)
                    .testTag("create_export_btn"),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                ) {
                  Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(strings.export, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
              }
            } else {
              Box(
                modifier = Modifier
                  .size(170.dp)
                  .clip(RoundedCornerShape(22.dp))
                  .background(palette.background),
                contentAlignment = Alignment.Center,
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier = Modifier.padding(16.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = null,
                    tint = palette.muted.copy(alpha = 0.5f),
                    modifier = Modifier.size(48.dp),
                  )
                  Spacer(Modifier.height(8.dp))
                  Text(
                    text = strings.fillRequiredHint,
                    color = palette.muted,
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center,
                  )
                }
              }
            }
          }
        }
      }
      }
    }

    // Form Card for selected QR Type
    item {
      QrStaggeredReveal(index = 3) {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.card,
        border = qrCardBorder(),
        modifier = Modifier
          .widthIn(max = 600.dp)
          .fillMaxWidth()
          .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
          .qrCardElevation(RoundedCornerShape(20.dp), 8.dp),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          AnimatedContent(
            targetState = state.selectedType,
            transitionSpec = {
              val dur = if (reducedMotion) 0 else 220
              fadeIn(tween(dur, easing = EaseOutEasing)) togetherWith fadeOut(tween(dur / 2))
            },
            label = "createFormTypeSwap",
          ) { activeType ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.accent.copy(alpha = 0.14f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(activeType.icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(
                  text = activeType.label(isKhmer),
                  color = palette.text,
                  fontSize = 17.sp,
                  fontWeight = FontWeight.Bold,
                )
              }

              QrTypeFormFields(
                type = activeType,
                form = state.form,
                errors = state.fieldErrors,
                onUpdateForm = onUpdateForm,
              )
            }
          }

          // Optional QR record name
          QrLabeledInput(
            label = strings.qrNameOptional,
            required = false,
            value = state.form.qrName,
            onValueChange = { v -> onUpdateForm { it.copy(qrName = v) } },
            placeholder = "e.g. Storefront Link",
          )
        }
      }
      }
    }

    // Templates Row
    item {
      Row(
        modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(strings.templates, color = palette.text, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text(
          text = strings.seeAll,
          color = palette.accent,
          fontSize = 13.5.sp,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenTemplatesLibrary)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
    }

    item {
      LazyRow(
        modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(templates, key = { it.id }) { tpl ->
          val isSelected = state.selectedTemplateId == tpl.id
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.card,
            border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, palette.accent) else qrCardBorder(),
            modifier = Modifier
              .width(116.dp)
              .qrCardElevation(RoundedCornerShape(18.dp), 5.dp)
              .qrPressFeedback { onApplyTemplate(tpl) }
              .testTag("template_card_${tpl.id}"),
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              QrThumbnail(
                payload = state.payload.ifBlank { "https://qrstudio.app" },
                design = tpl.design,
                size = 64.dp,
              )
              Spacer(Modifier.height(6.dp))
              Text(
                text = tpl.displayName(isKhmer),
                color = palette.text,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    // Quick Style, Logo & Color Strip
    item {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.card,
        border = qrCardBorder(),
        modifier = Modifier
          .widthIn(max = 600.dp)
          .fillMaxWidth()
          .qrCardElevation(RoundedCornerShape(20.dp), 6.dp),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(strings.style, color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(
              text = strings.designStudio,
              color = palette.accent,
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenDesignStudio)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }

          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(QrPixelStyle.entries, key = { it.name }) { style ->
              val active = state.design.pixelStyle == style
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (active) palette.island else palette.background,
                modifier = Modifier
                  .height(36.dp)
                  .qrPressFeedback { onUpdateDesign { it.copy(pixelStyle = style) } },
              ) {
                Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                  Text(
                    text = if (isKhmer) style.labelKm else style.label,
                    color = if (active) Color.White else palette.text,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }

          Text(strings.logo, color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf(QrLogoPreset.NONE, QrLogoPreset.LINK, QrLogoPreset.WIFI, QrLogoPreset.STAR), key = { it.name }) { logo ->
              val active = state.design.logoPreset == logo
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (active) palette.island else palette.background,
                modifier = Modifier
                  .height(36.dp)
                  .qrPressFeedback { onUpdateDesign { it.copy(logoPreset = logo) } },
              ) {
                Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                  Text(
                    text = if (isKhmer) logo.labelKm else logo.label,
                    color = if (active) Color.White else palette.text,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }

          Text(strings.color, color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(QrDesignConfig.SwatchColors.take(12), key = { it.toArgb() }) { swatch ->
              val swatchLong = swatch.toArgb().toLong() and 0xFFFFFFFFL
              val selected = state.design.foregroundColor == swatchLong
              Box(
                modifier = Modifier
                  .size(32.dp)
                  .clip(CircleShape)
                  .background(swatch)
                  .then(
                    if (selected) Modifier.border(3.dp, palette.accent, CircleShape)
                    else Modifier.border(1.dp, palette.line, CircleShape)
                  )
                  .qrPressFeedback { onUpdateDesign { it.copy(foregroundColor = swatchLong) } },
              )
            }
          }
        }
      }
    }
  }

  if (showTypeSearchSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var q by remember { mutableStateOf("") }
    ModalBottomSheet(
      onDismissRequest = { showTypeSearchSheet = false },
      sheetState = sheetState,
      containerColor = palette.card,
      shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("All QR types", color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        QrLabeledInput(
          label = "Filter types",
          required = false,
          value = q,
          onValueChange = { q = it },
          placeholder = "Wi-Fi, vCard, Event...",
        )
        val filtered = QrType.entries.filter {
          q.isBlank() || it.labelEn.contains(q, true) || it.labelKm.contains(q, true)
        }
        LazyColumn(
          modifier = Modifier.height(340.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(filtered, key = { it.name }) { type ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.background)
                .clickable {
                  onSelectType(type)
                  showTypeSearchSheet = false
                }
                .padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(type.icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
              Spacer(Modifier.width(12.dp))
              Text(type.label(isKhmer), color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun QrTypeFormFields(
  type: QrType,
  form: QrFormState,
  errors: Map<String, String>,
  onUpdateForm: ((QrFormState) -> QrFormState) -> Unit,
) {
  val palette = qrPalette
  val strings = appStrings
  val context = LocalContext.current

  when (type) {
    QrType.WEBSITE, QrType.APP -> {
      QrLabeledInput(
        label = if (type == QrType.APP) "App Store / Play Store URL" else "Website URL",
        required = true,
        value = form.url,
        onValueChange = { v -> onUpdateForm { it.copy(url = v) } },
        placeholder = "https://example.com",
        error = errors["url"],
        keyboardType = KeyboardType.Uri,
        testTag = "input_url",
      )
    }

    QrType.FILE -> {
      InfoCallout("A File QR stores a web link to the hosted file, not the file bytes themselves.")
      QrLabeledInput(
        label = "File link URL",
        required = true,
        value = form.url,
        onValueChange = { v -> onUpdateForm { it.copy(url = v) } },
        placeholder = "https://example.com/menu.pdf",
        error = errors["url"],
        keyboardType = KeyboardType.Uri,
        testTag = "input_url",
      )
    }

    QrType.WIFI -> {
      QrLabeledInput(
        label = "Network name (SSID)",
        required = true,
        value = form.wifiSsid,
        onValueChange = { v -> onUpdateForm { it.copy(wifiSsid = v) } },
        placeholder = "Cafe_Guest_WiFi",
        error = errors["wifiSsid"],
        testTag = "input_wifi_ssid",
      )
      var showPass by remember { mutableStateOf(false) }
      if (form.wifiSecurity != "nopass") {
        QrLabeledInput(
          label = "Password",
          required = true,
          value = form.wifiPassword,
          onValueChange = { v -> onUpdateForm { it.copy(wifiPassword = v) } },
          placeholder = "••••••••",
          error = errors["wifiPassword"],
          isPassword = !showPass,
          trailingContent = {
            Text(
              text = if (showPass) strings.hide else strings.show,
              color = palette.accent,
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { showPass = !showPass }
                .padding(horizontal = 8.dp, vertical = 4.dp),
            )
          },
          testTag = "input_wifi_password",
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("WPA" to "WPA/WPA2", "WEP" to "WEP", "nopass" to "Open").forEach { (sec, label) ->
          val active = form.wifiSecurity == sec
          Box(
            modifier = Modifier
              .weight(1f)
              .height(40.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(if (active) palette.accent else palette.background)
              .clickable { onUpdateForm { it.copy(wifiSecurity = sec) } },
            contentAlignment = Alignment.Center,
          ) {
            Text(label, color = if (active) Color.White else palette.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
          }
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Hidden network", color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Switch(
          checked = form.wifiHidden,
          onCheckedChange = { v -> onUpdateForm { it.copy(wifiHidden = v) } },
          colors = SwitchDefaults.colors(checkedTrackColor = palette.accent),
        )
      }
    }

    QrType.TEXT -> {
      QrLabeledInput(
        label = "Text content",
        required = true,
        value = form.textBody,
        onValueChange = { v -> onUpdateForm { it.copy(textBody = v) } },
        placeholder = "Enter plain text or Khmer message...",
        error = errors["textBody"],
        singleLine = false,
        testTag = "input_text_body",
      )
    }

    QrType.CONTACT -> {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        QrLabeledInput(
          label = "First name",
          required = true,
          value = form.firstName,
          onValueChange = { v -> onUpdateForm { it.copy(firstName = v) } },
          placeholder = "Sokha",
          error = errors["firstName"],
          modifier = Modifier.weight(1f),
        )
        QrLabeledInput(
          label = "Last name",
          required = false,
          value = form.lastName,
          onValueChange = { v -> onUpdateForm { it.copy(lastName = v) } },
          placeholder = "Chan",
          modifier = Modifier.weight(1f),
        )
      }
      QrLabeledInput(
        label = "Display name",
        required = false,
        value = form.displayName,
        onValueChange = { v -> onUpdateForm { it.copy(displayName = v) } },
        placeholder = "Sokha Chan",
      )
      QrLabeledInput(
        label = "Phone",
        required = true,
        value = form.phone,
        onValueChange = { v -> onUpdateForm { it.copy(phone = v) } },
        placeholder = "+855 12 345 678",
        error = errors["phone"],
        keyboardType = KeyboardType.Phone,
      )
      QrLabeledInput(
        label = "Secondary phone",
        required = false,
        value = form.secondaryPhone,
        onValueChange = { v -> onUpdateForm { it.copy(secondaryPhone = v) } },
        placeholder = "+855 23 000 111",
        error = errors["secondaryPhone"],
        keyboardType = KeyboardType.Phone,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        QrLabeledInput(
          label = "Company",
          required = false,
          value = form.company,
          onValueChange = { v -> onUpdateForm { it.copy(company = v) } },
          placeholder = "Studio Co.",
          modifier = Modifier.weight(1f),
        )
        QrLabeledInput(
          label = "Job title",
          required = false,
          value = form.jobTitle,
          onValueChange = { v -> onUpdateForm { it.copy(jobTitle = v) } },
          placeholder = "Designer",
          modifier = Modifier.weight(1f),
        )
      }
      QrLabeledInput(
        label = "Email",
        required = false,
        value = form.email,
        onValueChange = { v -> onUpdateForm { it.copy(email = v) } },
        placeholder = "name@company.com",
        error = errors["email"],
        keyboardType = KeyboardType.Email,
      )
      QrLabeledInput(
        label = "Website",
        required = false,
        value = form.url,
        onValueChange = { v -> onUpdateForm { it.copy(url = v) } },
        placeholder = "https://company.com",
        error = errors["url"],
        keyboardType = KeyboardType.Uri,
      )
      QrLabeledInput(
        label = "Address",
        required = false,
        value = form.address,
        onValueChange = { v -> onUpdateForm { it.copy(address = v) } },
        placeholder = "Phnom Penh",
      )
      QrLabeledInput(
        label = "Notes",
        required = false,
        value = form.notes,
        onValueChange = { v -> onUpdateForm { it.copy(notes = v) } },
        placeholder = "Additional info",
      )
    }

    QrType.PHONE -> {
      QrLabeledInput(
        label = "Phone number",
        required = true,
        value = form.phone,
        onValueChange = { v -> onUpdateForm { it.copy(phone = v) } },
        placeholder = "+855 12 345 678",
        error = errors["phone"],
        keyboardType = KeyboardType.Phone,
      )
    }

    QrType.SMS -> {
      QrLabeledInput(
        label = "Phone number",
        required = true,
        value = form.phone,
        onValueChange = { v -> onUpdateForm { it.copy(phone = v) } },
        placeholder = "+855 12 345 678",
        error = errors["phone"],
        keyboardType = KeyboardType.Phone,
      )
      QrLabeledInput(
        label = "Message",
        required = false,
        value = form.message,
        onValueChange = { v -> onUpdateForm { it.copy(message = v) } },
        placeholder = "Hi there!",
        singleLine = false,
      )
    }

    QrType.EMAIL -> {
      QrLabeledInput(
        label = "Email address",
        required = true,
        value = form.email,
        onValueChange = { v -> onUpdateForm { it.copy(email = v) } },
        placeholder = "hello@example.com",
        error = errors["email"],
        keyboardType = KeyboardType.Email,
      )
      QrLabeledInput(
        label = "Subject",
        required = false,
        value = form.subject,
        onValueChange = { v -> onUpdateForm { it.copy(subject = v) } },
        placeholder = "Project inquiry",
      )
      QrLabeledInput(
        label = "Message",
        required = false,
        value = form.message,
        onValueChange = { v -> onUpdateForm { it.copy(message = v) } },
        placeholder = "Write your email body...",
        singleLine = false,
      )
    }

    QrType.WHATSAPP -> {
      QrLabeledInput(
        label = "WhatsApp number (with country code)",
        required = true,
        value = form.phone,
        onValueChange = { v -> onUpdateForm { it.copy(phone = v) } },
        placeholder = "85512345678",
        error = errors["phone"],
        keyboardType = KeyboardType.Phone,
      )
      QrLabeledInput(
        label = "Prefilled message",
        required = false,
        value = form.message,
        onValueChange = { v -> onUpdateForm { it.copy(message = v) } },
        placeholder = "Hello, I would like to order...",
        singleLine = false,
      )
    }

    QrType.TELEGRAM, QrType.FACEBOOK, QrType.INSTAGRAM, QrType.TIKTOK, QrType.YOUTUBE, QrType.LINKEDIN, QrType.X_TWITTER -> {
      QrLabeledInput(
        label = "${type.labelEn} link or @username",
        required = true,
        value = form.socialInput,
        onValueChange = { v -> onUpdateForm { it.copy(socialInput = v) } },
        placeholder = "@username or full profile URL",
        error = errors["socialInput"],
      )
    }

    QrType.LOCATION -> {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        QrLabeledInput(
          label = "Latitude",
          required = true,
          value = form.latitude,
          onValueChange = { v -> onUpdateForm { it.copy(latitude = v) } },
          placeholder = "11.5564",
          error = errors["latitude"],
          keyboardType = KeyboardType.Decimal,
          modifier = Modifier.weight(1f),
        )
        QrLabeledInput(
          label = "Longitude",
          required = true,
          value = form.longitude,
          onValueChange = { v -> onUpdateForm { it.copy(longitude = v) } },
          placeholder = "104.9282",
          error = errors["longitude"],
          keyboardType = KeyboardType.Decimal,
          modifier = Modifier.weight(1f),
        )
      }
      QrLabeledInput(
        label = "Address / place label",
        required = false,
        value = form.locationLabel,
        onValueChange = { v -> onUpdateForm { it.copy(locationLabel = v) } },
        placeholder = "Phnom Penh",
      )
    }

    QrType.EVENT -> {
      QrLabeledInput(
        label = "Event title",
        required = true,
        value = form.eventTitle,
        onValueChange = { v -> onUpdateForm { it.copy(eventTitle = v) } },
        placeholder = "Product Launch",
        error = errors["eventTitle"],
      )
      QrLabeledInput(
        label = "Location",
        required = false,
        value = form.eventLocation,
        onValueChange = { v -> onUpdateForm { it.copy(eventLocation = v) } },
        placeholder = "Hall A",
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PickerButtonField(
          label = "Start date",
          value = form.startDate,
          icon = Icons.Rounded.CalendarMonth,
          modifier = Modifier.weight(1f),
          onClick = {
            pickDate(context, form.startDate) { picked -> onUpdateForm { it.copy(startDate = picked) } }
          },
        )
        PickerButtonField(
          label = "Start time",
          value = form.startTime,
          icon = Icons.Rounded.Schedule,
          modifier = Modifier.weight(1f),
          onClick = {
            pickTime(context, form.startTime) { picked -> onUpdateForm { it.copy(startTime = picked) } }
          },
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PickerButtonField(
          label = "End date",
          value = form.endDate,
          icon = Icons.Rounded.CalendarMonth,
          error = errors["endDate"],
          modifier = Modifier.weight(1f),
          onClick = {
            pickDate(context, form.endDate) { picked -> onUpdateForm { it.copy(endDate = picked) } }
          },
        )
        PickerButtonField(
          label = "End time",
          value = form.endTime,
          icon = Icons.Rounded.Schedule,
          modifier = Modifier.weight(1f),
          onClick = {
            pickTime(context, form.endTime) { picked -> onUpdateForm { it.copy(endTime = picked) } }
          },
        )
      }
      QrLabeledInput(
        label = "Description",
        required = false,
        value = form.eventDescription,
        onValueChange = { v -> onUpdateForm { it.copy(eventDescription = v) } },
        placeholder = "Event notes",
        singleLine = false,
      )
    }

    QrType.COUPON -> {
      InfoCallout("Coupon QR encodes offer text only; QRStudio does not redeem or validate coupons.")
      QrLabeledInput(
        label = "Coupon code",
        required = true,
        value = form.couponCode,
        onValueChange = { v -> onUpdateForm { it.copy(couponCode = v) } },
        placeholder = "SAVE20",
        error = errors["couponCode"],
      )
      QrLabeledInput(
        label = "Offer summary",
        required = true,
        value = form.couponOffer,
        onValueChange = { v -> onUpdateForm { it.copy(couponOffer = v) } },
        placeholder = "20% off all drinks",
        error = errors["couponOffer"],
      )
      QrLabeledInput(
        label = "Expiry date",
        required = false,
        value = form.couponExpiry,
        onValueChange = { v -> onUpdateForm { it.copy(couponExpiry = v) } },
        placeholder = "2026-12-31",
      )
      QrLabeledInput(
        label = "Store URL",
        required = false,
        value = form.url,
        onValueChange = { v -> onUpdateForm { it.copy(url = v) } },
        placeholder = "https://store.example.com",
        error = errors["url"],
      )
    }

    QrType.PAYMENT -> {
      InfoCallout("Formats standard PayPal.me or UPI payment links only. No bank processing or balance verification is performed.")
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("PAYPAL" to "PayPal.me", "UPI" to "UPI URI").forEach { (id, label) ->
          val active = form.paymentProvider == id
          Box(
            modifier = Modifier
              .weight(1f)
              .height(40.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(if (active) palette.accent else palette.background)
              .clickable { onUpdateForm { it.copy(paymentProvider = id) } },
            contentAlignment = Alignment.Center,
          ) {
            Text(label, color = if (active) Color.White else palette.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
          }
        }
      }
      QrLabeledInput(
        label = if (form.paymentProvider == "UPI") "UPI ID" else "PayPal.me username",
        required = true,
        value = form.paymentHandle,
        onValueChange = { v -> onUpdateForm { it.copy(paymentHandle = v) } },
        placeholder = if (form.paymentProvider == "UPI") "merchant@upi" else "yourname",
        error = errors["paymentHandle"],
      )
      QrLabeledInput(
        label = "Amount",
        required = false,
        value = form.paymentAmount,
        onValueChange = { v -> onUpdateForm { it.copy(paymentAmount = v) } },
        placeholder = "15.00",
        error = errors["paymentAmount"],
        keyboardType = KeyboardType.Decimal,
      )
    }
  }
}

@Composable
private fun InfoCallout(text: String) {
  val palette = qrPalette
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(palette.accent.copy(alpha = 0.10f))
      .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(Icons.Rounded.Info, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
    Spacer(Modifier.width(8.dp))
    Text(text = text, color = palette.text.copy(alpha = 0.85f), fontSize = 12.sp)
  }
}

@Composable
fun QrLabeledInput(
  label: String,
  required: Boolean,
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  modifier: Modifier = Modifier,
  error: String? = null,
  singleLine: Boolean = true,
  isPassword: Boolean = false,
  keyboardType: KeyboardType = KeyboardType.Text,
  trailingContent: (@Composable () -> Unit)? = null,
  testTag: String? = null,
) {
  val palette = qrPalette
  val strings = appStrings
  var focused by remember { mutableStateOf(false) }

  Column(modifier = modifier.fillMaxWidth()) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        text = label,
        color = palette.text,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.SemiBold,
      )
      Spacer(Modifier.width(5.dp))
      if (required) {
        Text("*", color = palette.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
      } else {
        Text(strings.optionalTag, color = palette.muted, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
      }
    }
    Spacer(Modifier.height(6.dp))
    val borderColor = when {
      error != null -> palette.danger
      focused -> palette.accent
      else -> palette.line
    }
    val ringMod = if (focused && error == null) {
      Modifier.border(3.dp, palette.accent.copy(alpha = 0.18f), RoundedCornerShape(16.dp)).padding(2.dp)
    } else Modifier

    Box(modifier = ringMod) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .then(if (singleLine) Modifier.height(48.dp) else Modifier.padding(vertical = 2.dp))
          .clip(RoundedCornerShape(14.dp))
          .background(palette.background)
          .border(1.dp, borderColor, RoundedCornerShape(14.dp))
          .padding(horizontal = 14.dp, vertical = if (singleLine) 0.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
          if (value.isEmpty()) {
            Text(placeholder, color = palette.muted.copy(alpha = 0.75f), fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
          BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else 3,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            textStyle = TextStyle(color = palette.text, fontSize = 14.5.sp, fontWeight = FontWeight.Medium),
            cursorBrush = SolidColor(palette.accent),
            modifier = Modifier
              .fillMaxWidth()
              .onFocusChanged { focused = it.isFocused }
              .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
          )
        }
        trailingContent?.invoke()
      }
    }
    if (error != null) {
      Spacer(Modifier.height(4.dp))
      Text(error, color = palette.danger, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
  }
}

@Composable
private fun PickerButtonField(
  label: String,
  value: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  modifier: Modifier = Modifier,
  error: String? = null,
  onClick: () -> Unit,
) {
  val palette = qrPalette
  Column(modifier = modifier) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(label, color = palette.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
      Spacer(Modifier.width(4.dp))
      Text("*", color = palette.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
    Spacer(Modifier.height(6.dp))
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(palette.background)
        .border(1.dp, if (error != null) palette.danger else palette.line, RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text(value, color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
    if (error != null) {
      Spacer(Modifier.height(4.dp))
      Text(error, color = palette.danger, fontSize = 12.sp)
    }
  }
}

private fun pickDate(context: android.content.Context, current: String, onPicked: (String) -> Unit) {
  val parts = current.split("-")
  val cal = Calendar.getInstance()
  val y = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
  val m = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
  val d = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
  DatePickerDialog(context, { _, year, month, day ->
    onPicked(String.format("%04d-%02d-%02d", year, month + 1, day))
  }, y, m, d).show()
}

private fun pickTime(context: android.content.Context, current: String, onPicked: (String) -> Unit) {
  val parts = current.split(":")
  val h = parts.getOrNull(0)?.toIntOrNull() ?: 9
  val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
  TimePickerDialog(context, { _, hour, min ->
    onPicked(String.format("%02d:%02d", hour, min))
  }, h, m, true).show()
}
