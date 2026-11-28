package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.qrCardBorder
import com.example.ui.theme.qrPalette
import com.example.update.UpdateHeroState
import com.example.update.UpdateReleaseItem
import com.example.update.UpdateSheetUiState
import com.example.update.UpdateTab

@Composable
fun UpdateScreen(
  state: UpdateSheetUiState,
  onSelectTab: (UpdateTab) -> Unit,
  onToggleExpandRelease: (String) -> Unit,
  onRefresh: () -> Unit,
  onDownload: (String) -> Unit,
  onBack: () -> Unit,
  onShowToast: (String) -> Unit = {},
) {
  val palette = qrPalette
  val context = LocalContext.current
  val scrollState = rememberScrollState()

  val backgroundColor = palette.background
  val cardColor = palette.card
  val textColor = palette.text
  val mutedColor = palette.muted

  Surface(
    modifier = Modifier
      .fillMaxSize()
      .testTag("update_screen"),
    color = backgroundColor,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(scrollState)
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Top Navigation Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onBack,
            modifier = Modifier
              .size(42.dp)
              .clip(CircleShape)
              .background(cardColor)
              .border(1.dp, palette.line, CircleShape),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Back",
              tint = textColor,
            )
          }
          Spacer(Modifier.width(12.dp))
          Text(
            text = "App Updates",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
          )
        }

        IconButton(
          onClick = onRefresh,
          enabled = !state.isChecking,
          modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(cardColor)
            .border(1.dp, palette.line, CircleShape),
        ) {
          val infinite = rememberInfiniteTransition(label = "spin")
          val angle by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing)),
            label = "spinAngle",
          )
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = "Check updates",
            tint = palette.accent,
            modifier = Modifier.rotate(if (state.isChecking) angle else 0f),
          )
        }
      }

      // Hero Card Status
      UpdateScreenHeroCard(
        state = state,
        onRefresh = onRefresh,
        onDownload = onDownload,
      )

      // Segmented Tabs (Releases vs Actions)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(cardColor)
          .border(1.dp, palette.line, RoundedCornerShape(16.dp))
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        listOf(
          Triple(UpdateTab.RELEASES, "Releases", Icons.Rounded.RocketLaunch),
          Triple(UpdateTab.ACTIONS, "Actions", Icons.Rounded.Bolt),
        ).forEach { (tab, label, icon) ->
          val active = state.selectedTab == tab
          Row(
            modifier = Modifier
              .weight(1f)
              .height(44.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(if (active) palette.accent else Color.Transparent)
              .clickable { onSelectTab(tab) }
              .testTag("update_screen_tab_${tab.name.lowercase()}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = if (active) Color.White else mutedColor,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = label,
              color = if (active) Color.White else mutedColor,
              fontSize = 14.sp,
              fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
            )
          }
        }
      }

      // Tab Content
      if (state.selectedTab == UpdateTab.RELEASES) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(
            text = "ALL RELEASES",
            color = mutedColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp,
          )

          if (state.data.releases.isEmpty()) {
            Card(
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = cardColor),
              border = qrCardBorder(),
            ) {
              Text(
                text = "No releases found.",
                color = mutedColor,
                fontSize = 14.sp,
                modifier = Modifier.padding(20.dp),
              )
            }
          } else {
            state.data.releases.forEach { rel ->
              val expanded = state.expandedReleaseId == rel.id
              ReleaseCardItem(
                release = rel,
                expanded = expanded,
                cardColor = cardColor,
                textColor = textColor,
                mutedColor = mutedColor,
                accentColor = palette.accent,
                onToggleExpand = { onToggleExpandRelease(rel.id) },
                onDownload = { onDownload(rel.downloadUrl) },
              )
            }
          }
        }
      } else {
        // Actions Tab
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(
            text = "GITHUB ACTIONS WORKFLOWS",
            color = mutedColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp,
          )

          if (state.data.workflowRuns.isEmpty()) {
            Card(
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = cardColor),
              border = qrCardBorder(),
            ) {
              Text(
                text = "No workflow runs recorded yet.",
                color = mutedColor,
                fontSize = 14.sp,
                modifier = Modifier.padding(20.dp),
              )
            }
          } else {
            state.data.workflowRuns.forEach { run ->
              Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardColor),
                border = qrCardBorder(),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = run.title,
                      color = textColor,
                      fontSize = 15.sp,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                      text = "${run.workflowName} \u00b7 #${run.runNumber} \u00b7 ${run.branch}",
                      color = mutedColor,
                      fontSize = 12.5.sp,
                    )
                  }
                  Text(
                    text = run.relativeTimeLabel,
                    color = palette.accent,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }
        }
      }

      Spacer(Modifier.height(30.dp))
    }
  }
}

@Composable
private fun UpdateScreenHeroCard(
  state: UpdateSheetUiState,
  onRefresh: () -> Unit,
  onDownload: (String) -> Unit,
) {
  val data = state.data
  val palette = qrPalette

  val accent = palette.accent
  val startColor = accent
  val endColor = Color(0xFF172554)

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(26.dp))
      .background(
        brush = Brush.linearGradient(
          colors = listOf(startColor, endColor),
          start = Offset(0f, 0f),
          end = Offset(900f, 600f),
        ),
      )
      .padding(22.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text(
            text = "INSTALLED VERSION",
            color = Color.White.copy(alpha = 0.75f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp,
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = data.installedVersion,
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
          )
        }

        Box(
          modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.2f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.RocketLaunch,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(28.dp),
          )
        }
      }

      Text(
        text = data.statusMessage.ifBlank { "Checking for updates..." },
        color = Color.White.copy(alpha = 0.95f),
        fontSize = 14.5.sp,
        fontWeight = FontWeight.Medium,
      )

      if (state.isChecking) {
        LinearProgressIndicator(
          modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp)),
          color = Color.White,
          trackColor = Color.White.copy(alpha = 0.3f),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (data.heroState == UpdateHeroState.UPDATE_AVAILABLE && !data.latestDownloadUrl.isNullOrBlank()) {
          Button(
            onClick = { data.latestDownloadUrl?.let(onDownload) },
            colors = ButtonDefaults.buttonColors(
              containerColor = Color.White,
              contentColor = accent,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Download update", fontWeight = FontWeight.Bold, fontSize = 14.sp)
          }
        }

        Button(
          onClick = onRefresh,
          enabled = !state.isChecking,
          colors = ButtonDefaults.buttonColors(
            containerColor = Color.White.copy(alpha = 0.2f),
            contentColor = Color.White,
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (state.isChecking) "Checking..." else "Check updates", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
      }
    }
  }
}

@Composable
private fun ReleaseCardItem(
  release: UpdateReleaseItem,
  expanded: Boolean,
  cardColor: Color,
  textColor: Color,
  mutedColor: Color,
  accentColor: Color,
  onToggleExpand: () -> Unit,
  onDownload: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = cardColor),
    border = qrCardBorder(),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clickable { onToggleExpand() }
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = release.displayVersion,
            color = textColor,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
          )
          if (release.isLatest) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = accentColor.copy(alpha = 0.15f),
            ) {
              Text(
                text = "Latest",
                color = accentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
          if (release.isInstalled) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = Color(0xFF16A34A).copy(alpha = 0.15f),
            ) {
              Text(
                text = "Installed",
                color = Color(0xFF16A34A),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
        }

        Text(
          text = release.publishedAtLabel,
          color = mutedColor,
          fontSize = 12.5.sp,
        )
      }

      AnimatedVisibility(visible = expanded) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = release.bodyMarkdown.ifBlank { "No release notes provided." },
            color = mutedColor,
            fontSize = 13.5.sp,
          )

          Button(
            onClick = onDownload,
            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
              text = "Download ${release.displayVersion}${release.downloadSizeLabel?.let { " \u00b7 $it" }.orEmpty()}",
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}
