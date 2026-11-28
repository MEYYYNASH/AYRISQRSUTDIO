package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BuiltInTemplates
import com.example.model.QrTemplateModel
import com.example.ui.components.QrMotion
import com.example.ui.components.QrSharedKeys
import com.example.ui.components.QrThumbnail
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
fun TemplatesScreen(
  templates: List<QrTemplateModel>,
  selectedTemplateId: String?,
  language: AppLanguage,
  onApplyTemplate: (QrTemplateModel) -> Unit,
  onDeleteCustomTemplate: (String) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val palette = qrPalette
  val strings = appStrings
  val isKhmer = language == AppLanguage.KHMER
  var selectedCategory by remember { mutableStateOf("All") }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.background)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    Row(
      modifier = Modifier
        .qrSharedBounds(QrSharedKeys.OVERLAY_TEMPLATES)
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.text)
      }
      Text(strings.templates, color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
    }

    val reducedMotion = isReducedMotion
    LazyRow(
      contentPadding = PaddingValues(horizontal = 18.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(BuiltInTemplates.categories) { cat ->
        val active = selectedCategory == cat
        val bg by animateColorAsState(
          targetValue = if (active) palette.island else palette.card,
          animationSpec = tween(if (reducedMotion) 0 else 220, easing = EaseOutEasing),
          label = "tplCatBg",
        )
        val fg by animateColorAsState(
          targetValue = if (active) Color.White else palette.text,
          animationSpec = tween(if (reducedMotion) 0 else 220, easing = EaseOutEasing),
          label = "tplCatFg",
        )
        Surface(
          shape = RoundedCornerShape(19.dp),
          color = bg,
          border = if (active) null else qrCardBorder(),
          modifier = Modifier
            .height(38.dp)
            .qrPressFeedback { selectedCategory = cat },
        ) {
          Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text(cat, color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }

    Spacer(Modifier.height(10.dp))

    AnimatedContent(
      targetState = selectedCategory,
      transitionSpec = { QrMotion.crossfadeSpec(reducedMotion) },
      label = "templatesCategoryCrossfade",
      modifier = Modifier.weight(1f).fillMaxWidth(),
    ) { activeCategory ->
      val categoryItems = remember(templates, activeCategory) {
        if (activeCategory == "All") templates
        else templates.filter { it.category.equals(activeCategory, ignoreCase = true) }
      }
      LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(categoryItems, key = { it.id }) { tpl ->
          val selected = tpl.id == selectedTemplateId
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.card,
            border = if (selected) BorderStroke(2.dp, palette.accent) else qrCardBorder(),
            modifier = Modifier
              .animateItem()
              .qrCardElevation(RoundedCornerShape(20.dp), 8.dp)
              .qrPressFeedback {
                onApplyTemplate(tpl)
                onBack()
              },
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              QrThumbnail(payload = "https://qrstudio.app", design = tpl.design, size = 96.dp)
              Spacer(Modifier.height(10.dp))
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(tpl.displayName(isKhmer), color = palette.text, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(tpl.category, color = palette.muted, fontSize = 12.sp, maxLines = 1)
                }
                if (!tpl.isBuiltIn) {
                  IconButton(onClick = { onDeleteCustomTemplate(tpl.id) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = palette.danger, modifier = Modifier.size(18.dp))
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
