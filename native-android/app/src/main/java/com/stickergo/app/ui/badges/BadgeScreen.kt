package com.stickergo.app.ui.badges

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Upload
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.stickergo.app.service.RecommendedTask
import com.stickergo.app.ui.components.AppIcon
import com.stickergo.app.ui.components.AppIcons
import com.stickergo.app.ui.theme.*

@Composable
fun BadgeScreen(viewModel: BadgeViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var showImportDialog by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(PageBackground).statusBarsPadding().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(AppIcons.Medal, "徽章", size = 28.dp)
            Spacer(Modifier.width(8.dp))
            Text("徽章墙", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = OnBackground)
            Spacer(Modifier.weight(1f))
            // Export button
            IconButton(onClick = {
                val json = viewModel.exportRecommendedTasks()
                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("推荐任务", json))
                message = "✅ 推荐任务已复制到剪贴板"
            }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.ContentCopy, contentDescription = "导出", modifier = Modifier.size(18.dp), tint = TextSub)
            }
            // Import button
            IconButton(onClick = { showImportDialog = true }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Upload, contentDescription = "导入", modifier = Modifier.size(18.dp), tint = TextSub)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "已解锁 ${state.badges.count { it.unlocked }}/${state.badges.size}",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSub
        )
        Spacer(Modifier.height(16.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(state.badges) { badge ->
                BadgeGridItem(
                    badge = badge,
                    onClick = { viewModel.selectBadge(badge) }
                )
            }
        }

        message?.let { msg ->
            Spacer(Modifier.height(8.dp))
            Text(msg, style = MaterialTheme.typography.bodySmall, color = if (msg.contains("✅")) BrandPrimary else Error)
        }
    }

    // Import dialog
    if (showImportDialog) {
        ImportJsonDialog(
            title = "导入推荐任务",
            onDismiss = { showImportDialog = false },
            onConfirm = { jsonStr ->
                val count = viewModel.importRecommendedTasks(jsonStr)
                message = if (count >= 0) "✅ 导入成功！$count 条推荐任务" else "❌ 导入失败，请检查JSON格式"
                showImportDialog = false
            }
        )
    }

    // Detail dialog
    state.selectedBadge?.let { badge ->
        BadgeDetailDialog(
            badge = badge,
            recommendedTasks = state.recommendedTasks,
            familyMembers = state.familyMembers,
            addedTaskMessage = state.addedTaskMessage,
            onAddTask = { rec -> viewModel.addRecommendedTask(rec, badge.definition.id) },
            onDismiss = { viewModel.selectBadge(null) },
            onDismissMessage = { viewModel.dismissMessage() }
        )
    }
}

@Composable
private fun BadgeGridItem(badge: BadgeUiItem, onClick: () -> Unit) {
    val alpha = if (badge.unlocked) 1f else 0.4f

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(8.dp)
            .alpha(alpha),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(Color(badge.definition.color).copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text(badge.definition.icon, fontSize = 28.sp)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            badge.definition.title,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            fontWeight = if (badge.unlocked) FontWeight.Medium else FontWeight.Normal
        )
        if (!badge.unlocked && badge.progress > 0f) {
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { badge.progress },
                modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                color = Color(badge.definition.color)
            )
        }
    }
}

@Composable
private fun BadgeDetailDialog(
    badge: BadgeUiItem,
    recommendedTasks: List<RecommendedTask>,
    familyMembers: List<com.stickergo.app.data.model.FamilyMemberEntity>,
    addedTaskMessage: String?,
    onAddTask: (RecommendedTask) -> Unit,
    onDismiss: () -> Unit,
    onDismissMessage: () -> Unit
) {
    val pct = Math.round(badge.progress * 100)
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Icon
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(Color(badge.definition.color).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(badge.definition.icon, fontSize = 40.sp)
                }
                Spacer(Modifier.height(16.dp))
                Text(badge.definition.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Text(badge.definition.philosophy,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(badge.definition.color),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                Text(
                    badge.definition.condition,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))

                if (badge.unlocked) {
                    AssistChip(onClick = {}, label = { Text("✓ 已解锁") })
                } else {
                    LinearProgressIndicator(
                        progress = { badge.progress },
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                        color = Color(badge.definition.color)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text("$pct%", style = MaterialTheme.typography.labelSmall)
                }

                // Recommended tasks for locked badges
                if (!badge.unlocked && recommendedTasks.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    Text("🎯 推荐任务",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = OnBackground,
                        modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    recommendedTasks.forEach { rec ->
                        val familyMember = familyMembers.find { it.mbtiType == rec.familyMemberMbti }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(rec.icon, fontSize = 20.sp)
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = OnBackground)
                                if (familyMember != null) {
                                    Text("${familyMember.icon} ${familyMember.name} · ${familyMember.mbtiType}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrandSecondary)
                                } else if (rec.familyMemberMbti.isNotEmpty()) {
                                    Text("推荐家人: ${rec.familyMemberMbti}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSub)
                                }
                            }
                            Text("+${rec.magnetReward}🧲",
                                style = MaterialTheme.typography.labelSmall,
                                color = MagnetGold,
                                fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(4.dp))
                            IconButton(onClick = { onAddTask(rec) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Add, contentDescription = "添加",
                                    modifier = Modifier.size(18.dp), tint = BrandPrimary)
                            }
                        }
                    }
                }

                // Success message
                addedTaskMessage?.let { msg ->
                    Spacer(Modifier.height(12.dp))
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = BrandPrimary, fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(20.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF1F5F9), RoundedCornerShape(12.dp))
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("知道啦", color = TextSub, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ImportJsonDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Text("粘贴JSON内容到下方输入框", style = MaterialTheme.typography.bodySmall, color = TextSub)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; error = false },
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    isError = error,
                    placeholder = { Text("在此粘贴JSON...") },
                    shape = RoundedCornerShape(12.dp)
                )
                if (error) {
                    Spacer(Modifier.height(4.dp))
                    Text("JSON格式错误", color = Error, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (text.isNotBlank()) {
                                onConfirm(text)
                            } else {
                                error = true
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
                    ) { Text("导入") }
                }
            }
        }
    }
}
