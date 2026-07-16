package com.stickergo.app.ui.badges

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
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

    // Animated entry
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
            .statusBarsPadding()
    ) {
        // ── Header ──
        Column(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(AppIcons.Medal, "徽章", size = 28.dp)
                Spacer(Modifier.width(8.dp))
                Text("勋章收集册", style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold, color = OnBackground)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = {
                    val json = viewModel.exportRecommendedTasks()
                    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("推荐任务", json))
                    message = "✅ 已复制到剪贴板"
                }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "导出", modifier = Modifier.size(18.dp), tint = TextSub)
                }
                IconButton(onClick = { showImportDialog = true }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Upload, contentDescription = "导入", modifier = Modifier.size(18.dp), tint = TextSub)
                }
            }
            Spacer(Modifier.height(12.dp))

            // Progress dots + count
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.badges.forEach { badge ->
                        val color = if (badge.unlocked) Color(badge.definition.color) else Color(0xFFE2E8F0)
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    "${state.totalUnlocked}/${state.totalBadges} 枚",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = OnBackground
                )
            }

            // Encouragement text
            Spacer(Modifier.height(6.dp))
            val encouragement = encouragementText(state)
            if (encouragement.isNotEmpty()) {
                Text(encouragement, style = MaterialTheme.typography.bodySmall, color = TextSub)
            }

            message?.let { msg ->
                Spacer(Modifier.height(4.dp))
                Text(msg, style = MaterialTheme.typography.bodySmall, color = if (msg.contains("✅")) BrandPrimary else Error)
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── Page cards ──
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 40.dp)
        ) {
            items(state.pages.size) { index ->
                val page = state.pages[index]
                val isComplete = page.unlockedCount == page.totalCount && page.totalCount > 0
                val pageColor = page.badges.firstOrNull()?.definition?.color?.let { Color(it) } ?: BrandPrimary

                AnimatedVisibility(
                    visible = visible,
                    enter = slideInVertically(
                        initialOffsetY = { it / 4 },
                        animationSpec = tween(400, delayMillis = index * 80)
                    ) + fadeIn(animationSpec = tween(400, delayMillis = index * 80))
                ) {
                    PageCard(
                        page = page,
                        isComplete = isComplete,
                        pageColor = pageColor,
                        newlyUnlockedIds = state.newlyUnlockedIds,
                        onBadgeClick = { viewModel.selectBadge(it) }
                    )
                }
            }
        }
    }

    // ── Import dialog ──
    if (showImportDialog) {
        ImportJsonDialog(
            title = "导入推荐任务",
            onDismiss = { showImportDialog = false },
            onConfirm = { jsonStr ->
                val count = viewModel.importRecommendedTasks(jsonStr)
                message = if (count >= 0) "✅ 导入成功！$count 条" else "❌ 导入失败"
                showImportDialog = false
            }
        )
    }

    // ── Detail Sheet ──
    state.selectedBadge?.let { badge ->
        BadgeDetailSheet(
            badge = badge,
            recommendedTasks = state.recommendedTasks,
            familyMembers = state.familyMembers,
            addedTaskMessage = state.addedTaskMessage,
            isNewlyUnlocked = badge.definition.id in state.newlyUnlockedIds,
            onAddTask = { viewModel.addRecommendedTask(it, badge.definition.id) },
            onDismiss = { viewModel.selectBadge(null) },
            onDismissMessage = { viewModel.dismissMessage() }
        )
    }
}

// ═══════════════════════════════════════════
// Page Card
// ═══════════════════════════════════════════
@Composable
private fun PageCard(
    page: BadgePage,
    isComplete: Boolean,
    pageColor: Color,
    newlyUnlockedIds: Set<String>,
    onBadgeClick: (BadgeUiItem) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Page header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${page.emoji} ${page.title}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, color = OnBackground)
                Spacer(Modifier.weight(1f))
                Text("${page.unlockedCount}/${page.totalCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isComplete) pageColor else TextSub)
                if (isComplete) {
                    Spacer(Modifier.width(4.dp))
                    Text("✓", color = pageColor, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(12.dp))

            // Stickers — chunked rows for 4-max per page
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                page.badges.chunked(4).forEach { rowBadges ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowBadges.forEach { badge ->
                            BadgeSticker(
                                badge = badge,
                                isNewlyUnlocked = badge.definition.id in newlyUnlockedIds,
                                onClick = { onBadgeClick(badge) }
                            )
                        }
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════
// Badge Sticker
// ═══════════════════════════════════════════
@Composable
private fun BadgeSticker(
    badge: BadgeUiItem,
    isNewlyUnlocked: Boolean,
    onClick: () -> Unit
) {
    val badgeColor = Color(badge.definition.color)
    val stickerSize = 72.dp

    // Newly unlocked: bounce-in animation
    var stickerScale by remember { mutableStateOf(if (isNewlyUnlocked) 0.3f else 1f) }
    LaunchedEffect(isNewlyUnlocked) {
        if (isNewlyUnlocked) {
            // Brief stagger then bounce
            kotlinx.coroutines.delay(400)
            stickerScale = 1.3f
            kotlinx.coroutines.delay(150)
            stickerScale = 0.9f
            kotlinx.coroutines.delay(100)
            stickerScale = 1f
        }
    }

    // Random slight rotation for sticker feel
    val stickerRotation = remember { (Math.random() * 6 - 3).toFloat() }

    Column(
        modifier = Modifier
            .width(stickerSize)
            .scale(stickerScale)
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (badge.unlocked) {
            // ── Unlocked: full-color sticker with glossy overlay ──
            Box(
                modifier = Modifier
                    .size(stickerSize)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(badgeColor.copy(alpha = 0.3f), badgeColor.copy(alpha = 0.6f))
                        )
                    )
                    .border(1.5.dp, badgeColor.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .rotate(stickerRotation),
                contentAlignment = Alignment.Center
            ) {
                // Gloss highlight
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(Color.White.copy(alpha = 0.3f), Color.Transparent),
                                start = Offset(0f, 0f), end = Offset(0f, Float.POSITIVE_INFINITY)
                            ),
                            RoundedCornerShape(16.dp)
                        )
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(badge.definition.icon, fontSize = 30.sp)
                    Text(
                        badge.definition.title,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = OnBackground,
                        maxLines = 2
                    )
                }
            }
        } else {
            // ── Locked: dashed outline + ghost preview ──
            Box(
                modifier = Modifier
                    .size(stickerSize)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFF8FAFC))
                    .border(1.5.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                    .rotate(stickerRotation),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("?", fontSize = 28.sp, color = Color(0xFFCBD5E1),
                        fontWeight = FontWeight.Bold)
                    Text(
                        badge.definition.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSub,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                    if (badge.progress > 0f) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            progressText(badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════
// Detail Bottom Sheet (Dialog-based)
// ═══════════════════════════════════════════
@Composable
private fun BadgeDetailSheet(
    badge: BadgeUiItem,
    recommendedTasks: List<RecommendedTask>,
    familyMembers: List<com.stickergo.app.data.model.FamilyMemberEntity>,
    addedTaskMessage: String?,
    isNewlyUnlocked: Boolean,
    onAddTask: (RecommendedTask) -> Unit,
    onDismiss: () -> Unit,
    onDismissMessage: () -> Unit
) {
    val badgeColor = Color(badge.definition.color)
    val pct = Math.round(badge.progress * 100)

    // Reveal animation
    var revealScale by remember { mutableStateOf(0.85f) }
    LaunchedEffect(Unit) { revealScale = 1f }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .scale(revealScale),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Icon with glow
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    badgeColor.copy(alpha = 0.25f),
                                    badgeColor.copy(alpha = 0.05f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (badge.unlocked) {
                        Text(badge.definition.icon, fontSize = 48.sp)
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("?", fontSize = 40.sp, color = TextSub)
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Title
                Text(badge.definition.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))

                // Philosophy quote
                Text("“${badge.definition.philosophy}”",
                    style = MaterialTheme.typography.bodyMedium,
                    color = badgeColor,
                    textAlign = TextAlign.Center,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                Spacer(Modifier.height(12.dp))

                // Condition
                Text(
                    badge.definition.condition,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSub,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))

                if (badge.unlocked) {
                    // Unlocked state
                    Box(
                        modifier = Modifier
                            .background(badgeColor.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text("✅ 已解锁", fontWeight = FontWeight.Bold, color = badgeColor)
                    }

                    if (isNewlyUnlocked) {
                        Spacer(Modifier.height(4.dp))
                        Text("🎉 刚刚获得！", style = MaterialTheme.typography.labelSmall, color = BrandPrimary)
                    }
                } else {
                    // Progress ring
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { badge.progress },
                            modifier = Modifier.size(80.dp),
                            color = badgeColor,
                            strokeWidth = 6.dp,
                            trackColor = Color(0xFFF1F5F9)
                        )
                        Text(
                            "$pct%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(progressDetail(badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSub)
                }

                // Recommended tasks for locked badges
                if (!badge.unlocked && recommendedTasks.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    Text("🎯 推荐任务",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    recommendedTasks.forEach { rec ->
                        val member = familyMembers.find { it.mbtiType == rec.familyMemberMbti }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(rec.icon, fontSize = 20.sp)
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.title, style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium, color = OnBackground)
                                if (member != null) {
                                    Text("${member.icon} ${member.name} · ${member.mbtiType}",
                                        style = MaterialTheme.typography.labelSmall, color = BrandSecondary)
                                }
                            }
                            Text("+${rec.magnetReward}🧲", style = MaterialTheme.typography.labelSmall,
                                color = MagnetGold, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(4.dp))
                            IconButton(onClick = { onAddTask(rec) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Add, contentDescription = "添加",
                                    modifier = Modifier.size(18.dp), tint = BrandPrimary)
                            }
                        }
                    }
                }

                addedTaskMessage?.let { msg ->
                    Spacer(Modifier.height(12.dp))
                    Text(msg, style = MaterialTheme.typography.bodySmall,
                        color = BrandPrimary, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = onDismissMessage) { Text("知道了") }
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
                    Text(
                        if (badge.unlocked) "太棒了！" else "继续加油！",
                        color = if (badge.unlocked) badgeColor else TextSub,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// ═══════════════════════════════════════════
// Helpers
// ═══════════════════════════════════════════

private fun encouragementText(state: BadgeUiState): String {
    val locked = state.badges.filter { !it.unlocked }
    if (locked.isEmpty()) return "🎉 全部集齐！你太厉害了！"

    // Find the badge closest to unlocking
    val nearest = locked.maxByOrNull { it.progress } ?: return ""
    val pct = Math.round(nearest.progress * 100)

    return when {
        pct >= 80 -> "🔥 离「${nearest.definition.title}」只差一点点！"
        pct >= 50 -> "💪「${nearest.definition.title}」进度过半，继续加油！"
        else -> "✨ 完成每日挑战，解锁更多勋章吧！"
    }
}

private fun progressText(badge: BadgeUiItem): String {
    val pct = Math.round(badge.progress * 100)
    return "$pct%"
}

private fun progressDetail(badge: BadgeUiItem): String {
    val pct = Math.round(badge.progress * 100)
    return when (badge.definition.id) {
        "badge-streak" -> "连续打卡进行中"
        "badge-recorder" -> "还需要更多记录"
        "badge-homerun" -> "完成全垒打吧"
        else -> "完成专属任务解锁"
    }
}

// ═══════════════════════════════════════════
// Import Dialog (unchanged from original)
// ═══════════════════════════════════════════
@Composable
fun ImportJsonDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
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
                            if (text.isNotBlank()) onConfirm(text) else { error = true }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
                    ) { Text("导入") }
                }
            }
        }
    }
}
