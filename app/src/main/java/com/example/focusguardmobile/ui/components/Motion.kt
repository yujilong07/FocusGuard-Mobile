package com.example.focusguardmobile.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Shared motion for the whole app. All animations here are one-shot and short:
// nothing runs in an infinite loop, so the GPU sleeps when the screen is still (battery!).
// Values are read inside graphicsLayer { } -> only the layer is redrawn, no recomposition.

/**
 * Fades the element in and lifts it up a little the first time it appears.
 * [index] staggers a group: 0 appears first, 1 a bit later, and so on.
 * Don't use it on long lazy lists: items re-entering after a scroll would replay it.
 *
 * Only animates when the screen is actually in front (RESUMED). If the element is composed while
 * the launcher is hidden or just coming back, it starts fully visible: an animation started
 * off-screen could be left half-way, with the UI stuck transparent (the "dark screen" bug).
 */
fun Modifier.appear(index: Int = 0, offsetY: Dp = 16.dp): Modifier = composed {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val progress = remember {
        Animatable(if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) 0f else 1f)
    }
    LaunchedEffect(Unit) {
        if (progress.value < 1f) {
            delay(index * 60L)
            progress.animateTo(1f, tween(durationMillis = 450, easing = FastOutSlowInEasing))
        }
    }
    // safety net: the moment the launcher is hidden, finish the animation instantly,
    // so on return everything is already fully visible
    val scope = rememberCoroutineScope()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        scope.launch { progress.snapTo(1f) }
    }
    val offsetPx = with(LocalDensity.current) { offsetY.toPx() }
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * offsetPx
    }
}

/**
 * Slightly shrinks the element while it is pressed, springs back on release.
 * Pass the same [interactionSource] to the element's clickable/selectable.
 */
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.97f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
