package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CollectionWithItems
import com.example.data.QrRecordEntity
import com.example.data.QrRecordSource
import com.example.ui.HistoryFilter
import com.example.ui.components.QrMotion
import com.example.ui.components.QrSharedKeys
import com.example.ui.components.QrStaggeredReveal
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
  allRecords: List<QrRecordEntity>,
  collections: List<CollectionWithItems>,
  filter: HistoryFilter,
  searchQuery: String,
  language: AppLanguage,
  onSearchChange: (String) -> Unit,
  onOpenRecord: (QrRecordEntity) -> Unit,
  onEditRecord: (QrRecordEntity) -> Unit,
  onRenameRecord: (Long, String) -> Unit,
  onDuplicateRecord: (QrRecordEntity) -> Unit,
  onShareRecord: (QrRecordEntity) -> Unit,
  onCopyRecord: (QrRecordEntity) -> Unit,
  onToggleFavorite: (QrRecordEntity) -> Unit,
  onDeleteRecord: (QrRecordEntity) -> Unit,
  onAddToCollection: (collectionId: Long, qrId: Long) -> Unit,
  onCreateQrClick: () -> Unit,
  onScanQrClick: () -> Unit,
  onScrollDirectionChanged: (Boolean) -> Unit,
) {
  val palette = qrPalette
  val strings = appStrings
  val isKhmer = language == AppLanguage.KHMER
  val listState = rememberLazyListState()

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

  val filtered = remember(allRecords, filter, searchQuery) {
    allRecords.filter { rec ->
      val matchesFilter = when (filter) {
        HistoryFilter.CREATED -> rec.sourceEnum() == QrRecordSource.CREATED
        HistoryFilter.SCANNED -> rec.sourceEnum() == QrRecordSource.SCANNED
        HistoryFilter.FAVORITES -> rec.isFavorite
      }
      val matchesQuery = searchQuery.isBlank() ||
        rec.name.contains(searchQuery, true) ||
        rec.rawPayload.contains(searchQuery, true) ||
        rec.qrType.contains(searchQuery, true)
      matchesFilter && matchesQuery
    }
  }

  var renameTarget by remember { mutableStateOf<QrRecordEntity?>(null) }
  var deleteTarget by remember { mutableStateOf<QrRecordEntity?>(null) }
  var collectionTarget by remember { mutableStateOf<QrRecordEntity?>(null) }

  val reducedMotion = isReducedMotion

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.background)
      .statusBarsPadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 600.dp)
        .fillMaxWidth()
        .padding(start = 18.dp, end = 18.dp, top = 24.dp, bottom = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      QrStaggeredReveal(index = 0) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.tabHistory,
            color = palette.text,
            fontSize = 30.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.9).sp,
            modifier = Modifier.weight(1f),
          )
          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(palette.accent.copy(alpha = 0.14f))
              .padding(horizontal = 12.dp, vertical = 6.dp),
          ) {
            AnimatedContent(
              targetState = filter to filtered.size,
              transitionSpec = {
                val dur = if (reducedMotion) 0 else 200
                fadeIn(tween(dur)) togetherWith fadeOut(tween(dur / 2))
              },
              label = "historyFilterBadge",
            ) { (activeFilter, count) ->
              Text(
                text = when (activeFilter) {
                  HistoryFilter.CREATED -> "${strings.createdFilter} ($count)"
                  HistoryFilter.SCANNED -> "${strings.scannedFilter} ($count)"
                  HistoryFilter.FAVORITES -> "${strings.favoritesFilter} ($count)"
                },
                color = palette.accent,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      // Search bar (morphs smoothly with HomeScreen search bar)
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
            Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.muted, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
              if (searchQuery.isEmpty()) {
                Text(strings.searchSavedQr, color = palette.muted, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              BasicTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                singleLine = true,
                textStyle = TextStyle(color = palette.text, fontSize = 14.5.sp, fontWeight = FontWeight.Medium),
                cursorBrush = SolidColor(palette.accent),
                modifier = Modifier.fillMaxWidth().testTag("history_search_input"),
              )
            }
            AnimatedVisibility(
              visible = searchQuery.isNotEmpty(),
              enter = fadeIn(tween(if (reducedMotion) 0 else 160)) + scaleIn(tween(if (reducedMotion) 0 else 160), initialScale = 0.8f),
              exit = fadeOut(tween(if (reducedMotion) 0 else 120)) + scaleOut(tween(if (reducedMotion) 0 else 120), targetScale = 0.8f),
            ) {
              IconButton(onClick = { onSearchChange("") }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = palette.muted, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      }
    }

    AnimatedContent(
      targetState = filter to filtered.isEmpty(),
      transitionSpec = { QrMotion.crossfadeSpec(reducedMotion) },
      label = "historyFilterContentCrossfade",
      modifier = Modifier.weight(1f).fillMaxWidth(),
    ) { (activeFilter, isEmpty) ->
      LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 170.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (isEmpty) {
          item {
            QrStaggeredReveal(index = 0) {
              HistoryEmptyState(
                filter = activeFilter,
                onAction = if (activeFilter == HistoryFilter.SCANNED) onScanQrClick else onCreateQrClick,
              )
            }
          }
        } else {
          items(filtered, key = { it.id }) { record ->
            Box(modifier = Modifier.animateItem()) {
              HistoryRecordCard(
                record = record,
                isKhmer = isKhmer,
                onOpen = { onOpenRecord(record) },
                onRename = { renameTarget = record },
                onEdit = { onEditRecord(record) },
                onDuplicate = { onDuplicateRecord(record) },
                onShare = { onShareRecord(record) },
                onCopy = { onCopyRecord(record) },
                onAddToCollection = { collectionTarget = record },
                onToggleFavorite = { onToggleFavorite(record) },
                onDelete = { deleteTarget = record },
              )
            }
          }
        }
      }
    }
  }

  renameTarget?.let { target ->
    var newName by remember(target.id) { mutableStateOf(target.name) }
    AlertDialog(
      onDismissRequest = { renameTarget = null },
      containerColor = palette.card,
      title = { Text(strings.rename, color = palette.text, fontWeight = FontWeight.Bold) },
      text = {
        QrLabeledInput(
          label = "Name",
          required = true,
          value = newName,
          onValueChange = { newName = it },
          placeholder = "QR Name",
        )
      },
      confirmButton = {
        TextButton(onClick = {
          onRenameRecord(target.id, newName)
          renameTarget = null
        }) { Text("Save", color = palette.accent, fontWeight = FontWeight.Bold) }
      },
      dismissButton = {
        TextButton(onClick = { renameTarget = null }) { Text(strings.cancel, color = palette.muted) }
      },
    )
  }

  deleteTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      containerColor = palette.card,
      title = { Text(strings.deleteConfirmTitle, color = palette.text, fontWeight = FontWeight.Bold) },
      text = { Text("${strings.deleteConfirmBody}\n\n\"${target.name}\"", color = palette.muted) },
      confirmButton = {
        TextButton(onClick = {
          onDeleteRecord(target)
          deleteTarget = null
        }) { Text(strings.delete, color = palette.danger, fontWeight = FontWeight.Bold) }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) { Text(strings.cancel, color = palette.muted) }
      },
    )
  }

  collectionTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { collectionTarget = null },
      containerColor = palette.card,
      title = { Text(strings.addToCollection, color = palette.text, fontWeight = FontWeight.Bold) },
      text = {
        if (collections.isEmpty()) {
          Text("Create a collection from Home -> Collections first.", color = palette.muted)
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            collections.forEach { col ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .background(palette.background)
                  .clickable {
                    onAddToCollection(col.collection.id, target.id)
                    collectionTarget = null
                  }
                  .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(col.collection.name, color = palette.text, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("${col.items.size}", color = palette.muted, fontSize = 12.5.sp)
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { collectionTarget = null }) { Text(strings.cancel, color = palette.muted) }
      },
    )
  }
}

@Composable
private fun HistoryRecordCard(
  record: QrRecordEntity,
  isKhmer: Boolean,
  onOpen: () -> Unit,
  onRename: () -> Unit,
  onEdit: () -> Unit,
  onDuplicate: () -> Unit,
  onShare: () -> Unit,
  onCopy: () -> Unit,
  onAddToCollection: () -> Unit,
  onToggleFavorite: () -> Unit,
  onDelete: () -> Unit,
) {
  val palette = qrPalette
  val strings = appStrings
  var menuOpen by remember { mutableStateOf(false) }
  val dateStr = remember(record.updatedAt) {
    SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault()).format(Date(record.updatedAt))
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
      QrThumbnail(payload = record.rawPayload, design = record.designConfig(), size = 48.dp)
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(record.name, color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
          text = "${record.typeEnum().label(isKhmer)} • $dateStr",
          color = palette.muted,
          fontSize = 12.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      IconButton(onClick = onToggleFavorite, modifier = Modifier.size(40.dp)) {
        Icon(
          imageVector = if (record.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
          contentDescription = strings.favorites,
          tint = if (record.isFavorite) palette.accent else palette.muted,
          modifier = Modifier.size(20.dp),
        )
      }
      Box {
        IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(40.dp)) {
          Icon(Icons.Rounded.MoreVert, contentDescription = "Options", tint = palette.muted, modifier = Modifier.size(20.dp))
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, containerColor = palette.card) {
          DropdownMenuItem(
            text = { Text(strings.rename, color = palette.text) },
            leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null, tint = palette.text) },
            onClick = { menuOpen = false; onRename() },
          )
          DropdownMenuItem(
            text = { Text(strings.edit, color = palette.text) },
            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = palette.accent) },
            onClick = { menuOpen = false; onEdit() },
          )
          DropdownMenuItem(
            text = { Text(strings.duplicate, color = palette.text) },
            leadingIcon = { Icon(Icons.Rounded.FileCopy, contentDescription = null, tint = palette.text) },
            onClick = { menuOpen = false; onDuplicate() },
          )
          DropdownMenuItem(
            text = { Text(strings.addToCollection, color = palette.text) },
            leadingIcon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = palette.text) },
            onClick = { menuOpen = false; onAddToCollection() },
          )
          DropdownMenuItem(
            text = { Text(strings.share, color = palette.text) },
            leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null, tint = palette.text) },
            onClick = { menuOpen = false; onShare() },
          )
          DropdownMenuItem(
            text = { Text(strings.copy, color = palette.text) },
            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = palette.text) },
            onClick = { menuOpen = false; onCopy() },
          )
          DropdownMenuItem(
            text = { Text(strings.delete, color = palette.danger) },
            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = palette.danger) },
            onClick = { menuOpen = false; onDelete() },
          )
        }
      }
      Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = palette.muted.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
    }
  }
}

@Composable
private fun HistoryEmptyState(
  filter: HistoryFilter,
  onAction: () -> Unit,
) {
  val palette = qrPalette
  val strings = appStrings
  val reducedMotion = isReducedMotion
  val inf = rememberInfiniteTransition(label = "emptyPulse")
  val pulse by inf.animateFloat(
    initialValue = 0.96f,
    targetValue = 1.04f,
    animationSpec = infiniteRepeatable(tween(1800, easing = EaseOutEasing), RepeatMode.Reverse),
    label = "pulse",
  )

  Surface(
    shape = RoundedCornerShape(26.dp),
    color = palette.card,
    border = qrCardBorder(),
    modifier = Modifier
      .widthIn(max = 600.dp)
      .fillMaxWidth()
      .padding(top = 16.dp)
      .qrCardElevation(RoundedCornerShape(26.dp), 8.dp),
  ) {
    Column(
      modifier = Modifier.padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier = Modifier
          .size(72.dp)
          .scale(if (reducedMotion) 1f else pulse)
          .clip(RoundedCornerShape(22.dp))
          .background(palette.accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = palette.accent, modifier = Modifier.size(36.dp))
      }
      Spacer(Modifier.height(14.dp))
      Text(strings.noSavedQrTitle, color = palette.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
      Spacer(Modifier.height(6.dp))
      Text(
        text = when (filter) {
          HistoryFilter.CREATED -> "Create and save a QR code to organize it here."
          HistoryFilter.SCANNED -> "Scan any QR code with your camera or gallery and tap Save."
          HistoryFilter.FAVORITES -> "Tap the star icon on any QR code to pin it here."
        },
        color = palette.muted,
        fontSize = 13.5.sp,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(18.dp))
      Box(
        modifier = Modifier
          .clip(CircleShape)
          .background(palette.accent)
          .qrPressFeedback(onAction)
          .padding(horizontal = 22.dp, vertical = 11.dp),
      ) {
        Text(
          text = if (filter == HistoryFilter.SCANNED) strings.scan else strings.create,
          color = Color.White,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}
