package com.stickergo.app.ui.home

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.*
import com.stickergo.app.R
import com.stickergo.app.data.model.TaskEntity
import com.stickergo.app.ui.components.MascotInline
import com.stickergo.app.ui.components.MascotAnimType
import com.stickergo.app.ui.theme.*

@Composable
fun GachaOverlay(
    resultTask: TaskEntity?,
    spinning: Boolean,
    onSpin: () -> Unit,
    onClaim: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val showResult = !spinning && resultTask != null

    // ── Compose wobble for idle egg ──
    val infiniteTransition = rememberInfiniteTransition(label = "gachaWobble")
    val wobbleScale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ), label = "wobble"
    )

    // Tap burst Lottie for result celebration
    val burstSpec = LottieCompositionSpec.RawRes(R.raw.smoothymon_clap)
    val burstComp by rememberLottieComposition(burstSpec)
    val burstProgress by animateLottieCompositionAsState(
        composition = burstComp,
        iterations = 1,
        isPlaying = showResult
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable { if (showResult) onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .heightIn(max = 520.dp)
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .padding(28.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("🎰 扭蛋挑战", style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                Text("把命运交给扭蛋机！", style = MaterialTheme.typography.bodyMedium,
                    color = TextSub, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(24.dp))

                // ── Animation area ──
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        spinning -> {
                            // Smoothymon shaking during gacha
                            MascotInline(
                                animType = MascotAnimType.SMOOTHYMON_TYPING,
                                modifier = Modifier.size(120.dp),
                                autoPlay = true,
                                iterations = LottieConstants.IterateForever,
                                size = 120
                            )
                        }
                        showResult -> {
                            // Lottie burst + result
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                LottieAnimation(
                                    composition = burstComp,
                                    progress = { burstProgress },
                                    modifier = Modifier.size(140.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text("抽到了！", fontWeight = FontWeight.Bold,
                                    color = BrandPrimary, fontSize = 18.sp)
                                Spacer(Modifier.height(8.dp))
                                Text(resultTask!!.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center)
                                Spacer(Modifier.height(4.dp))
                                Text(resultTask.icon, fontSize = 32.sp)
                                Spacer(Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("+${resultTask.magnetReward} ",
                                        color = MagnetGold, fontWeight = FontWeight.Bold)
                                    Text("🧲", fontSize = 15.sp)
                                }
                            }
                        }
                        else -> {
                            // Idle: big egg
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("🥚", fontSize = 72.sp,
                                    modifier = Modifier.scale(wobbleScale))
                                Spacer(Modifier.height(8.dp))
                                Text("👆 点击下方按钮抽取",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSub)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                // ── Buttons ──
                when {
                    showResult -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(onClick = onRetry,
                                shape = RoundedCornerShape(14.dp)) { Text("再抽一次") }
                            Button(onClick = onClaim,
                                colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                                shape = RoundedCornerShape(14.dp)) { Text("加入任务") }
                        }
                    }
                    spinning -> {
                        Text("蛋蛋在摇晃...", style = MaterialTheme.typography.bodySmall,
                            color = TextSub, textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth())
                    }
                    else -> {
                        Button(onClick = onSpin, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                            shape = RoundedCornerShape(16.dp)) {
                            Text("🔮 开始抽取", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                        Spacer(Modifier.height(12.dp))
                        TextButton(onClick = onDismiss) { Text("关闭") }
                    }
                }
            }
        }
    }
}

