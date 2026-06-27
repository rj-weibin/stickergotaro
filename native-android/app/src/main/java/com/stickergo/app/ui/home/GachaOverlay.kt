package com.stickergo.app.ui.home

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stickergo.app.data.model.TaskEntity
import com.stickergo.app.ui.components.MascotOverlay
import com.stickergo.app.ui.components.MascotAnimType
import com.stickergo.app.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun GachaOverlay(
    resultTask: TaskEntity?,
    spinning: Boolean,
    onSpin: () -> Unit,
    onClaim: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val displayTexts = listOf("🔮", "🎲", "🎯", "🌟", "💎", "🎁", "🀄", "🎪")
    var displayIndex by remember { mutableStateOf(0) }

    // Cycle display text while spinning
    LaunchedEffect(spinning) {
        if (spinning) {
            while (true) {
                displayIndex = (displayIndex + 1) % displayTexts.size
                delay(80)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable { if (!spinning) onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "🎰 随机挑战",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "把命运交给扭蛋机！",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSub,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(24.dp))

                // Gacha animation area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .size(200.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (spinning) BgPurple.copy(alpha = 0.08f) else Color(0xFFF8FAFC)),
                    contentAlignment = Alignment.Center
                ) {
                    if (spinning) {
                        // Spinning rotation + wobble
                        val infiniteTransition = rememberInfiniteTransition(label = "spin")
                        val rotation by infiniteTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(500, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "rotation"
                        )
                        val currentIcon = displayTexts[displayIndex]
                        Text(
                            text = currentIcon,
                            fontSize = 64.sp,
                            modifier = Modifier.offset(
                                x = (8 * kotlin.math.sin(rotation * 0.05.toFloat())).dp,
                                y = (4 * kotlin.math.cos(rotation * 0.07.toFloat())).dp
                            )
                        )
                    } else if (resultTask != null) {
                        // Show result
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text("🎉", fontSize = 48.sp)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "抽到了！",
                                fontWeight = FontWeight.Bold,
                                color = BrandPrimary,
                                fontSize = 16.sp
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                resultTask.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(resultTask.icon, fontSize = 40.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "+${resultTask.magnetReward} 🧲",
                                style = MaterialTheme.typography.labelMedium,
                                color = MagnetGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Text(
                            "👆 点击下方按钮抽取",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSub,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                if (resultTask != null && !spinning) {
                    // Claim & retry
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = onRetry, shape = RoundedCornerShape(14.dp)) {
                            Text("再抽一次")
                        }
                        Button(
                            onClick = onClaim,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text("加入任务") }
                    }
                } else if (!spinning) {
                    // Pull handle
                    Button(
                        onClick = {
                            scope.launch {
                                onSpin()
                                delay(1800)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("🔮 开始抽取", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                } else {
                    CircularProgressIndicator(
                        color = BrandPrimary,
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 3.dp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "正在抽取中...",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSub,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!spinning && resultTask == null) {
                    Spacer(Modifier.height(16.dp))
                    TextButton(onClick = onDismiss) { Text("关闭") }
                }
            }
        }
    }
}
