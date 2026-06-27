package com.stickergo.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.*

/**
 * Reusable mascot Lottie animation component.
 *
 * @param animType which raw animation to play
 * @param label optional text shown below the animation
 * @param modifier modifier for the outer container
 * @param onAnimationComplete called when the animation finishes playing
 * @param onDismiss called when the user taps the overlay to dismiss it
 */
@Composable
fun MascotOverlay(
    animType: MascotAnimType,
    label: String? = null,
    modifier: Modifier = Modifier,
    autoDismiss: Boolean = true,
    onAnimationComplete: () -> Unit = {},
    onDismiss: (() -> Unit)? = null
) {
    val spec = LottieCompositionSpec.RawRes(
        when (animType) {
            MascotAnimType.TAP_BURST -> com.stickergo.app.R.raw.tap_burst
            MascotAnimType.SMOOTHYMON_TYPING -> com.stickergo.app.R.raw.smoothymon_typing
            MascotAnimType.CUTE_BABY_GIRL -> com.stickergo.app.R.raw.cute_baby_girl
            MascotAnimType.GACHA_MACHINE -> com.stickergo.app.R.raw.tap_burst
            MascotAnimType.GAMING_CONSOLE -> com.stickergo.app.R.raw.gaming_console
        }
    )

    val composition by rememberLottieComposition(spec)
    val progress by animateLottieCompositionAsState(
        composition = composition,
        iterations = 1,
        isPlaying = true
    )

    // Auto-dismiss when animation completes
    if (autoDismiss && progress >= 0.99f && onDismiss != null) {
        LaunchedEffect(progress) {
            onAnimationComplete()
            kotlinx.coroutines.delay(400)
            onDismiss()
        }
    }

    Box(
        modifier = modifier
            .then(
                if (onDismiss != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onDismiss() }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LottieAnimation(
                composition = composition,
                progress = { progress },
                modifier = Modifier.size(
                    when (animType) {
                        MascotAnimType.TAP_BURST -> 220.dp
                        MascotAnimType.SMOOTHYMON_TYPING -> 160.dp
                        MascotAnimType.CUTE_BABY_GIRL -> 100.dp
                        MascotAnimType.GACHA_MACHINE -> 280.dp
                        MascotAnimType.GAMING_CONSOLE -> 240.dp
                    }
                )
            )
            if (label != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = label,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Play an inline Lottie animation (non-overlay, composable-in-place).
 */
@Composable
fun MascotInline(
    animType: MascotAnimType,
    modifier: Modifier = Modifier,
    autoPlay: Boolean = true,
    iterations: Int = 1,
    size: Int = 120
) {
    val spec = LottieCompositionSpec.RawRes(
        when (animType) {
            MascotAnimType.TAP_BURST -> com.stickergo.app.R.raw.tap_burst
            MascotAnimType.SMOOTHYMON_TYPING -> com.stickergo.app.R.raw.smoothymon_typing
            MascotAnimType.CUTE_BABY_GIRL -> com.stickergo.app.R.raw.cute_baby_girl
            MascotAnimType.GACHA_MACHINE -> com.stickergo.app.R.raw.tap_burst
            MascotAnimType.GAMING_CONSOLE -> com.stickergo.app.R.raw.gaming_console
        }
    )

    val composition by rememberLottieComposition(spec)

    if (autoPlay) {
        val progress by animateLottieCompositionAsState(
            composition = composition,
            iterations = iterations,
            isPlaying = true
        )
        LottieAnimation(
            composition = composition,
            progress = { progress },
            modifier = modifier.size(size.dp)
        )
    } else {
        LottieAnimation(
            composition = composition,
            modifier = modifier.size(size.dp)
        )
    }
}

enum class MascotAnimType {
    TAP_BURST,
    SMOOTHYMON_TYPING,
    CUTE_BABY_GIRL,
    GAMING_CONSOLE,
    GACHA_MACHINE
}
