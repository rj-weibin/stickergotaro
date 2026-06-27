package com.stickergo.app.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.stickergo.app.data.model.LogEntity
import com.stickergo.app.data.model.RewardEntity
import com.stickergo.app.data.model.TaskEntity
import com.stickergo.app.ui.components.AppIcon
import com.stickergo.app.ui.components.AppIcons
import com.stickergo.app.ui.components.MascotInline
import com.stickergo.app.ui.components.MascotAnimType
import com.stickergo.app.ui.theme.*
import com.stickergo.app.ui.badges.ImportJsonDialog
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ProfileScreen(viewModel: ProfileViewModel = hiltViewModel(), navController: NavController? = null) {
    val state by viewModel.uiState.collectAsState()

    // Admin mode full-screen overlays
    when (state.adminMode) {
        AdminMode.TASKS -> TaskManagerScreen(
            tasks = state.tasks,
            familyMembers = state.familyMembers,
            badgeDefinitions = viewModel.badgeDefinitions,
            onAdd = { title, icon, reward, type, limit, target, bonus, badgeTag, familyMemberId ->
                viewModel.addTask(title, icon, reward, type, limit, target, bonus, badgeTag, familyMemberId)
            },
            onDelete = { viewModel.deleteTask(it) },
            onToggleActive = { viewModel.toggleTaskActive(it) },
            onClose = { viewModel.closeAdmin() },
            onExport = { viewModel.exportTasksJson() },
            onImport = { viewModel.importTasksJson(it) }
        )
        AdminMode.REWARDS -> RewardManagerScreen(
            rewards = state.rewards,
            onAdd = { title, icon, cost, desc, currency ->
                viewModel.addReward(title, icon, cost, desc, currency)
            },
            onDelete = { viewModel.deleteReward(it) },
            onClose = { viewModel.closeAdmin() },
            onExport = { viewModel.exportRewardsJson() },
            onImport = { viewModel.importRewardsJson(it) }
        )
        AdminMode.STARS -> StarManagerScreen(
            magnets = state.prefs.magnets,
            stars = state.prefs.starTokens,
            onAddMagnets = { viewModel.adminAddMagnets(it) },
            onAddStars = { viewModel.adminAddStarTokens(it) },
            onClose = { viewModel.closeAdmin() }
        )
        AdminMode.NONE -> {
            when (state.reportMode) {
                ReportMode.WEEKLY -> WeeklyReportScreen(logs = state.logs, onClose = { viewModel.closeReport() })
                ReportMode.MONTHLY -> MonthlyReportScreen(logs = state.logs, onClose = { viewModel.closeReport() })
                ReportMode.NONE -> {
                    // Main profile view
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(PageBackground)
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item { ProfileHeader(state) }
                        item { WeeklyMilestoneCard(state, onClaim = { viewModel.claimWeeklyMilestone() }) }
                        item { AdminActions(onRequest = { viewModel.requestAdminAccess(it) }) }
                        item { FamilyProfileEntry(onClick = { navController?.navigate("family") }) }
                        
                        item { 
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("最近动态报表", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = OnBackground, modifier = Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Card(
                                    modifier = Modifier.weight(1f).clickable { viewModel.openReport(ReportMode.WEEKLY) },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("📅", fontSize = 24.sp)
                                        Spacer(Modifier.height(8.dp))
                                        Text("周报", fontWeight = FontWeight.Bold)
                                    }
                                }
                                Card(
                                    modifier = Modifier.weight(1f).clickable { viewModel.openReport(ReportMode.MONTHLY) },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("📊", fontSize = 24.sp)
                                        Spacer(Modifier.height(8.dp))
                                        Text("月报", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        item { SyncBackupCard(viewModel, state) }
                    }
                }
            }
        }
    }

    // Math gate
    if (state.showMathGate) {
        MathGateDialog(
            question = state.mathQuestion,
            onAnswer = { viewModel.verifyMathAnswer(it) },
            onDismiss = { viewModel.dismissMathGate() }
        )
    }
}

@Composable
private fun ProfileHeader(state: ProfileUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGlass),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(
                            brush = Brush.linearGradient(listOf(BgPurple, BgPink)),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) { MascotInline(MascotAnimType.CUTE_BABY_GIRL, size = 52, autoPlay = true, iterations = Int.MAX_VALUE) }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(state.prefs.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = OnBackground)
                    Text("已完成 ${state.prefs.totalTasksCompleted} 个任务", style = MaterialTheme.typography.bodySmall, color = TextSub)
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                StatBadge("🧲", "${state.prefs.magnets}", "磁贴")
                StatBadge("⭐", "${state.prefs.starTokens}", "星星")
                StatBadge("🔥", "${state.prefs.streak}天", "连续")
            }
        }
    }
}

@Composable
private fun StatBadge(icon: String, value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .background(Color.White, shape = RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(icon, fontSize = 14.sp)
                Spacer(Modifier.width(4.dp))
                Text(value, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = OnBackground)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSub)
    }
}

@Composable
private fun WeeklyMilestoneCard(state: ProfileUiState, onClaim: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFAF5FF))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("⭐", fontSize = 20.sp)
                Spacer(Modifier.width(8.dp))
                Text("每周里程碑", fontWeight = FontWeight.SemiBold, color = OnBackground)
                Spacer(Modifier.weight(1f))
                Text("${state.weeklyMagnetsEarned % 20}/20 🧲", style = MaterialTheme.typography.bodySmall, color = TextSub)
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { state.milestoneProgress },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = StarPurple,
                trackColor = Color(0xFFEDE9FE)
            )
            Spacer(Modifier.height(8.dp))
            Text("每积累20个磁贴可兑换1颗星星", style = MaterialTheme.typography.bodySmall, color = TextSub)
            if (state.canClaimMilestone) {
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onClaim,
                    colors = ButtonDefaults.buttonColors(containerColor = StarPurple),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("领取 ⭐ +1") }
            }
        }
    }
}

@Composable
private fun AdminActions(onRequest: (AdminMode) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGlass)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(AppIcons.Settings, "管理", size = 20.dp)
                Spacer(Modifier.width(6.dp))
                Text("管理中心", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = OnBackground)
            }
            Text("家长可管理任务、奖励和货币", style = MaterialTheme.typography.bodySmall, color = TextSub)
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminButton(AppIcons.Clipboard, "任务", Modifier.weight(1f)) { onRequest(AdminMode.TASKS) }
                AdminButton(AppIcons.Gift, "奖励", Modifier.weight(1f)) { onRequest(AdminMode.REWARDS) }
                AdminButton(AppIcons.Coin, "货币", Modifier.weight(1f)) { onRequest(AdminMode.STARS) }
            }
        }
    }
}

@Composable
private fun AdminButton(icon: Int, text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(icon, text, size = 16.dp)
            Spacer(Modifier.width(2.dp))
            Text(text, fontSize = 12.sp, maxLines = 1)
        }
    }
}

@Composable
private fun FamilyProfileEntry(onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGlass)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(BgPurple.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("👨‍👩‍👧", fontSize = 20.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("家人档案", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = OnBackground)
                Text("MBTI 特质 · 共创任务", style = MaterialTheme.typography.bodySmall, color = TextSub)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextSub, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun LogItem(log: LogEntity) {
    val dateFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    val icon = when (log.type) { "earn" -> "➕"; "spend" -> "➖"; "homerun" -> "💎"; "wish" -> "🎉"; else -> "•" }
    val color = when (log.type) { "earn" -> Success; "spend" -> Error; else -> OnBackground }

    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 14.sp)
        Spacer(Modifier.width(8.dp))
        Text(log.description, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = OnBackground)
        Text(dateFormat.format(Date(log.timestamp)), style = MaterialTheme.typography.labelSmall, color = TextSub)
    }
}

// --- Task Manager ---
@Composable
private fun TaskManagerScreen(
    tasks: List<TaskEntity>,
    familyMembers: List<com.stickergo.app.data.model.FamilyMemberEntity>,
    badgeDefinitions: List<com.stickergo.app.service.BadgeDefinition>,
    onAdd: (String, String, Int, String, Int, Int, Int, String, String) -> Unit,
    onDelete: (TaskEntity) -> Unit,
    onToggleActive: (TaskEntity) -> Unit,
    onClose: () -> Unit,
    onExport: () -> String,
    onImport: (String) -> Int
) {
    var showAdd by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxSize().background(PageBackground).statusBarsPadding().padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Default.ArrowBack, contentDescription = "返回") }
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(AppIcons.Clipboard, "任务", size = 22.dp)
                Spacer(Modifier.width(6.dp))
                Text("管理任务", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.weight(1f))
            // Export
            IconButton(onClick = {
                val json = onExport()
                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("任务列表", json))
                message = "✅ 已复制 ${tasks.size} 个任务"
            }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.ContentCopy, contentDescription = "导出", modifier = Modifier.size(18.dp), tint = TextSub)
            }
            // Import
            IconButton(onClick = { showImport = true }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Upload, contentDescription = "导入", modifier = Modifier.size(18.dp), tint = TextSub)
            }
            Spacer(Modifier.width(4.dp))
            FilledIconButton(onClick = { showAdd = true }, colors = IconButtonDefaults.filledIconButtonColors(containerColor = BrandPrimary)) {
                Icon(Icons.Default.Add, contentDescription = "添加", tint = Color.White)
            }
        }
        message?.let { msg ->
            Spacer(Modifier.height(4.dp))
            Text(msg, style = MaterialTheme.typography.bodySmall, color = if (msg.contains("✅")) BrandPrimary else Error)
        }
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(tasks, key = { it.id }) { task ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = SurfaceGlass)) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(task.icon, fontSize = 24.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, fontWeight = FontWeight.Medium)
                            val familyName = familyMembers.find { it.id == task.familyMemberId }?.name
                            val badgeIcon = badgeDefinitions.find { it.id == task.badgeTag }?.icon
                            val tags = mutableListOf<String>()
                            if (familyName != null) tags.add("👨‍👩‍👧 $familyName")
                            if (badgeIcon != null) tags.add("$badgeIcon 勋章")
                            if (tags.isNotEmpty()) {
                                Text(tags.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = BrandSecondary)
                            }
                            Text("${task.type} · +${task.magnetReward}🧲", style = MaterialTheme.typography.labelSmall, color = TextSub)
                        }
                        Switch(checked = task.isActive, onCheckedChange = { onToggleActive(task) })
                        IconButton(onClick = { onDelete(task) }) {
                            Icon(Icons.Default.Delete, contentDescription = "删除", tint = Error.copy(0.7f))
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddTaskDialog(
            familyMembers = familyMembers,
            badgeDefinitions = badgeDefinitions,
            onDismiss = { showAdd = false },
            onConfirm = { title, icon, reward, type, limit, target, bonus, badgeTag, familyMemberId ->
                onAdd(title, icon, reward, type, limit, target, bonus, badgeTag, familyMemberId)
                showAdd = false
            }
        )
    }

    if (showImport) {
        ImportJsonDialog(
            title = "导入任务",
            onDismiss = { showImport = false },
            onConfirm = { jsonStr ->
                val count = onImport(jsonStr)
                message = if (count >= 0) "✅ 导入成功！$count 个任务" else "❌ 导入失败"
                showImport = false
            }
        )
    }
}

@Composable
private fun AddTaskDialog(
    familyMembers: List<com.stickergo.app.data.model.FamilyMemberEntity>,
    badgeDefinitions: List<com.stickergo.app.service.BadgeDefinition>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Int, String, Int, Int, Int, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf("⭐") }
    var reward by remember { mutableStateOf("3") }
    var type by remember { mutableStateOf("daily") }
    var dailyLimit by remember { mutableStateOf("1") }
    var targetDays by remember { mutableStateOf("20") }
    var bonusReward by remember { mutableStateOf("15") }
    var selectedBadge by remember { mutableStateOf("") }
    var selectedFamily by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(24.dp)) {
            Column(modifier = Modifier.padding(24.dp).verticalScroll(rememberScrollState())) {
                Text("添加任务", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = type == "daily", onClick = { type = "daily" }, label = { Text("每日") }, shape = RoundedCornerShape(10.dp))
                    FilterChip(selected = type == "monthly", onClick = { type = "monthly" }, label = { Text("月度") }, shape = RoundedCornerShape(10.dp))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = icon, onValueChange = { icon = it }, label = { Text("图标") }, modifier = Modifier.width(80.dp), singleLine = true, shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("名称") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(12.dp))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = reward, onValueChange = { reward = it }, label = { Text("奖励🧲") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = dailyLimit, onValueChange = { dailyLimit = it }, label = { Text("每日次数") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(12.dp))
                }
                if (type == "monthly") {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = targetDays, onValueChange = { targetDays = it }, label = { Text("目标天数") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(12.dp))
                        OutlinedTextField(value = bonusReward, onValueChange = { bonusReward = it }, label = { Text("达成奖励") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(12.dp))
                    }
                }

                // Badge association
                if (badgeDefinitions.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("关联勋章（可选）", style = MaterialTheme.typography.labelMedium, color = TextSub)
                    Spacer(Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedBadge.isEmpty(),
                                onClick = { selectedBadge = "" },
                                label = { Text("无") },
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                        items(badgeDefinitions) { badge ->
                            FilterChip(
                                selected = selectedBadge == badge.id,
                                onClick = { selectedBadge = badge.id },
                                label = { Text("${badge.icon} ${badge.title}") },
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }
                }

                // Family association
                if (familyMembers.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("关联家人（可选）", style = MaterialTheme.typography.labelMedium, color = TextSub)
                    Spacer(Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedFamily.isEmpty(),
                                onClick = { selectedFamily = "" },
                                label = { Text("无") },
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                        items(familyMembers) { member ->
                            FilterChip(
                                selected = selectedFamily == member.id,
                                onClick = { selectedFamily = member.id },
                                label = { Text("${member.icon} ${member.name}") },
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Button(onClick = {
                        onConfirm(title, icon, reward.toIntOrNull() ?: 3, type, dailyLimit.toIntOrNull() ?: 1, targetDays.toIntOrNull() ?: 20, bonusReward.toIntOrNull() ?: 15, selectedBadge, selectedFamily)
                    }, enabled = title.isNotBlank(), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)) { Text("添加") }
                }
            }
        }
    }
}

// --- Reward Manager ---
@Composable
private fun RewardManagerScreen(
    rewards: List<RewardEntity>,
    onAdd: (String, String, Int, String, String) -> Unit,
    onDelete: (RewardEntity) -> Unit,
    onClose: () -> Unit,
    onExport: () -> String,
    onImport: (String) -> Int
) {
    var showAdd by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize().background(PageBackground).statusBarsPadding().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Default.ArrowBack, contentDescription = "返回") }
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(AppIcons.Gift, "奖励", size = 22.dp)
                Spacer(Modifier.width(6.dp))
                Text("管理奖励", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.weight(1f))
            // Export
            IconButton(onClick = {
                val json = onExport()
                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("奖励列表", json))
                message = "✅ 已复制 ${rewards.size} 个奖励"
            }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.ContentCopy, contentDescription = "导出", modifier = Modifier.size(18.dp), tint = TextSub)
            }
            // Import
            IconButton(onClick = { showImport = true }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Upload, contentDescription = "导入", modifier = Modifier.size(18.dp), tint = TextSub)
            }
            Spacer(Modifier.width(4.dp))
            FilledIconButton(onClick = { showAdd = true }, colors = IconButtonDefaults.filledIconButtonColors(containerColor = BrandPrimary)) {
                Icon(Icons.Default.Add, contentDescription = "添加", tint = Color.White)
            }
        }
        message?.let { msg ->
            Spacer(Modifier.height(4.dp))
            Text(msg, style = MaterialTheme.typography.bodySmall, color = if (msg.contains("✅")) BrandPrimary else Error)
        }
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(rewards, key = { it.id }) { reward ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = SurfaceGlass)) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(reward.icon, fontSize = 24.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(reward.title, fontWeight = FontWeight.Medium)
                            val symbol = if (reward.currencyType == "star") "⭐" else "🧲"
                            Text("${reward.cost}$symbol · ${reward.description}", style = MaterialTheme.typography.labelSmall, color = TextSub)
                        }
                        IconButton(onClick = { onDelete(reward) }) {
                            Icon(Icons.Default.Delete, contentDescription = "删除", tint = Error.copy(0.7f))
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddRewardDialog(onDismiss = { showAdd = false }, onConfirm = { title, icon, cost, desc, currency ->
            onAdd(title, icon, cost, desc, currency)
            showAdd = false
        })
    }

    if (showImport) {
        ImportJsonDialog(
            title = "导入奖励",
            onDismiss = { showImport = false },
            onConfirm = { jsonStr ->
                val count = onImport(jsonStr)
                message = if (count >= 0) "✅ 导入成功！$count 个奖励" else "❌ 导入失败"
                showImport = false
            }
        )
    }
}

@Composable
private fun AddRewardDialog(onDismiss: () -> Unit, onConfirm: (String, String, Int, String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf("🎁") }
    var cost by remember { mutableStateOf("10") }
    var desc by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("magnet") }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(24.dp)) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text("添加奖励", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = icon, onValueChange = { icon = it }, label = { Text("图标") }, modifier = Modifier.width(80.dp), singleLine = true, shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("名称") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(12.dp))
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("描述") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(12.dp))
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text("价格") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(12.dp))
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("货币: ", color = TextSub)
                    Spacer(Modifier.width(8.dp))
                    FilterChip(selected = currency == "magnet", onClick = { currency = "magnet" }, label = { Text("🧲磁贴") }, shape = RoundedCornerShape(10.dp))
                    Spacer(Modifier.width(8.dp))
                    FilterChip(selected = currency == "star", onClick = { currency = "star" }, label = { Text("⭐星星") }, shape = RoundedCornerShape(10.dp))
                }
                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Button(onClick = {
                        onConfirm(title, icon, cost.toIntOrNull() ?: 10, desc, currency)
                    }, enabled = title.isNotBlank(), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)) { Text("添加") }
                }
            }
        }
    }
}

// --- Star Manager ---
@Composable
private fun StarManagerScreen(
    magnets: Int,
    stars: Int,
    onAddMagnets: (Int) -> Unit,
    onAddStars: (Int) -> Unit,
    onClose: () -> Unit
) {
    var magnetAmount by remember { mutableStateOf("10") }
    var starAmount by remember { mutableStateOf("1") }

    Column(modifier = Modifier.fillMaxSize().background(PageBackground).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Default.ArrowBack, contentDescription = "返回") }
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(AppIcons.Coin, "货币", size = 22.dp)
                Spacer(Modifier.width(6.dp))
                Text("货币管理", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(20.dp))
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = SurfaceGlass)) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("当前余额", fontWeight = FontWeight.Bold, color = OnBackground)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(AppIcons.Magnet, "磁贴", size = 18.dp)
                        Spacer(Modifier.width(4.dp))
                        Text("$magnets 磁贴", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = BrandPrimary)
                    }
                    Text("⭐ $stars 星星", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = StarPurple)
                }
                Spacer(Modifier.height(20.dp))
                Divider()
                Spacer(Modifier.height(16.dp))
                Text("调整磁贴", fontWeight = FontWeight.Medium, color = OnBackground)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = magnetAmount, onValueChange = { magnetAmount = it }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(12.dp))
                    Button(onClick = { onAddMagnets(magnetAmount.toIntOrNull() ?: 0) }, shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)) { Text("+") }
                    Button(onClick = { onAddMagnets(-(magnetAmount.toIntOrNull() ?: 0)) }, shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Error)) { Text("-") }
                }
                Spacer(Modifier.height(16.dp))
                Text("调整星星", fontWeight = FontWeight.Medium, color = OnBackground)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = starAmount, onValueChange = { starAmount = it }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(12.dp))
                    Button(onClick = { onAddStars(starAmount.toIntOrNull() ?: 0) }, shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = StarPurple)) { Text("+") }
                    Button(onClick = { onAddStars(-(starAmount.toIntOrNull() ?: 0)) }, shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Error)) { Text("-") }
                }
            }
        }
    }
}

// --- Math Gate ---
@Composable
private fun MathGateDialog(question: String, onAnswer: (Int) -> Unit, onDismiss: () -> Unit) {
    var input by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(28.dp)) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AppIcon(AppIcons.Lock, "锁", size = 36.dp)
                Spacer(Modifier.height(12.dp))
                Text("家长验证", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("请计算以下算式:", style = MaterialTheme.typography.bodyMedium, color = TextSub)
                Spacer(Modifier.height(16.dp))
                Text(question, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = BrandPrimary)
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        val newVal = it.trim()
                        val num = newVal.toIntOrNull()
                        if (num != null) {
                            onAnswer(num)
                            onDismiss()
                        } else if (newVal.isEmpty()) {
                            input = ""
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("答案") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        }
    }
}

@Composable
private fun SyncBackupCard(viewModel: ProfileViewModel, state: ProfileUiState) {
    var syncing by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val dateFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Cloud, contentDescription = null, tint = BrandPrimary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text("数据备份", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = OnBackground)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { viewModel.checkRemoteStatus() }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Refresh, contentDescription = "刷新状态", tint = TextSub, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(Modifier.height(12.dp))

            // Show Local vs Remote Status
            val localTimeStr = if (state.prefs.lastSyncTimestamp > 0) dateFormat.format(Date(state.prefs.lastSyncTimestamp)) else "未同步"
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("本地最新状态 :", style = MaterialTheme.typography.bodySmall, color = TextSub)
                Text(localTimeStr, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = OnBackground)
            }
            
            Spacer(Modifier.height(4.dp))
            
            val rStatus = state.remoteSyncStatus
            if (rStatus != null && rStatus.success) {
                val remoteTimeStr = if (rStatus.remoteTimestamp > 0) dateFormat.format(Date(rStatus.remoteTimestamp)) else "无云端数据"
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("云端最新备份 :", style = MaterialTheme.typography.bodySmall, color = TextSub)
                    Text(remoteTimeStr, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = if (rStatus.remoteTimestamp > state.prefs.lastSyncTimestamp) StarPurple else OnBackground)
                }
                if (rStatus.recordsCount > 0) {
                    Spacer(Modifier.height(4.dp))
                    Text("云端包含 ${rStatus.recordsCount} 条数据，${rStatus.photosCount} 张照片", style = MaterialTheme.typography.labelSmall, color = BrandPrimary)
                }
            } else {
                Text("正在连接或无法连接到服务器", style = MaterialTheme.typography.labelSmall, color = TextSub)
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = {
                    syncing = true
                    result = "正在检查云端状态..."
                    scope.launch {
                        val r = viewModel.syncBackupWithCheck()
                        if (r == "conflict") {
                            // Conflict dialog will show, don't display result
                            result = null
                        } else {
                            result = r
                        }
                        syncing = false
                    }
                },
                enabled = !syncing,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
            ) {
                if (syncing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("请稍后...")
                } else {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("开始同步")
                }
            }

            // Show server URL hint
            if (rStatus == null || !rStatus.success) {
                Spacer(Modifier.height(4.dp))
                Text("⚠️ 无法连接到服务器，请确保手机和电脑在同一局域网", style = MaterialTheme.typography.labelSmall, color = Error)
            }

            result?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = if (it.contains("成功") || it.contains("更新")) BrandPrimary else Error)
            }
        }
    }

    if (state.showSyncConflictDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissSyncConflict() },
            title = { Text("发现未拉取的云端数据") },
            text = { Text("云端有别人或您之前备份的最新数据，我们要怎么处理？\n\n- 从云端恢复：下载并找回云端的所有记录。\n- 强制导出覆盖：忽略云端，使用这台设备的当前数据覆盖云端。") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.dismissSyncConflict()
                        syncing = true
                        result = "正在从云端恢复..."
                        scope.launch {
                            val r = viewModel.pullBackup()
                            result = r
                            syncing = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
                ) {
                    Text("从云端恢复")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        viewModel.dismissSyncConflict()
                        syncing = true
                        result = "正在覆盖云端..."
                        scope.launch {
                            val r = viewModel.syncBackup()
                            result = r
                            syncing = false
                        }
                    }
                ) {
                    Text("强制导出", color = Error)
                }
            }
        )
    }
}
