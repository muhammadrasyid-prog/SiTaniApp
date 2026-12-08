package com.example.sitani.ui.motion

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

enum class SitaniHapticType {
    None,
    Light,
    Medium,
    Confirm
}

object SitaniMotion {
    const val DurationFast = 150
    const val DurationMedium = 250
    const val DurationSlow = 350

    val EasingEmphasized = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val EasingStandard = FastOutSlowInEasing

    val springButton: AnimationSpec<Float> = spring(
        dampingRatio = 0.85f,
        stiffness = 500f
    )

    val springCard: AnimationSpec<Float> = spring(
        dampingRatio = 0.75f,
        stiffness = 400f
    )

    val springSheet: AnimationSpec<Float> = spring(
        dampingRatio = 0.9f,
        stiffness = 300f
    )

    val springGentle: AnimationSpec<Float> = spring(
        dampingRatio = 1.0f,
        stiffness = 200f
    )
}

val LocalSitaniReduceMotion = compositionLocalOf { false }

@Composable
fun rememberIsReduceMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.TRANSITION_ANIMATION_SCALE,
                1.0f
            )
            scale == 0f
        } catch (_: Exception) {
            false
        }
    }
}

fun Modifier.sitaniPressable(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    hapticType: SitaniHapticType = SitaniHapticType.None,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val isReduceMotion = LocalSitaniReduceMotion.current
    val haptic = LocalHapticFeedback.current
    var isPressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed && !isReduceMotion) pressedScale else 1.0f,
        animationSpec = SitaniMotion.springButton,
        label = "sitaniPressScale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled, onClick) {
            if (!enabled || onClick == null) return@pointerInput
            detectTapGestures(
                onPress = {
                    isPressed = true
                    when (hapticType) {
                        SitaniHapticType.Light -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        SitaniHapticType.Medium, SitaniHapticType.Confirm -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        SitaniHapticType.None -> Unit
                    }
                    try {
                        awaitRelease()
                    } finally {
                        isPressed = false
                    }
                },
                onTap = {
                    onClick()
                }
            )
        }
}

fun Modifier.sitaniShimmer(): Modifier = composed {
    val transition = rememberInfiniteTransition(label = "shimmerTransition")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1200,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerTranslate"
    )

    val shimmerColors = listOf(
        Color(0xFFEBEBEB),
        Color(0xFFF5F5F5),
        Color(0xFFEBEBEB)
    )

    val brush = Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(translateAnim - 200f, translateAnim - 200f),
        end = Offset(translateAnim, translateAnim)
    )

    this.background(brush)
}

@Composable
fun SitaniShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp)
) {
    Box(
        modifier = modifier
            .background(Color(0xFFEBEBEB), shape)
            .sitaniShimmer()
    )
}

@Composable
fun AnimatedNumberCounter(
    targetValue: Double,
    formatter: (Double) -> String,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle.Default,
    initialValue: Double = 0.0
) {
    val isReduceMotion = LocalSitaniReduceMotion.current
    val animatable = remember { Animatable(initialValue.toFloat()) }

    LaunchedEffect(targetValue, isReduceMotion) {
        if (isReduceMotion) {
            animatable.snapTo(targetValue.toFloat())
        } else {
            animatable.animateTo(
                targetValue = targetValue.toFloat(),
                animationSpec = tween(
                    durationMillis = SitaniMotion.DurationSlow,
                    easing = SitaniMotion.EasingEmphasized
                )
            )
        }
    }

    val displayValue = remember(animatable.value, targetValue, isReduceMotion) {
        if (isReduceMotion || Math.abs(animatable.value - targetValue.toFloat()) < 0.1f) {
            formatter(targetValue)
        } else {
            formatter(animatable.value.toDouble())
        }
    }

    Text(
        text = displayValue,
        style = style,
        modifier = modifier
    )
}
