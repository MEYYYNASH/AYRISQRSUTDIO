package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.QrDesignConfig
import com.example.model.QrLogoPreset
import com.example.model.QrPixelStyle
import com.example.qr.QrEngine
import com.example.ui.components.QrCodePreviewCard
import com.example.ui.components.qrPressFeedback
import com.example.ui.theme.SpringEasing
import com.example.ui.theme.appStrings
import com.example.ui.theme.isReducedMotion
import com.example.ui.theme.qrCardElevation
import com.example.ui.theme.qrPalette

@Composable
fun OnboardingScreen(
  onFinish: () -> Unit,
) {
  val palette = qrPalette
  val strings = appStrings
  val reducedMotion = isReducedMotion
  var page by remember { mutableIntStateOf(0) }

  val pages = listOf(
    Triple(strings.onboardCreateTitle, strings.onboardCreateDesc, "https://qrstudio.app/create"),
    Triple(strings.onboardScanTitle, strings.onboardScanDesc, "WIFI:T:WPA;S:QRStudio;P:FastScan;;"),
    Triple(strings.onboardOrganizeTitle, strings.onboardOrganizeDesc, "https://qrstudio.app/export"),
  )

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          listOf(palette.background, palette.accent.copy(alpha = 0.08f), palette.background)
        )
      )
      .statusBarsPadding()
      .navigationBarsPadding()
      .padding(horizontal = 24.dp, vertical = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Top Skip
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.End,
    ) {
      Text(
        text = strings.skip,
        color = palette.muted,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
          .clip(RoundedCornerShape(16.dp))
          .clickable(onClick = onFinish)
          .padding(horizontal = 14.dp, vertical = 10.dp)
          .testTag("onboarding_skip"),
      )
    }

    Spacer(Modifier.weight(0.5f))

    // Large QR Illustration Card
    AnimatedContent(
      targetState = page,
      transitionSpec = {
        fadeIn(tween(if (reducedMotion) 0 else 280)).togetherWith(fadeOut(tween(if (reducedMotion) 0 else 180)))
      },
      label = "onboardIllustration",
    ) { idx ->
      val payload = pages[idx].third
      val matrix = remember(payload) { QrEngine.encode(payload, true) }
      val design = remember(idx, palette.accent) {
        when (idx) {
          0 -> QrDesignConfig(
            foregroundColor = 0xFF0F172A,
            backgroundColor = 0xFFFFFFFF,
            pixelStyle = QrPixelStyle.ROUNDED,
          )
          1 -> QrDesignConfig(
            foregroundColor = 0xFF0F172A,
            backgroundColor = 0xFFFFFFFF,
            pixelStyle = QrPixelStyle.DOTS,
            logoPreset = QrLogoPreset.WIFI,
          )
          else -> QrDesignConfig(
            foregroundColor = 0xFF0F172A,
            backgroundColor = 0xFFFFFFFF,
            pixelStyle = QrPixelStyle.SQUARES,
            logoPreset = QrLogoPreset.STAR,
          )
        }
      }

      Box(
        modifier = Modifier
          .widthIn(max = 320.dp)
          .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          shape = RoundedCornerShape(30.dp),
          color = palette.card,
          modifier = Modifier.qrCardElevation(RoundedCornerShape(30.dp), 16.dp),
        ) {
          Box(modifier = Modifier.padding(18.dp)) {
            QrCodePreviewCard(
              matrix = matrix,
              design = design,
              maxQrWidth = 190.dp,
            )
          }
        }

        // Floating pill badges matching reference style
        OnboardingBadge(
          icon = when (idx) {
            0 -> Icons.Rounded.Wifi
            1 -> Icons.Rounded.QrCodeScanner
            else -> Icons.Rounded.FolderSpecial
          },
          label = when (idx) {
            0 -> "WIFI"
            1 -> "SCAN"
            else -> "BATCH"
          },
          modifier = Modifier.align(Alignment.TopEnd).offset(x = 12.dp, y = (-8).dp),
        )
        OnboardingBadge(
          icon = Icons.Rounded.Link,
          label = when (idx) {
            0 -> "LINK"
            1 -> "SAFE"
            else -> "SVG"
          },
          modifier = Modifier.align(Alignment.CenterStart).offset(x = (-18).dp, y = 12.dp),
        )
        OnboardingBadge(
          icon = Icons.Rounded.Email,
          label = when (idx) {
            0 -> "EMAIL"
            1 -> "VCARD"
            else -> "PDF"
          },
          modifier = Modifier.align(Alignment.BottomEnd).offset(x = 10.dp, y = 10.dp),
        )
      }
    }

    Spacer(Modifier.weight(0.5f))

    // Title + 1-line subtitle
    AnimatedContent(
      targetState = page,
      transitionSpec = {
        fadeIn(tween(if (reducedMotion) 0 else 250)).togetherWith(fadeOut(tween(if (reducedMotion) 0 else 150)))
      },
      label = "onboardCopy",
    ) { idx ->
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.widthIn(max = 420.dp),
      ) {
        Text(
          text = pages[idx].first,
          color = palette.text,
          fontSize = 28.sp,
          fontWeight = FontWeight.ExtraBold,
          textAlign = TextAlign.Center,
          letterSpacing = (-0.6).sp,
        )
        Spacer(Modifier.height(10.dp))
        Text(
          text = pages[idx].second,
          color = palette.muted,
          fontSize = 15.sp,
          fontWeight = FontWeight.Medium,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = 12.dp),
        )
      }
    }

    Spacer(Modifier.height(26.dp))

    // Stretching pill page dots
    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      repeat(pages.size) { idx ->
        val width by animateDpAsState(
          targetValue = if (idx == page) 28.dp else 8.dp,
          animationSpec = tween(if (reducedMotion) 0 else 350, easing = SpringEasing),
          label = "dotWidth",
        )
        Box(
          modifier = Modifier
            .height(8.dp)
            .width(width)
            .clip(CircleShape)
            .background(if (idx == page) palette.accent else palette.line),
        )
      }
    }

    Spacer(Modifier.height(26.dp))

    // Full-width primary Next / Get started pill
    Row(
      modifier = Modifier
        .widthIn(max = 420.dp)
        .fillMaxWidth()
        .height(54.dp)
        .clip(CircleShape)
        .background(palette.accent)
        .qrPressFeedback {
          if (page < pages.lastIndex) page++ else onFinish()
        }
        .padding(horizontal = 24.dp)
        .testTag("onboarding_next"),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Text(
        text = if (page < pages.lastIndex) strings.next else strings.getStarted,
        color = Color.White,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
      )
      Spacer(Modifier.width(8.dp))
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(20.dp),
      )
    }

    Spacer(Modifier.height(12.dp))
  }
}

@Composable
private fun OnboardingBadge(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  modifier: Modifier = Modifier,
) {
  val palette = qrPalette
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = palette.card,
    modifier = modifier.qrCardElevation(RoundedCornerShape(14.dp), 8.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
      Spacer(Modifier.width(5.dp))
      Text(
        text = label,
        color = palette.text,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}
