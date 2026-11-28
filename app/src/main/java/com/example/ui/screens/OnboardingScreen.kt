package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.QrDesignConfig
import com.example.model.QrLogoPreset
import com.example.model.QrPixelStyle
import com.example.qr.QrEngine
import com.example.ui.components.QrMatrixCanvas
import com.example.ui.components.QrSharedKeys
import com.example.ui.components.QrStaggeredReveal
import com.example.ui.components.qrPressFeedback
import com.example.ui.components.qrSharedBounds
import com.example.ui.components.qrSharedElement
import com.example.ui.theme.EaseOutEasing
import com.example.ui.theme.appStrings
import com.example.ui.theme.isReducedMotion
import com.example.ui.theme.qrCardBorder
import com.example.ui.theme.qrCardElevation
import com.example.ui.theme.qrPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private data class OnboardingPageContent(
  val stepLabel: String,
  val title: String,
  val description: String,
)

@Composable
fun OnboardingScreen(
  onFinish: () -> Unit,
) {
  val palette = qrPalette
  val strings = appStrings
  val reducedMotion = isReducedMotion
  val scope = rememberCoroutineScope()

  val pages = remember(strings) {
    listOf(
      OnboardingPageContent(
        stepLabel = "01 / 03",
        title = strings.onboardCreateTitle,
        description = strings.onboardCreateDesc,
      ),
      OnboardingPageContent(
        stepLabel = "02 / 03",
        title = strings.onboardScanTitle,
        description = strings.onboardScanDesc,
      ),
      OnboardingPageContent(
        stepLabel = "03 / 03",
        title = strings.onboardOrganizeTitle,
        description = strings.onboardOrganizeDesc,
      ),
    )
  }

  val pagerState = rememberPagerState(pageCount = { pages.size })
  val currentPage = pagerState.currentPage
  val isLastPage = currentPage == pages.lastIndex

  // Subtle ambient background glow that drifts gently per page
  val ambientCenterFraction = when (currentPage) {
    0 -> 0.34f
    1 -> 0.38f
    else -> 0.32f
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.background)
      .drawBehind {
        drawRect(
          brush = Brush.radialGradient(
            colors = listOf(
              palette.accent.copy(alpha = if (palette.isDark) 0.16f else 0.09f),
              Color.Transparent,
            ),
            center = Offset(size.width * 0.5f, size.height * ambientCenterFraction),
            radius = size.minDimension * 0.78f,
          ),
        )
      }
      .statusBarsPadding()
      .navigationBarsPadding()
      .padding(vertical = 14.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Top bar: Minimal brand mark + animated Skip pill
    QrStaggeredReveal(index = 0) {
      Row(
        modifier = Modifier
          .widthIn(max = 520.dp)
          .fillMaxWidth()
          .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .qrSharedElement(QrSharedKeys.BRAND_BADGE, zIndexInOverlay = 1f)
              .size(34.dp)
              .clip(RoundedCornerShape(11.dp))
              .background(palette.accent),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.QrCode2,
              contentDescription = strings.appName,
              tint = Color.White,
              modifier = Modifier.size(20.dp),
            )
          }
          Spacer(Modifier.width(10.dp))
          Text(
            text = strings.appName,
            color = palette.text,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.4).sp,
            modifier = Modifier.qrSharedBounds(QrSharedKeys.BRAND_TITLE, zIndexInOverlay = 1f),
          )
        }

        AnimatedVisibility(
          visible = !isLastPage,
          enter = fadeIn(tween(if (reducedMotion) 0 else 220)) + scaleIn(initialScale = 0.92f),
          exit = fadeOut(tween(if (reducedMotion) 0 else 180)) + scaleOut(targetScale = 0.92f),
        ) {
          Box(
            modifier = Modifier
              .height(40.dp)
              .clip(CircleShape)
              .background(palette.card)
              .border(1.dp, palette.line.copy(alpha = 0.7f), CircleShape)
              .qrPressFeedback(onFinish)
              .padding(horizontal = 16.dp)
              .testTag("onboarding_skip"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = strings.skip,
              color = palette.muted,
              fontSize = 13.5.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }

    Spacer(Modifier.weight(0.45f))

    // Swipeable HorizontalPager with smooth scroll-linked scale/alpha/parallax
    QrStaggeredReveal(index = 1, modifier = Modifier.fillMaxWidth()) {
      HorizontalPager(
        state = pagerState,
        contentPadding = PaddingValues(horizontal = 28.dp),
        pageSpacing = 18.dp,
        modifier = Modifier
          .widthIn(max = 520.dp)
          .fillMaxWidth(),
      ) { pageIdx ->
        val pageOffset = abs(pagerState.getOffsetDistanceInPages(pageIdx)).coerceIn(0f, 1f)
        val cardScale = if (reducedMotion) 1f else 1f - (pageOffset * 0.065f)
        val cardAlpha = if (reducedMotion) 1f else 1f - (pageOffset * 0.35f)
        val parallaxX = if (reducedMotion) 0f else pagerState.getOffsetDistanceInPages(pageIdx) * -28f

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
              scaleX = cardScale
              scaleY = cardScale
              alpha = cardAlpha
            },
          contentAlignment = Alignment.Center,
        ) {
          when (pageIdx) {
            0 -> OnboardingCreateShowcase(
              isActive = currentPage == 0,
              parallaxX = parallaxX,
            )
            1 -> OnboardingScanShowcase(
              isActive = currentPage == 1,
              parallaxX = parallaxX,
            )
            else -> OnboardingExportShowcase(
              parallaxX = parallaxX,
            )
          }
        }
      }
    }

    Spacer(Modifier.weight(0.42f))

    // Directional animated copy block
    QrStaggeredReveal(index = 2, modifier = Modifier.padding(horizontal = 28.dp)) {
      AnimatedContent(
        targetState = currentPage,
        transitionSpec = {
          val dur = if (reducedMotion) 0 else 280
          val forward = targetState >= initialState
          val enter = slideInHorizontally(tween(dur, easing = EaseOutEasing)) {
            if (forward) it / 8 else -it / 8
          } + fadeIn(tween(dur, easing = EaseOutEasing))
          val exit = slideOutHorizontally(tween(dur / 2, easing = EaseOutEasing)) {
            if (forward) -it / 10 else it / 10
          } + fadeOut(tween(dur / 2))
          enter togetherWith exit
        },
        label = "onboardCopy",
      ) { idx ->
        val page = pages[idx]
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.widthIn(max = 380.dp),
        ) {
          Text(
            text = page.stepLabel,
            color = palette.accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp,
          )
          Spacer(Modifier.height(10.dp))
          Text(
            text = page.title,
            color = palette.text,
            fontSize = 27.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            letterSpacing = (-0.6).sp,
            lineHeight = 32.sp,
          )
          Spacer(Modifier.height(10.dp))
          Text(
            text = page.description,
            color = palette.muted,
            fontSize = 15.sp,
            fontWeight = FontWeight.Normal,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp,
            modifier = Modifier.padding(horizontal = 6.dp),
          )
        }
      }
    }

    Spacer(Modifier.height(26.dp))

    // Tappable morphing pill page indicator
    QrStaggeredReveal(index = 3) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        repeat(pages.size) { idx ->
          val active = idx == currentPage
          val dotWidth by animateDpAsState(
            targetValue = if (active) 28.dp else 8.dp,
            animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.72f, stiffness = 420f),
            label = "onboardDotWidth",
          )
          val dotColor by animateColorAsState(
            targetValue = if (active) palette.accent else palette.line,
            animationSpec = tween(if (reducedMotion) 0 else 240, easing = EaseOutEasing),
            label = "onboardDotColor",
          )
          Box(
            modifier = Modifier
              .height(8.dp)
              .width(dotWidth)
              .clip(CircleShape)
              .background(dotColor)
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
              ) {
                scope.launch { pagerState.animateScrollToPage(idx) }
              },
          )
        }
      }
    }

    Spacer(Modifier.height(24.dp))

    // Clean Bottom Action Row: Animated Back button + Full-width Next / Get Started CTA
    QrStaggeredReveal(index = 4, modifier = Modifier.padding(horizontal = 24.dp)) {
      Row(
        modifier = Modifier
          .widthIn(max = 440.dp)
          .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        AnimatedVisibility(
          visible = currentPage > 0,
          enter = fadeIn(tween(if (reducedMotion) 0 else 220)) +
            expandHorizontally(
              animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.82f, stiffness = 420f),
              expandFrom = Alignment.Start,
            ),
          exit = fadeOut(tween(if (reducedMotion) 0 else 160)) +
            shrinkHorizontally(
              animationSpec = tween(if (reducedMotion) 0 else 200, easing = EaseOutEasing),
              shrinkTowards = Alignment.Start,
            ),
        ) {
          Row {
            Surface(
              shape = CircleShape,
              color = palette.card,
              border = qrCardBorder(),
              modifier = Modifier
                .size(54.dp)
                .qrCardElevation(CircleShape, 6.dp)
                .qrPressFeedback {
                  scope.launch {
                    pagerState.animateScrollToPage((currentPage - 1).coerceAtLeast(0))
                  }
                }
                .testTag("onboarding_back"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                  contentDescription = "Previous",
                  tint = palette.text,
                  modifier = Modifier.size(21.dp),
                )
              }
            }
            Spacer(Modifier.width(12.dp))
          }
        }

        Box(
          modifier = Modifier
            .weight(1f)
            .height(54.dp)
            .clip(CircleShape)
            .background(palette.accent)
            .qrPressFeedback {
              if (!isLastPage) {
                scope.launch { pagerState.animateScrollToPage(currentPage + 1) }
              } else {
                onFinish()
              }
            }
            .testTag("onboarding_next"),
          contentAlignment = Alignment.Center,
        ) {
          AnimatedContent(
            targetState = isLastPage,
            transitionSpec = {
              val dur = if (reducedMotion) 0 else 220
              (fadeIn(tween(dur)) + scaleIn(tween(dur), initialScale = 0.94f)) togetherWith
                (fadeOut(tween(dur / 2)) + scaleOut(tween(dur / 2), targetScale = 0.94f))
            },
            label = "onboardCtaLabel",
          ) { last ->
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Text(
                text = if (last) strings.getStarted else strings.next,
                color = Color.White,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
              )
              Spacer(Modifier.width(8.dp))
              Icon(
                imageVector = if (last) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(19.dp),
              )
            }
          }
        }
      }
    }

    Spacer(Modifier.height(10.dp))
  }
}

/**
 * Slide 1: Ultra-clean interactive QR style showcase card (no cluttered hanging edge pills).
 */
@Composable
private fun OnboardingCreateShowcase(
  isActive: Boolean,
  parallaxX: Float,
) {
  val palette = qrPalette
  val reducedMotion = isReducedMotion
  val styles = remember {
    listOf(
      Triple(QrPixelStyle.ROUNDED, "Rounded", QrLogoPreset.NONE),
      Triple(QrPixelStyle.DOTS, "Dots", QrLogoPreset.STAR),
      Triple(QrPixelStyle.SQUARES, "Classic", QrLogoPreset.LINK),
    )
  }
  var styleIdx by remember { mutableIntStateOf(0) }

  LaunchedEffect(isActive, reducedMotion) {
    if (!isActive || reducedMotion) return@LaunchedEffect
    while (true) {
      delay(2600)
      styleIdx = (styleIdx + 1) % styles.size
    }
  }

  val matrix = remember { QrEngine.encode("https://qrstudio.app", true) }
  val activeStyle = styles[styleIdx]
  val accentInt = palette.accent.toArgb().toLong() and 0xFFFFFFFFL
  val design = remember(styleIdx, accentInt) {
    QrDesignConfig(
      foregroundColor = if (styleIdx == 1) accentInt else 0xFF0F172A,
      backgroundColor = 0xFFFFFFFF,
      pixelStyle = activeStyle.first,
      logoPreset = activeStyle.third,
      quietZoneModules = 2,
    )
  }

  Surface(
    shape = RoundedCornerShape(30.dp),
    color = palette.card,
    border = qrCardBorder(),
    modifier = Modifier
      .widthIn(max = 316.dp)
      .fillMaxWidth()
      .qrCardElevation(RoundedCornerShape(30.dp), 16.dp),
  ) {
    Column(
      modifier = Modifier.padding(22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        modifier = Modifier
          .size(196.dp)
          .graphicsLayer { translationX = parallaxX }
          .border(1.dp, palette.line.copy(alpha = 0.5f), RoundedCornerShape(22.dp)),
      ) {
        Box(
          modifier = Modifier.fillMaxSize().padding(14.dp),
          contentAlignment = Alignment.Center,
        ) {
          AnimatedContent(
            targetState = design,
            transitionSpec = {
              val dur = if (reducedMotion) 0 else 280
              (fadeIn(tween(dur)) + scaleIn(tween(dur), initialScale = 0.94f)) togetherWith
                fadeOut(tween(dur / 2))
            },
            label = "onboardQrMorph",
          ) { d ->
            if (matrix != null) {
              QrMatrixCanvas(
                matrix = matrix,
                design = d,
                modifier = Modifier.fillMaxSize(),
              )
            }
          }
        }
      }

      Spacer(Modifier.height(18.dp))

      // Clean inline segmented style switcher
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(CircleShape)
          .background(palette.background)
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        styles.forEachIndexed { idx, item ->
          val selected = idx == styleIdx
          val bg by animateColorAsState(
            targetValue = if (selected) palette.accent else Color.Transparent,
            animationSpec = tween(if (reducedMotion) 0 else 220, easing = EaseOutEasing),
            label = "styleChipBg",
          )
          val fg by animateColorAsState(
            targetValue = if (selected) Color.White else palette.muted,
            animationSpec = tween(if (reducedMotion) 0 else 220, easing = EaseOutEasing),
            label = "styleChipFg",
          )
          Box(
            modifier = Modifier
              .weight(1f)
              .height(34.dp)
              .clip(CircleShape)
              .background(bg)
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
              ) { styleIdx = idx },
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = item.second,
              color = fg,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }
  }
}

/**
 * Slide 2: Clean precision scanner viewfinder showcase with sweeping beam & safety indicator.
 */
@Composable
private fun OnboardingScanShowcase(
  isActive: Boolean,
  parallaxX: Float,
) {
  val palette = qrPalette
  val reducedMotion = isReducedMotion
  val inf = rememberInfiniteTransition(label = "onboardScan")
  val scanProgress by inf.animateFloat(
    initialValue = 0.08f,
    targetValue = 0.92f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2000, easing = EaseOutEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "onboardScanY",
  )

  val matrix = remember { QrEngine.encode("WIFI:T:WPA;S:QRStudio;P:FastScan;;", false) }

  Surface(
    shape = RoundedCornerShape(30.dp),
    color = Color(0xFF0C1222),
    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
    modifier = Modifier
      .widthIn(max = 316.dp)
      .fillMaxWidth()
      .qrCardElevation(RoundedCornerShape(30.dp), 16.dp),
  ) {
    Column(
      modifier = Modifier.padding(22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier = Modifier
          .size(196.dp)
          .graphicsLayer { translationX = parallaxX },
        contentAlignment = Alignment.Center,
      ) {
        // Subtle inner QR silhouette inside scanner reticle
        Box(
          modifier = Modifier
            .size(134.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.95f))
            .padding(12.dp),
        ) {
          if (matrix != null) {
            QrMatrixCanvas(
              matrix = matrix,
              design = QrDesignConfig(
                foregroundColor = 0xFF0F172A,
                backgroundColor = 0xFFFFFFFF,
                pixelStyle = QrPixelStyle.ROUNDED,
                quietZoneModules = 1,
              ),
              modifier = Modifier.fillMaxSize(),
            )
          }
        }

        // Precision corner brackets + smooth sweeping beam
        val accent = palette.accent
        val yFraction = if (reducedMotion || !isActive) 0.5f else scanProgress
        Canvas(modifier = Modifier.fillMaxSize()) {
          val strokePx = 3.5.dp.toPx()
          val arm = 30.dp.toPx()
          val r = 12.dp.toPx()

          // Top-left
          drawPath(
            Path().apply {
              moveTo(0f, arm)
              lineTo(0f, r)
              quadraticTo(0f, 0f, r, 0f)
              lineTo(arm, 0f)
            },
            color = Color.White,
            style = Stroke(strokePx, cap = StrokeCap.Round),
          )
          // Top-right
          drawPath(
            Path().apply {
              moveTo(size.width - arm, 0f)
              lineTo(size.width - r, 0f)
              quadraticTo(size.width, 0f, size.width, r)
              lineTo(size.width, arm)
            },
            color = Color.White,
            style = Stroke(strokePx, cap = StrokeCap.Round),
          )
          // Bottom-left
          drawPath(
            Path().apply {
              moveTo(0f, size.height - arm)
              lineTo(0f, size.height - r)
              quadraticTo(0f, size.height, r, size.height)
              lineTo(arm, size.height)
            },
            color = Color.White,
            style = Stroke(strokePx, cap = StrokeCap.Round),
          )
          // Bottom-right
          drawPath(
            Path().apply {
              moveTo(size.width - arm, size.height)
              lineTo(size.width - r, size.height)
              quadraticTo(size.width, size.height, size.width, size.height - r)
              lineTo(size.width, size.height - arm)
            },
            color = Color.White,
            style = Stroke(strokePx, cap = StrokeCap.Round),
          )

          val yPos = size.height * yFraction
          drawRect(
            brush = Brush.verticalGradient(
              listOf(Color.Transparent, accent.copy(alpha = 0.34f), Color.Transparent),
              startY = yPos - 18.dp.toPx(),
              endY = yPos + 18.dp.toPx(),
            ),
            topLeft = Offset(8.dp.toPx(), yPos - 18.dp.toPx()),
            size = Size(size.width - 16.dp.toPx(), 36.dp.toPx()),
          )
          drawRoundRect(
            brush = Brush.horizontalGradient(
              listOf(Color.Transparent, accent, Color.White, accent, Color.Transparent),
            ),
            topLeft = Offset(8.dp.toPx(), yPos - 1.5.dp.toPx()),
            size = Size(size.width - 16.dp.toPx(), 3.dp.toPx()),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
          )
        }
      }

      Spacer(Modifier.height(18.dp))

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(42.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.09f))
          .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.VerifiedUser,
          contentDescription = null,
          tint = palette.accent,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = "100% Offline • Smart Link Check",
          color = Color.White.copy(alpha = 0.9f),
          fontSize = 12.5.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}

/**
 * Slide 3: Clean Organize & Export showcase with crisp balanced format pills.
 */
@Composable
private fun OnboardingExportShowcase(
  parallaxX: Float,
) {
  val palette = qrPalette
  val matrix = remember { QrEngine.encode("https://qrstudio.app/export", true) }
  val accentInt = palette.accent.toArgb().toLong() and 0xFFFFFFFFL

  Surface(
    shape = RoundedCornerShape(30.dp),
    color = palette.card,
    border = qrCardBorder(),
    modifier = Modifier
      .widthIn(max = 316.dp)
      .fillMaxWidth()
      .qrCardElevation(RoundedCornerShape(30.dp), 16.dp),
  ) {
    Column(
      modifier = Modifier.padding(22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.background,
        modifier = Modifier
          .size(196.dp)
          .graphicsLayer { translationX = parallaxX },
      ) {
        Box(
          modifier = Modifier.fillMaxSize().padding(18.dp),
          contentAlignment = Alignment.Center,
        ) {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            modifier = Modifier
              .fillMaxSize()
              .qrCardElevation(RoundedCornerShape(18.dp), 8.dp),
          ) {
            Box(modifier = Modifier.padding(14.dp), contentAlignment = Alignment.Center) {
              if (matrix != null) {
                QrMatrixCanvas(
                  matrix = matrix,
                  design = QrDesignConfig(
                    foregroundColor = accentInt,
                    backgroundColor = 0xFFFFFFFF,
                    pixelStyle = QrPixelStyle.ROUNDED,
                    logoPreset = QrLogoPreset.STAR,
                    quietZoneModules = 1,
                  ),
                  modifier = Modifier.fillMaxSize(),
                )
              }
            }
          }
        }
      }

      Spacer(Modifier.height(18.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CleanExportPill(
          icon = Icons.Rounded.Image,
          label = "PNG",
          modifier = Modifier.weight(1f),
        )
        CleanExportPill(
          icon = Icons.Rounded.QrCode2,
          label = "SVG",
          modifier = Modifier.weight(1f),
        )
        CleanExportPill(
          icon = Icons.Rounded.PictureAsPdf,
          label = "PDF",
          modifier = Modifier.weight(1f),
        )
        CleanExportPill(
          icon = Icons.Rounded.FolderOpen,
          label = "ZIP",
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun CleanExportPill(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  modifier: Modifier = Modifier,
) {
  val palette = qrPalette
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(palette.background)
      .padding(vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = palette.accent,
      modifier = Modifier.size(16.dp),
    )
    Text(
      text = label,
      color = palette.text,
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold,
    )
  }
}
