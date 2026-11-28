package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CollectionWithItems
import com.example.data.QrCollectionEntity
import com.example.data.QrRecordEntity
import com.example.ui.components.LocalAnimatedVisibilityScope
import com.example.ui.components.LocalSharedTransitionScope
import com.example.ui.components.QrSharedKeys
import com.example.ui.components.QrThumbnail
import com.example.ui.components.qrPressFeedback
import com.example.ui.components.qrSharedBounds
import com.example.ui.theme.EaseOutEasing
import com.example.ui.theme.appStrings
import com.example.ui.theme.isReducedMotion
import com.example.ui.theme.qrCardBorder
import com.example.ui.theme.qrCardElevation
import com.example.ui.theme.qrPalette

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CollectionsScreen(
  collections: List<CollectionWithItems>,
  allRecords: List<QrRecordEntity>,
  onCreateCollection: (String) -> Unit,
  onRenameCollection: (Long, String) -> Unit,
  onToggleCollectionFavorite: (QrCollectionEntity) -> Unit,
  onDeleteCollection: (Long) -> Unit,
  onAddQrToCollection: (collectionId: Long, qrId: Long) -> Unit,
  onRemoveQrFromCollection: (collectionId: Long, qrId: Long) -> Unit,
  onOpenRecord: (QrRecordEntity) -> Unit,
  onBack: () -> Unit,
) {
  var selectedCollectionId by remember { mutableStateOf<Long?>(null) }
  BackHandler {
    if (selectedCollectionId != null) selectedCollectionId = null else onBack()
  }

  val palette = qrPalette
  val strings = appStrings
  var searchQuery by remember { mutableStateOf("") }
  var showCreateDialog by remember { mutableStateOf(false) }
  var renameColTarget by remember { mutableStateOf<QrCollectionEntity?>(null) }
  var showAddQrPicker by remember { mutableStateOf(false) }

  val activeDetail = collections.firstOrNull { it.collection.id == selectedCollectionId }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.background)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    Row(
      modifier = Modifier
        .qrSharedBounds(QrSharedKeys.OVERLAY_COLLECTIONS)
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = {
        if (activeDetail != null) selectedCollectionId = null else onBack()
      }) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.text)
      }
      Text(
        text = activeDetail?.collection?.name ?: strings.collections,
        color = palette.text,
        fontSize = 20.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.weight(1f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (activeDetail != null) {
        IconButton(onClick = { renameColTarget = activeDetail.collection }) {
          Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = strings.rename, tint = palette.text)
        }
        IconButton(onClick = {
          onDeleteCollection(activeDetail.collection.id)
          selectedCollectionId = null
        }) {
          Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = palette.danger)
        }
        IconButton(onClick = { showAddQrPicker = true }) {
          Icon(Icons.Rounded.Add, contentDescription = "Add QR", tint = palette.accent)
        }
      } else {
        Row(
          modifier = Modifier
            .height(38.dp)
            .clip(CircleShape)
            .background(palette.accent)
            .qrPressFeedback { showCreateDialog = true }
            .padding(horizontal = 14.dp)
            .testTag("collections_create_btn"),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("New", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
      }
    }

    val reducedMotion = isReducedMotion
    SharedTransitionLayout(modifier = Modifier.weight(1f)) {
      val nestedSharedScope = this
      AnimatedContent(
        targetState = activeDetail,
        transitionSpec = {
          val dur = if (reducedMotion) 0 else 280
          val drillingIn = targetState != null
          val enter = slideInHorizontally(tween(dur, easing = EaseOutEasing)) { if (drillingIn) it / 8 else -it / 8 } +
            fadeIn(tween(dur, easing = EaseOutEasing))
          val exit = slideOutHorizontally(tween(dur / 2, easing = EaseOutEasing)) { if (drillingIn) -it / 10 else it / 10 } +
            fadeOut(tween(dur / 2))
          enter togetherWith exit
        },
        label = "collectionsDetailTransition",
        modifier = Modifier.fillMaxSize(),
      ) { detail ->
        CompositionLocalProvider(
          LocalSharedTransitionScope provides nestedSharedScope,
          LocalAnimatedVisibilityScope provides this@AnimatedContent,
        ) {
    if (detail == null) {
      Column(modifier = Modifier.fillMaxSize()) {
      Box(modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
        QrLabeledInput(
          label = "Search collections",
          required = false,
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = "Business, Wi-Fi, Café...",
        )
      }

      val visible = collections.filter {
        searchQuery.isBlank() || it.collection.name.contains(searchQuery, true)
      }

      if (visible.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = palette.accent, modifier = Modifier.size(44.dp))
            Text("No collections yet", color = palette.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text("Group QR codes for Business, Wi-Fi, Events, or Personal use.", color = palette.muted, fontSize = 13.5.sp)
          }
        }
      } else {
        LazyVerticalGrid(
          columns = GridCells.Fixed(2),
          contentPadding = PaddingValues(18.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(visible, key = { it.collection.id }) { colWithItems ->
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = palette.card,
              border = qrCardBorder(),
              modifier = Modifier
                .animateItem()
                .qrSharedBounds(QrSharedKeys.collectionCard(colWithItems.collection.id))
                .qrCardElevation(RoundedCornerShape(20.dp), 8.dp)
                .qrPressFeedback { selectedCollectionId = colWithItems.collection.id },
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                // 2x2 QR thumbnail preview
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.background)
                    .padding(6.dp),
                ) {
                  val thumbs = colWithItems.items.take(4)
                  if (thumbs.isEmpty()) {
                    Icon(
                      Icons.Rounded.FolderOpen,
                      contentDescription = null,
                      tint = palette.accent.copy(alpha = 0.5f),
                      modifier = Modifier.size(34.dp).align(Alignment.Center),
                    )
                  } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                      Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                        thumbs.getOrNull(0)?.let {
                          QrThumbnail(it.rawPayload, it.designConfig(), size = 44.dp, modifier = Modifier.weight(1f))
                        }
                        thumbs.getOrNull(1)?.let {
                          QrThumbnail(it.rawPayload, it.designConfig(), size = 44.dp, modifier = Modifier.weight(1f))
                        }
                      }
                      if (thumbs.size > 2) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                          thumbs.getOrNull(2)?.let {
                            QrThumbnail(it.rawPayload, it.designConfig(), size = 44.dp, modifier = Modifier.weight(1f))
                          }
                          thumbs.getOrNull(3)?.let {
                            QrThumbnail(it.rawPayload, it.designConfig(), size = 44.dp, modifier = Modifier.weight(1f))
                          }
                        }
                      }
                    }
                  }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      colWithItems.collection.name,
                      color = palette.text,
                      fontSize = 14.5.sp,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.qrSharedBounds(QrSharedKeys.collectionTitle(colWithItems.collection.id)),
                    )
                    Text("${colWithItems.items.size} items", color = palette.muted, fontSize = 12.sp)
                  }
                  IconButton(
                    onClick = { onToggleCollectionFavorite(colWithItems.collection) },
                    modifier = Modifier.size(32.dp),
                  ) {
                    Icon(
                      imageVector = if (colWithItems.collection.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                      contentDescription = "Favorite collection",
                      tint = if (colWithItems.collection.isFavorite) palette.accent else palette.muted,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
      }
    } else {
      LazyColumn(
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        item(key = "detail_hero_${detail.collection.id}") {
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.card,
            border = qrCardBorder(),
            modifier = Modifier
              .qrSharedBounds(QrSharedKeys.collectionCard(detail.collection.id))
              .fillMaxWidth()
              .qrCardElevation(RoundedCornerShape(22.dp), 8.dp),
          ) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier
                  .size(46.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(palette.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = palette.accent, modifier = Modifier.size(24.dp))
              }
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = detail.collection.name,
                  color = palette.text,
                  fontSize = 17.sp,
                  fontWeight = FontWeight.ExtraBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.qrSharedBounds(QrSharedKeys.collectionTitle(detail.collection.id)),
                )
                Text(
                  text = "${detail.items.size} items",
                  color = palette.muted,
                  fontSize = 12.5.sp,
                )
              }
              IconButton(
                onClick = { onToggleCollectionFavorite(detail.collection) },
                modifier = Modifier.size(36.dp),
              ) {
                Icon(
                  imageVector = if (detail.collection.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                  contentDescription = "Favorite collection",
                  tint = if (detail.collection.isFavorite) palette.accent else palette.muted,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
        if (detail.items.isEmpty()) {
          item {
            Text("No QR codes in this collection yet. Tap + above to add saved QR codes.", color = palette.muted, fontSize = 14.sp)
          }
        } else {
          items(detail.items, key = { it.id }) { item ->
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = palette.card,
              border = qrCardBorder(),
              modifier = Modifier
                .animateItem()
                .fillMaxWidth()
                .qrCardElevation(RoundedCornerShape(18.dp), 6.dp)
                .qrPressFeedback { onOpenRecord(item) },
            ) {
              Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                QrThumbnail(item.rawPayload, item.designConfig(), size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(item.name, color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                  Text(item.rawPayload, color = palette.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = { onRemoveQrFromCollection(detail.collection.id, item.id) }) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove from collection", tint = palette.danger)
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
  }

  if (showCreateDialog) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showCreateDialog = false },
      containerColor = palette.card,
      title = { Text("New collection", color = palette.text, fontWeight = FontWeight.Bold) },
      text = {
        QrLabeledInput(label = "Collection name", required = true, value = name, onValueChange = { name = it }, placeholder = "Restaurant")
      },
      confirmButton = {
        TextButton(onClick = {
          if (name.isNotBlank()) {
            onCreateCollection(name)
            showCreateDialog = false
          }
        }) { Text("Create", color = palette.accent, fontWeight = FontWeight.Bold) }
      },
      dismissButton = {
        TextButton(onClick = { showCreateDialog = false }) { Text(strings.cancel, color = palette.muted) }
      },
    )
  }

  renameColTarget?.let { col ->
    var name by remember(col.id) { mutableStateOf(col.name) }
    AlertDialog(
      onDismissRequest = { renameColTarget = null },
      containerColor = palette.card,
      title = { Text("Rename collection", color = palette.text, fontWeight = FontWeight.Bold) },
      text = {
        QrLabeledInput(label = "Collection name", required = true, value = name, onValueChange = { name = it }, placeholder = col.name)
      },
      confirmButton = {
        TextButton(onClick = {
          if (name.isNotBlank()) {
            onRenameCollection(col.id, name)
            renameColTarget = null
          }
        }) { Text("Save", color = palette.accent, fontWeight = FontWeight.Bold) }
      },
      dismissButton = {
        TextButton(onClick = { renameColTarget = null }) { Text(strings.cancel, color = palette.muted) }
      },
    )
  }

  if (showAddQrPicker && activeDetail != null) {
    val existingIds = activeDetail.items.map { it.id }.toSet()
    val candidates = allRecords.filter { it.id !in existingIds }
    AlertDialog(
      onDismissRequest = { showAddQrPicker = false },
      containerColor = palette.card,
      title = { Text("Add QR to ${activeDetail.collection.name}", color = palette.text, fontWeight = FontWeight.Bold) },
      text = {
        if (candidates.isEmpty()) {
          Text("All saved QR codes are already in this collection.", color = palette.muted)
        } else {
          LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(candidates, key = { it.id }) { rec ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .background(palette.background)
                  .clickable {
                    onAddQrToCollection(activeDetail.collection.id, rec.id)
                    showAddQrPicker = false
                  }
                  .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                QrThumbnail(rec.rawPayload, rec.designConfig(), size = 36.dp)
                Spacer(Modifier.width(10.dp))
                Text(rec.name, color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showAddQrPicker = false }) { Text(strings.cancel, color = palette.muted) }
      },
    )
  }
}
