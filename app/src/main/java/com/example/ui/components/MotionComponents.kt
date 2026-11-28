package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EaseOutEasing
import com.example.ui.theme.isReducedMotion
import kotlinx.coroutines.delay

/**
 * Shared element keys used across QRStudio's SharedTransitionLayout navigation graph.
 */
object QrSharedKeys {
  const val BRAND_BADGE = "qr_shared_brand_badge"
  const val BRAND_TITLE = "qr_shared_brand_title"
  const val SEARCH_BAR = "qr_shared_search_bar"
  const val QR_PREVIEW_SURFACE = "qr_shared_preview_surface"
  const val DESIGN_STUDIO_CTA = "qr_shared_design_studio_cta"
  const val OVERLAY_SETTINGS = "qr_shared_overlay_settings"
  const val OVERLAY_TEMPLATES = "qr_shared_overlay_templates"
  const val OVERLAY_COLLECTIONS = "qr_shared_overlay_collections"
  const val OVERLAY_BATCH = "qr_shared_overlay_batch"

  fun collectionCard(id: Long): String = "qr_shared_collection_card_$id"
  fun collectionTitle(id: Long): String = "qr_shared_collection_title_$id"
}

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Shared Material 3 motion specs tuned for crisp, responsive 60-120fps animations across QRStudio.
 */
object QrMotion {
  val StandardSpring = spring<Float>(
    dampingRatio = 0.86f,
    stiffness = 520f,
  )

  val GentleSpring = spring<Float>(
    dampingRatio = 0.88f,
    stiffness = 380f,
  )

  val SnappySpring = spring<Float>(
    dampingRatio = 0.78f,
    stiffness = 620f,
  )

  val StandardDpSpring = spring<Dp>(
    dampingRatio = 0.85f,
    stiffness = 520f,
  )

  @OptIn(ExperimentalSharedTransitionApi::class)
  val SharedBoundsTransform = BoundsTransform { _, _ ->
    spring(
      dampingRatio = 0.88f,
      stiffness = 520f,
    )
  }

  const val TAB_TRANSITION_MS = 200
  const val OVERLAY_ENTER_MS = 220
  const val OVERLAY_EXIT_MS = 180
  const val CROSSFADE_MS = 180
  const val CHIP_COLOR_MS = 160

  fun crossfadeSpec(
    reducedMotion: Boolean,
    durationMs: Int = CROSSFADE_MS,
  ): ContentTransform {
    val enterDur = if (reducedMotion) 0 else durationMs
    val exitDur = if (reducedMotion) 0 else (durationMs * 0.65f).toInt()
    return (fadeIn(tween(enterDur, easing = EaseOutEasing)) +
      scaleIn(tween(enterDur, easing = EaseOutEasing), initialScale = 0.99f)) togetherWith
      (fadeOut(tween(exitDur, easing = EaseOutEasing)) +
        scaleOut(tween(exitDur, easing = EaseOutEasing), targetScale = 0.99f))
  }
}

/**
 * Applies a Compose shared element transition when both SharedTransitionScope and
 * AnimatedVisibilityScope are available and reduced motion is off. Gracefully no-ops otherwise.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.qrSharedElement(
  key: String,
  zIndexInOverlay: Float = 0f,
): Modifier = composed {
  val sharedScope = LocalSharedTransitionScope.current
  val animScope = LocalAnimatedVisibilityScope.current
  val reducedMotion = isReducedMotion
  if (sharedScope != null && animScope != null && !reducedMotion) {
    with(sharedScope) {
      sharedElement(
        state = rememberSharedContentState(key = key),
        animatedVisibilityScope = animScope,
        boundsTransform = QrMotion.SharedBoundsTransform,
        zIndexInOverlay = zIndexInOverlay,
      )
    }
  } else {
    this
  }
}

/**
 * Applies a lightweight Compose shared bounds transform when both SharedTransitionScope and
 * AnimatedVisibilityScope are available and reduced motion is off.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.qrSharedBounds(
  key: String,
  zIndexInOverlay: Float = 0f,
): Modifier = composed {
  val sharedScope = LocalSharedTransitionScope.current
  val animScope = LocalAnimatedVisibilityScope.current
  val reducedMotion = isReducedMotion
  if (sharedScope != null && animScope != null && !reducedMotion) {
    with(sharedScope) {
      sharedBounds(
        sharedContentState = rememberSharedContentState(key = key),
        animatedVisibilityScope = animScope,
        enter = fadeIn(tween(180, easing = EaseOutEasing)),
        exit = fadeOut(tween(140, easing = EaseOutEasing)),
        boundsTransform = QrMotion.SharedBoundsTransform,
        zIndexInOverlay = zIndexInOverlay,
      )
    }
  } else {
    this
  }
}

/**
 * Lightweight, single-Animatable hardware-accelerated entrance reveal using graphicsLayer.
 * Drives both alpha and translationY from a single progress float to minimize coroutine & GC overhead.
 */
@Composable
fun QrStaggeredReveal(
  index: Int,
  modifier: Modifier = Modifier,
  stepDelayMs: Int = 18,
  initialOffsetDp: Dp = 10.dp,
  content: @Composable () -> Unit,
) {
  val reducedMotion = isReducedMotion
  val offsetPx = with(LocalDensity.current) { initialOffsetDp.toPx() }
  val progress = remember { Animatable(if (reducedMotion) 1f else 0f) }

  LaunchedEffect(reducedMotion) {
    if (reducedMotion) {
      progress.snapTo(1f)
    } else if (progress.value < 1f) {
      val clampedDelay = (index.coerceIn(0, 4) * stepDelayMs).toLong()
      if (clampedDelay > 0L) delay(clampedDelay)
      progress.animateTo(1f, tween(durationMillis = 190, easing = EaseOutEasing))
    }
  }

  Box(
    modifier = modifier.graphicsLayer {
      val p = progress.value
      alpha = p
      translationY = (1f - p) * offsetPx
    },
  ) {
    content()
  }
}

/**
 * Smooth rolling integer counter for stats and badge counts.
 */
@Composable
fun QrAnimatedCounter(
  count: Int,
  color: Color,
  fontSize: TextUnit = 20.sp,
  fontWeight: FontWeight = FontWeight.ExtraBold,
  modifier: Modifier = Modifier,
) {
  val reducedMotion = isReducedMotion
  AnimatedContent(
    targetState = count,
    transitionSpec = {
      val dur = if (reducedMotion) 0 else 180
      val goingUp = targetState >= initialState
      val enter = slideInVertically(tween(dur, easing = EaseOutEasing)) { if (goingUp) it / 2 else -it / 2 } +
        fadeIn(tween(dur))
      val exit = slideOutVertically(tween(dur, easing = EaseOutEasing)) { if (goingUp) -it / 2 else it / 2 } +
        fadeOut(tween(dur / 2))
      enter togetherWith exit
    },
    modifier = modifier,
    label = "animatedCounter",
  ) { value ->
    Text(
      text = value.toString(),
      color = color,
      fontSize = fontSize,
      fontWeight = fontWeight,
      maxLines = 1,
    )
  }
}
