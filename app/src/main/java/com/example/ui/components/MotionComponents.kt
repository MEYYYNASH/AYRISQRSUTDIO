package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
import kotlinx.coroutines.launch

/**
 * Shared Material 3 motion specs for cohesive, 60fps animations across QRStudio.
 */
object QrMotion {
  val StandardSpring = spring<Float>(
    dampingRatio = 0.84f,
    stiffness = 420f,
  )

  val GentleSpring = spring<Float>(
    dampingRatio = 0.88f,
    stiffness = 300f,
  )

  val SnappySpring = spring<Float>(
    dampingRatio = 0.72f,
    stiffness = 520f,
  )

  val StandardDpSpring = spring<Dp>(
    dampingRatio = 0.80f,
    stiffness = 380f,
  )

  const val TAB_TRANSITION_MS = 300
  const val OVERLAY_ENTER_MS = 320
  const val OVERLAY_EXIT_MS = 240
  const val CHIP_COLOR_MS = 220
}

/**
 * Lightweight, hardware-accelerated staggered entrance reveal using graphicsLayer.
 * Runs once on composition without causing extra layout passes.
 */
@Composable
fun QrStaggeredReveal(
  index: Int,
  modifier: Modifier = Modifier,
  stepDelayMs: Int = 38,
  initialOffsetDp: Dp = 14.dp,
  content: @Composable () -> Unit,
) {
  val reducedMotion = isReducedMotion
  val offsetPx = with(LocalDensity.current) { initialOffsetDp.toPx() }
  val alpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
  val translationY = remember { Animatable(if (reducedMotion) 0f else offsetPx) }
  val scale = remember { Animatable(if (reducedMotion) 1f else 0.985f) }

  LaunchedEffect(reducedMotion) {
    if (reducedMotion) {
      alpha.snapTo(1f)
      translationY.snapTo(0f)
      scale.snapTo(1f)
    } else {
      val clampedDelay = (index.coerceIn(0, 8) * stepDelayMs).toLong()
      if (clampedDelay > 0L) delay(clampedDelay)
      launch {
        alpha.animateTo(1f, tween(durationMillis = 280, easing = EaseOutEasing))
      }
      launch {
        translationY.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 360f))
      }
      launch {
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 380f))
      }
    }
  }

  Box(
    modifier = modifier.graphicsLayer {
      this.alpha = alpha.value
      this.translationY = translationY.value
      this.scaleX = scale.value
      this.scaleY = scale.value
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
      val dur = if (reducedMotion) 0 else 240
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
