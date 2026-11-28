package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CollectionWithItems
import com.example.data.QrRecordEntity
import com.example.model.QrDesignConfig
import com.example.model.QrPixelStyle
import com.example.model.QrType
import com.example.qr.QrEngine
import com.example.ui.components.QrMatrixCanvas
import com.example.ui.components.QrMotion
import com.example.ui.components.QrSharedKeys
import com.example.ui.components.QrStaggeredReveal
import com.example.ui.components.QrThumbnail
import com.example.ui.components.qrPressFeedback
import com.example.ui.components.qrSharedBounds
import com.example.ui.components.qrSharedElement
import com.example.ui.localization.AppLanguage
import com.example.ui.theme.appStrings
import com.example.ui.theme.isReducedMotion
import com.example.ui.theme.qrCardBorder
import com.example.ui.theme.qrCardElevation
import com.example.ui.theme.qrPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
  searchQuery: String,
  onSearchChange: (String) -> Unit,
  allRecords: List<QrRecordEntity>,
  createdRecords: List<QrRecordEntity>,
  scannedRecords: List<QrRecordEntity>,
  favoriteRecords: List<QrRecordEntity>,
  collections: List<CollectionWithItems>,
  language: AppLanguage,
  updateAvailable: Boolean = false,
  onOpenUpdates: () -> Unit = {},
  onOpenThemePicker: () -> Unit,
  onOpenSettings: () -> Unit,
  onNavigateCreate: (QrType) -> Unit,
  onNavigateScan: () -> Unit,
  onScanFromGallery: () -> Unit,
  onOpenBatch: () -> Unit,
  onOpenTemplates: () -> Unit,
  onOpenCollections: () -> Unit,
  onOpenRecord: (QrRecordEntity) -> Unit,
  onEditRecord: (QrRecordEntity) -> Unit,
  onShareRecord: (QrRecordEntity) -> Unit,
  onCopyRecord: (QrRecordEntity) -> Unit,
  onToggleFavorite: (QrRecordEntity) -> Unit,
  onDeleteRecord: (QrRecordEntity) -> Unit,
) {
  val palette = qrPalette
  val strings = appStrings
  val isKhmer = language == AppLanguage.KHMER

  val filteredRecords = remember(searchQuery, allRecords) {
    if (searchQuery.isBlank()) emptyList()
    else allRecords.filter {
      it.name.contains(searchQuery, ignoreCase = true) ||
        it.rawPayload.contains(searchQuery, ignoreCase = true) ||
        it.qrType.contains(searchQuery, ignoreCase = true)
    }
  }

  var pendingDelete by remember { mutableStateOf<QrRecordEntity?>(null) }

  val reducedMotion = isReducedMotion

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.background)
      .statusBarsPadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Pinned Header & Search Bar so focus stays intact during crossfade
    Column(
      modifier = Modifier
        .widthIn(max = 600.dp)
        .fillMaxWidth()
        .padding(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 10.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      QrStaggeredReveal(index = 0) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier
              .qrSharedElement(QrSharedKeys.BRAND_BADGE, zIndexInOverlay = 1f)
              .size(36.dp)
              .clip(RoundedCornerShape(11.dp))
              .background(palette.accent),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.QrCode2,
              contentDescription = strings.appName,
              tint = Color.White,
              modifier = Modifier.size(21.dp),
            )
          }
          Spacer(Modifier.width(10.dp))
          Text(
            text = strings.appName,
            color = palette.text,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
              .qrSharedBounds(QrSharedKeys.BRAND_TITLE, zIndexInOverlay = 1f)
              .weight(1f),
          )
          Box {
            Surface(
              shape = CircleShape,
              color = palette.card,
              border = qrCardBorder(),
              modifier = Modifier
                .size(40.dp)
                .qrCardElevation(CircleShape, 6.dp)
                .qrPressFeedback(onOpenUpdates)
                .testTag("home_updates_button"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Rounded.SystemUpdate,
                  contentDescription = strings.updatesTitle,
                  tint = palette.accent,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
            if (updateAvailable) {
              Box(
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .size(10.dp)
                  .clip(CircleShape)
                  .background(palette.accent),
              )
            }
          }
          Spacer(Modifier.width(8.dp))
          Surface(
            shape = CircleShape,
            color = palette.card,
            border = qrCardBorder(),
            modifier = Modifier
              .size(40.dp)
              .qrCardElevation(CircleShape, 6.dp)
              .qrPressFeedback(onOpenThemePicker)
              .testTag("home_theme_button"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = strings.chooseTheme,
                tint = palette.accent,
                modifier = Modifier.size(20.dp),
              )
            }
          }
          Spacer(Modifier.width(8.dp))
          Surface(
            shape = CircleShape,
            color = palette.card,
            border = qrCardBorder(),
            modifier = Modifier
              .qrSharedBounds(QrSharedKeys.OVERLAY_SETTINGS)
              .size(40.dp)
              .qrCardElevation(CircleShape, 6.dp)
              .qrPressFeedback(onOpenSettings)
              .testTag("home_settings_button"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = strings.settings,
                tint = palette.text,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }

      // Search field 48 high, radius 16
      QrStaggeredReveal(index = 1) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = palette.card,
          border = qrCardBorder(),
          modifier = Modifier
            .qrSharedBounds(QrSharedKeys.SEARCH_BAR)
            .fillMaxWidth()
            .height(48.dp)
            .qrCardElevation(RoundedCornerShape(16.dp), 6.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = null,
              tint = palette.muted,
              modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
              if (searchQuery.isEmpty()) {
                Text(
                  text = strings.searchSavedQr,
                  color = palette.muted,
                  fontSize = 14.5.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              BasicTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                singleLine = true,
                textStyle = TextStyle(
                  color = palette.text,
                  fontSize = 14.5.sp,
                  fontWeight = FontWeight.Medium,
                ),
                cursorBrush = SolidColor(palette.accent),
                modifier = Modifier.fillMaxWidth().testTag("home_search_input"),
              )
            }
            AnimatedVisibility(
              visible = searchQuery.isNotEmpty(),
              enter = fadeIn(tween(if (reducedMotion) 0 else 160)) + scaleIn(tween(if (reducedMotion) 0 else 160), initialScale = 0.8f),
              exit = fadeOut(tween(if (reducedMotion) 0 else 120)) + scaleOut(tween(if (reducedMotion) 0 else 120), targetScale = 0.8f),
            ) {
              IconButton(
                onClick = { onSearchChange("") },
                modifier = Modifier.size(32.dp),
              ) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = palette.muted, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      }
    }

    AnimatedContent(
      targetState = searchQuery.isNotBlank(),
      transitionSpec = { QrMotion.crossfadeSpec(reducedMotion) },
      label = "homeSearchCrossfade",
      modifier = Modifier.weight(1f).fillMaxWidth(),
    ) { isSearching ->
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
          start = 18.dp,
          end = 18.dp,
          top = 4.dp,
          bottom = 170.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (isSearching) {
          item {
            SectionHeader(title = "${strings.searchSavedQr} (${filteredRecords.size})")
          }
          if (filteredRecords.isEmpty()) {
            item {
              EmptyHomeCard(title = strings.noSavedQrTitle, subtitle = strings.noSavedQrSubtitle)
            }
          } else {
            items(filteredRecords, key = { "search_${it.id}" }) { record ->
              Box(modifier = Modifier.animateItem()) {
                HomeQrRow(
                  record = record,
                  isKhmer = isKhmer,
                  onOpen = { onOpenRecord(record) },
                  onEdit = { onEditRecord(record) },
                  onShare = { onShareRecord(record) },
                  onCopy = { onCopyRecord(record) },
                  onToggleFav = { onToggleFavorite(record) },
                  onDelete = { pendingDelete = record },
                )
              }
            }
          }
        } else {
          // Hero Card
          item {
            QrStaggeredReveal(index = 2) {
            val heroMatrix = remember { QrEngine.encode("https://qrstudio.app", false) }
            val heroAccentInt = palette.accent.toArgb().toLong() and 0xFFFFFFFFL
            Surface(
          shape = RoundedCornerShape(28.dp),
          color = palette.accent,
          modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .qrCardElevation(RoundedCornerShape(28.dp), 14.dp)
            .qrPressFeedback { onNavigateCreate(QrType.WEBSITE) }
            .testTag("home_hero_create"),
        ) {
          Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.newQrTitle,
                color = Color.White,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
              )
              Spacer(Modifier.height(6.dp))
              Text(
                text = strings.newQrSubtitle,
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
              )
              Spacer(Modifier.height(16.dp))
              Row(
                modifier = Modifier
                  .clip(CircleShape)
                  .background(Color.White)
                  .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = strings.create,
                  color = palette.accent,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                  contentDescription = null,
                  tint = palette.accent,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
            Spacer(Modifier.width(12.dp))
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = Color.White,
              modifier = Modifier
                .qrSharedBounds(QrSharedKeys.QR_PREVIEW_SURFACE)
                .size(104.dp)
                .rotate(4f),
            ) {
              Box(modifier = Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
                if (heroMatrix != null) {
                  QrMatrixCanvas(
                    matrix = heroMatrix,
                    design = QrDesignConfig(
                      foregroundColor = heroAccentInt,
                      backgroundColor = 0xFFFFFFFF,
                      pixelStyle = QrPixelStyle.ROUNDED,
                      quietZoneModules = 1,
                    ),
                    modifier = Modifier.fillMaxSize(),
                  )
                }
              }
            }
          }
        }
        }
      }

      // Row 1 shortcuts: Create, Scan, Gallery
      item {
        QrStaggeredReveal(index = 3) {
        Row(
          modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          HomeShortcutTile(
            icon = Icons.Rounded.QrCode2,
            label = strings.create,
            onClick = { onNavigateCreate(QrType.WEBSITE) },
            modifier = Modifier.weight(1f).testTag("shortcut_create"),
          )
          HomeShortcutTile(
            icon = Icons.Rounded.QrCodeScanner,
            label = strings.scan,
            onClick = onNavigateScan,
            modifier = Modifier.weight(1f).testTag("shortcut_scan"),
          )
          HomeShortcutTile(
            icon = Icons.Rounded.PhotoLibrary,
            label = strings.gallery,
            onClick = onScanFromGallery,
            modifier = Modifier.weight(1f).testTag("shortcut_gallery"),
          )
        }
        }
      }

      // Row 2 shortcuts: Batch, Templates, Collections
      item {
        QrStaggeredReveal(index = 4) {
        Row(
          modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          HomeShortcutTile(
            icon = Icons.Rounded.DynamicFeed,
            label = strings.batch,
            onClick = onOpenBatch,
            modifier = Modifier
              .weight(1f)
              .qrSharedBounds(QrSharedKeys.OVERLAY_BATCH)
              .testTag("shortcut_batch"),
          )
          HomeShortcutTile(
            icon = Icons.Rounded.AutoAwesomeMosaic,
            label = strings.templates,
            onClick = onOpenTemplates,
            modifier = Modifier
              .weight(1f)
              .qrSharedBounds(QrSharedKeys.OVERLAY_TEMPLATES)
              .testTag("shortcut_templates"),
          )
          HomeShortcutTile(
            icon = Icons.Rounded.FolderOpen,
            label = strings.collections,
            onClick = onOpenCollections,
            modifier = Modifier
              .weight(1f)
              .qrSharedBounds(QrSharedKeys.OVERLAY_COLLECTIONS)
              .testTag("shortcut_collections"),
          )
        }
        }
      }

      // QR Category quick chips
      item {
        QrStaggeredReveal(index = 5) {
        val quickTypes = listOf(
          QrType.WEBSITE, QrType.WIFI, QrType.CONTACT, QrType.TEXT,
          QrType.WHATSAPP, QrType.EVENT, QrType.EMAIL, QrType.LOCATION
        )
        LazyRow(
          modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(quickTypes, key = { it.name }) { qrType ->
            Surface(
              shape = RoundedCornerShape(19.dp),
              color = palette.card,
              border = qrCardBorder(),
              modifier = Modifier
                .height(38.dp)
                .qrCardElevation(RoundedCornerShape(19.dp), 4.dp)
                .qrPressFeedback { onNavigateCreate(qrType) },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = qrType.icon,
                  contentDescription = null,
                  tint = palette.accent,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                  text = qrType.label(isKhmer),
                  color = palette.text,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }
        }
      }

      // Favorites strip
      if (favoriteRecords.isNotEmpty()) {
        item {
          SectionHeader(title = strings.favorites)
        }
        item {
          LazyRow(
            modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(favoriteRecords.take(8), key = { "fav_${it.id}" }) { rec ->
              Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.card,
                border = qrCardBorder(),
                modifier = Modifier
                  .width(132.dp)
                  .qrCardElevation(RoundedCornerShape(18.dp), 6.dp)
                  .qrPressFeedback { onOpenRecord(rec) },
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  QrThumbnail(payload = rec.rawPayload, design = rec.designConfig(), size = 68.dp)
                  Spacer(Modifier.height(8.dp))
                  Text(
                    text = rec.name,
                    color = palette.text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = rec.typeEnum().label(isKhmer),
                    color = palette.muted,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                  )
                }
              }
            }
          }
        }
      }

      // Saved Collections horizontal cards
      if (collections.isNotEmpty()) {
        item {
          SectionHeader(
            title = strings.savedCollections,
            actionLabel = strings.seeAll,
            onAction = onOpenCollections,
          )
        }
        item {
          LazyRow(
            modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(collections, key = { "col_${it.collection.id}" }) { col ->
              Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.card,
                border = qrCardBorder(),
                modifier = Modifier
                  .width(156.dp)
                  .qrCardElevation(RoundedCornerShape(18.dp), 6.dp)
                  .qrPressFeedback(onOpenCollections),
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                      modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.accent.copy(alpha = 0.14f)),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                      text = "${col.items.size}",
                      color = palette.muted,
                      fontSize = 13.sp,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  Spacer(Modifier.height(10.dp))
                  Text(
                    text = col.collection.name,
                    color = palette.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }

      // Recently Created
      item {
        SectionHeader(title = strings.recentCreated)
      }
      if (createdRecords.isEmpty()) {
        item {
          EmptyHomeCard(
            title = strings.noSavedQrTitle,
            subtitle = strings.noSavedQrSubtitle,
            onClick = { onNavigateCreate(QrType.WEBSITE) },
          )
        }
      } else {
        items(createdRecords.take(4), key = { "created_${it.id}" }) { record ->
          Box(modifier = Modifier.animateItem()) {
            HomeQrRow(
              record = record,
              isKhmer = isKhmer,
              onOpen = { onOpenRecord(record) },
              onEdit = { onEditRecord(record) },
              onShare = { onShareRecord(record) },
              onCopy = { onCopyRecord(record) },
              onToggleFav = { onToggleFavorite(record) },
              onDelete = { pendingDelete = record },
            )
          }
        }
      }

      // Recently Scanned
      if (scannedRecords.isNotEmpty()) {
        item {
          SectionHeader(title = strings.recentScanned)
        }
        items(scannedRecords.take(4), key = { "scanned_${it.id}" }) { record ->
          Box(modifier = Modifier.animateItem()) {
            HomeQrRow(
              record = record,
              isKhmer = isKhmer,
              onOpen = { onOpenRecord(record) },
              onEdit = { onEditRecord(record) },
              onShare = { onShareRecord(record) },
              onCopy = { onCopyRecord(record) },
              onToggleFav = { onToggleFavorite(record) },
              onDelete = { pendingDelete = record },
            )
          }
        }
      }
      }
    }
    }
  }

  pendingDelete?.let { target ->
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      containerColor = palette.card,
      titleContentColor = palette.text,
      textContentColor = palette.muted,
      title = { Text(strings.deleteConfirmTitle, fontWeight = FontWeight.Bold) },
      text = { Text("${strings.deleteConfirmBody}\n\n\"${target.name}\"") },
      confirmButton = {
        TextButton(onClick = {
          onDeleteRecord(target)
          pendingDelete = null
        }) {
          Text(strings.delete, color = palette.danger, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDelete = null }) {
          Text(strings.cancel, color = palette.muted)
        }
      },
    )
  }
}

@Composable
private fun HomeShortcutTile(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = qrPalette
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = palette.card,
    border = qrCardBorder(),
    modifier = modifier
      .qrCardElevation(RoundedCornerShape(18.dp), 6.dp)
      .qrPressFeedback(onClick),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(palette.accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = label, tint = palette.accent, modifier = Modifier.size(20.dp))
      }
      Spacer(Modifier.height(8.dp))
      Text(
        text = label,
        color = palette.text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun SectionHeader(
  title: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
) {
  val palette = qrPalette
  Row(
    modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(top = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      color = palette.text,
      fontSize = 17.sp,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.weight(1f),
    )
    if (actionLabel != null && onAction != null) {
      Text(
        text = actionLabel,
        color = palette.accent,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
          .clip(RoundedCornerShape(12.dp))
          .clickable(onClick = onAction)
          .padding(horizontal = 8.dp, vertical = 4.dp),
      )
    }
  }
}

@Composable
fun HomeQrRow(
  record: QrRecordEntity,
  isKhmer: Boolean,
  onOpen: () -> Unit,
  onEdit: () -> Unit,
  onShare: () -> Unit,
  onCopy: () -> Unit,
  onToggleFav: () -> Unit,
  onDelete: () -> Unit,
) {
  val palette = qrPalette
  val strings = appStrings
  var menuExpanded by remember { mutableStateOf(false) }
  val dateStr = remember(record.updatedAt) {
    SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(record.updatedAt))
  }

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = palette.card,
    border = qrCardBorder(),
    modifier = Modifier
      .widthIn(max = 600.dp)
      .fillMaxWidth()
      .qrCardElevation(RoundedCornerShape(18.dp), 6.dp)
      .qrPressFeedback(onOpen),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      QrThumbnail(
        payload = record.rawPayload,
        design = record.designConfig(),
        size = 44.dp,
      )
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = record.name,
          color = palette.text,
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = "${record.typeEnum().label(isKhmer)} • $dateStr",
          color = palette.muted,
          fontSize = 12.5.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      IconButton(onClick = onToggleFav, modifier = Modifier.size(40.dp)) {
        Icon(
          imageVector = if (record.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
          contentDescription = strings.favorites,
          tint = if (record.isFavorite) palette.accent else palette.muted,
          modifier = Modifier.size(20.dp),
        )
      }
      Box {
        IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(40.dp)) {
          Icon(Icons.Rounded.MoreVert, contentDescription = "More actions", tint = palette.muted, modifier = Modifier.size(20.dp))
        }
        DropdownMenu(
          expanded = menuExpanded,
          onDismissRequest = { menuExpanded = false },
          containerColor = palette.card,
        ) {
          DropdownMenuItem(
            text = { Text(strings.edit, color = palette.text) },
            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = palette.accent) },
            onClick = { menuExpanded = false; onEdit() },
          )
          DropdownMenuItem(
            text = { Text(strings.share, color = palette.text) },
            leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null, tint = palette.text) },
            onClick = { menuExpanded = false; onShare() },
          )
          DropdownMenuItem(
            text = { Text(strings.copy, color = palette.text) },
            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = palette.text) },
            onClick = { menuExpanded = false; onCopy() },
          )
          DropdownMenuItem(
            text = { Text(strings.delete, color = palette.danger) },
            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = palette.danger) },
            onClick = { menuExpanded = false; onDelete() },
          )
        }
      }
      Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = palette.muted.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
    }
  }
}

@Composable
private fun EmptyHomeCard(
  title: String,
  subtitle: String,
  onClick: (() -> Unit)? = null,
) {
  val palette = qrPalette
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = palette.card,
    border = qrCardBorder(),
    modifier = Modifier
      .widthIn(max = 600.dp)
      .fillMaxWidth()
      .qrCardElevation(RoundedCornerShape(20.dp), 6.dp)
      .then(if (onClick != null) Modifier.qrPressFeedback(onClick) else Modifier),
  ) {
    Row(
      modifier = Modifier.padding(18.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(46.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(palette.accent.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = palette.accent, modifier = Modifier.size(24.dp))
      }
      Spacer(Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, color = palette.muted, fontSize = 13.sp)
      }
    }
  }
}
