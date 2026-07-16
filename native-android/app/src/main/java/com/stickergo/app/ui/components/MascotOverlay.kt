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
 * Overlay: full-screen Lottie with auto-dismiss.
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
    val spec = LottieCompositionSpec.RawRes(animType.toRawRes())
    val composition by rememberLottieComposition(spec)
    val progress by animateLottieCompositionAsState(
        composition = composition,
        iterations = 1,
        isPlaying = true
    )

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
                if (onDismiss != null) Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() }
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LottieAnimation(
                composition = composition,
                progress = { progress },
                modifier = Modifier.size(animType.overlaySize())
            )
            if (label != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

/**
 * Inline Lottie — composable in place, supports looping.
 */
@Composable
fun MascotInline(
    animType: MascotAnimType,
    modifier: Modifier = Modifier,
    autoPlay: Boolean = true,
    iterations: Int = 1,
    size: Int = 120
) {
    val spec = LottieCompositionSpec.RawRes(animType.toRawRes())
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
    // New smoothymon variants
    SMOOTHYMON_CLAP,      // clapping — task complete, gacha result, mood success
    SMOOTHYMON_LOVE,      // love/hearts — wish redeem, profile avatar
    SMOOTHYMON_CRY,       // crying — mood converter sad/angry state
    SMOOTHYMON_HW1,       // halloween variant 1
    SMOOTHYMON_HW2,       // halloween variant 2
    SMOOTHYMON_HW3,       // halloween variant 3
    SMOOTHYMON_HW4;       // halloween variant 4

    fun toRawRes(): Int = when (this) {
        TAP_BURST -> com.stickergo.app.R.raw.tap_burst
        SMOOTHYMON_TYPING -> com.stickergo.app.R.raw.smoothymon_typing
        CUTE_BABY_GIRL -> com.stickergo.app.R.raw.cute_baby_girl
        GAMING_CONSOLE -> com.stickergo.app.R.raw.gaming_console
        SMOOTHYMON_CLAP -> com.stickergo.app.R.raw.smoothymon_clap
        SMOOTHYMON_LOVE -> com.stickergo.app.R.raw.smoothymon_love
        SMOOTHYMON_CRY -> com.stickergo.app.R.raw.smoothymon_cry
        SMOOTHYMON_HW1 -> com.stickergo.app.R.raw.smoothymon_hw1
        SMOOTHYMON_HW2 -> com.stickergo.app.R.raw.smoothymon_hw2
        SMOOTHYMON_HW3 -> com.stickergo.app.R.raw.smoothymon_hw3
        SMOOTHYMON_HW4 -> com.stickergo.app.R.raw.smoothymon_hw4
    }

    fun overlaySize() = when (this) {
        TAP_BURST -> 220.dp
        SMOOTHYMON_TYPING -> 160.dp
        CUTE_BABY_GIRL -> 100.dp
        GAMING_CONSOLE -> 240.dp
        SMOOTHYMON_CLAP -> 180.dp
        SMOOTHYMON_LOVE -> 160.dp
        SMOOTHYMON_CRY -> 160.dp
        SMOOTHYMON_HW1 -> 120.dp
        SMOOTHYMON_HW2 -> 120.dp
        SMOOTHYMON_HW3 -> 120.dp
        SMOOTHYMON_HW4 -> 120.dp
    }
}
