package com.stickergo.app.ui.home

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.airbnb.lottie.compose.*
import com.airbnb.lottie.compose.LottieConstants
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.stickergo.app.R
import com.stickergo.app.ui.components.MascotInline
import com.stickergo.app.ui.components.MascotAnimType
import com.stickergo.app.ui.theme.*

data class MonsterMood(val iconRes: Int, val label: String, val color: Color)

@Composable
fun MoodDialog(
    onDismiss: () -> Unit,
    onSuccess: (String) -> Unit
) {
    var phase by remember { mutableStateOf("select") } // select | transforming | done
    var selectedMood by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val moods = listOf(
        MonsterMood(R.drawable.ic_monster_angry, "愤怒", Color(0xFFE53935)),
        MonsterMood(R.drawable.ic_monster_sad, "伤心", Color(0xFF1E88E5)),
        MonsterMood(R.drawable.ic_monster_scared, "害怕", Color(0xFF212121))
    )

    // Compose transform animation
    val transformProgress = remember { Animatable(0f) }
    LaunchedEffect(phase) {
        if (phase == "transforming") {
            transformProgress.snapTo(0f)
            transformProgress.animateTo(1f, animationSpec = tween(2000, easing = FastOutSlowInEasing))
            selectedMood?.let { onSuccess(it) }
            delay(500)
            phase = "done"
        }
    }

    // tap_burst for done phase
    // Clap Lottie for success phase
    val clapSpec = LottieCompositionSpec.RawRes(R.raw.smoothymon_clap)
    val clapComp by rememberLottieComposition(clapSpec)
    val clapProgress by animateLottieCompositionAsState(
        composition = clapComp, iterations = 1, isPlaying = phase == "done"
    )

    Dialog(onDismissRequest = { if (phase != "transforming") onDismiss() }) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            when (phase) {
                "select" -> {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("🌈", fontSize = 48.sp)
                        Spacer(Modifier.height(16.dp))
                        Text("心情转换器", style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold, color = OnBackground)
                        Spacer(Modifier.height(8.dp))
                        Text("把坏心情变成好心情，还能赢磁贴！",
                            style = MaterialTheme.typography.bodyMedium, color = TextSub)

                        Spacer(Modifier.height(24.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            moods.forEach { mood ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            if (selectedMood == null) {
                                                selectedMood = mood.label
                                                phase = "transforming"
                                            }
                                        }
                                        .background(if (selectedMood == mood.label) Color(0xFFF3F4F6) else Color.Transparent)
                                        .padding(8.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = mood.iconRes),
                                        contentDescription = mood.label,
                                        modifier = Modifier.size(52.dp)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(mood.label, style = MaterialTheme.typography.bodySmall,
                                        color = mood.color, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                        TextButton(onClick = onDismiss) { Text("取消", color = TextSub) }
                    }
                }

                "transforming" -> {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val grayAlpha = (1f - transformProgress.value).coerceIn(0f, 1f)
                        val colorScale = 0.5f + transformProgress.value * 0.6f

                        // Crying smoothymon during transformation
                        if (grayAlpha > 0.1f) {
                            MascotInline(
                                animType = MascotAnimType.SMOOTHYMON_CRY,
                                modifier = Modifier.size(120.dp),
                                autoPlay = true,
                                iterations = LottieConstants.IterateForever,
                                size = 120
                            )
                            Spacer(Modifier.height(8.dp))
                            Text("正在吸收负面情绪...", fontWeight = FontWeight.Bold,
                                color = Color(0xFF94A3B8), fontSize = 16.sp)
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.scale(colorScale)
                            ) {
                                Text("🌟", fontSize = 56.sp)
                                Text("情绪转化中...", fontWeight = FontWeight.Bold,
                                    color = BrandPrimary, fontSize = 16.sp)
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        LinearProgressIndicator(
                            progress = { transformProgress.value },
                            modifier = Modifier.fillMaxWidth().height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = BrandPrimary, trackColor = Color(0xFFE2E8F0)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("深呼吸，坏情绪正在被净化 ✨",
                            style = MaterialTheme.typography.bodySmall, color = TextSub)
                    }
                }

                "done" -> {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Lottie burst
                        LottieAnimation(
                            composition = clapComp,
                            progress = { clapProgress },
                            modifier = Modifier.size(120.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("情绪转化成功！", style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold, color = BrandPrimary)
                        Spacer(Modifier.height(8.dp))
                        Text("不好的情绪已经被魔法净化啦！\n现在的你充满了平静与力量 ✨",
                            style = MaterialTheme.typography.bodyMedium, color = TextSub,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFFEF3C7), RoundedCornerShape(16.dp))
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text("+2 磁贴 🌟", fontWeight = FontWeight.Bold, color = MagnetGold)
                        }
                        Spacer(Modifier.height(24.dp))
                        Button(
                            onClick = onDismiss, modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
                        ) { Text("太棒了！") }
                    }
                }
            }
        }
    }
}
