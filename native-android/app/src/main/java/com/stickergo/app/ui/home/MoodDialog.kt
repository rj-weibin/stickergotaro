package com.stickergo.app.ui.home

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.stickergo.app.R
import com.stickergo.app.ui.theme.*

data class MonsterMood(val iconRes: Int, val label: String, val color: Color)

@Composable
fun MoodDialog(
    onDismiss: () -> Unit,
    onSuccess: (String) -> Unit
) {
    var showSuccess by remember { mutableStateOf(false) }
    var selectedMood by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val moods = listOf(
        MonsterMood(R.drawable.ic_monster_angry, "愤怒", Color(0xFFE53935)),
        MonsterMood(R.drawable.ic_monster_sad, "伤心", Color(0xFF1E88E5)),
        MonsterMood(R.drawable.ic_monster_scared, "害怕", Color(0xFF212121))
    )

    Dialog(onDismissRequest = if (showSuccess) onDismiss else { {} }) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!showSuccess) {
                    Text("🌈", fontSize = 48.sp)
                    Spacer(Modifier.height(16.dp))
                    Text("心情转换器", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = OnBackground)
                    Spacer(Modifier.height(8.dp))
                    Text("把坏心情变成好心情，还能赢磁贴！", style = MaterialTheme.typography.bodyMedium, color = TextSub)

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
                                            scope.launch {
                                                delay(500)
                                                showSuccess = true
                                                onSuccess(mood.label)
                                            }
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
                                Text(mood.label, style = MaterialTheme.typography.bodySmall, color = mood.color, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    TextButton(onClick = onDismiss) { Text("取消", color = TextSub) }
                } else {
                    Text("🎉", fontSize = 64.sp)
                    Spacer(Modifier.height(16.dp))
                    Text("太棒了！", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = BrandPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text("你成功控制了情绪！", style = MaterialTheme.typography.bodyMedium, color = TextSub)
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
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
                    ) {
                        Text("完成")
                    }
                }
            }
        }
    }
}
