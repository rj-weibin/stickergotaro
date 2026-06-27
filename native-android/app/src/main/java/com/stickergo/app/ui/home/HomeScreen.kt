package com.stickergo.app.ui.home

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Undo
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.stickergo.app.data.model.TaskEntity
import com.stickergo.app.ui.components.AppIcon
import com.stickergo.app.ui.components.AppIcons
import com.stickergo.app.ui.components.MascotOverlay
import com.stickergo.app.ui.components.MascotAnimType
import com.stickergo.app.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(viewModel: HomeViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Balance bar
            BalanceBar(
                magnets = state.prefs.magnets,
                starTokens = state.prefs.starTokens,
                streak = state.prefs.streak
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Mood converter entry
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.toggleMoodDialog(true) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🌈", fontSize = 24.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("心情转换器", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("把坏心情变成好心情，赢取磁贴", style = MaterialTheme.typography.bodySmall, color = TextSub)
                    }
                    Text("去转换 >", style = MaterialTheme.typography.labelMedium, color = BrandPrimary, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // === Tab Bar:  pill style with centered text ===
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                shape = RoundedCornerShape(18.dp),
                color = Color.White.copy(alpha = 0.6f),
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        Pair("👨‍👩‍👧", "人物任务"),
                        Pair("🎰", "扭蛋")
                    ).forEachIndexed { index, (emoji, label) ->
                        val selected = state.selectedTab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) BrandPrimary else Color.Transparent)
                                .clickable { viewModel.setTab(index) }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(emoji, fontSize = 16.sp)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else TextSub
                                )
                            }
                        }
                    }
                }
            }

            if (state.selectedTab == 0) {
                // 人物任务 Tab — 分组展示
                val grouped = remember(state.tasks, state.familyMembers) {
                    buildPersonGroups(state.tasks, state.familyMembers)
                }
                if (grouped.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("🥳", fontSize = 48.sp)
                        Spacer(Modifier.height(12.dp))
                        Text("还没有任务", fontWeight = FontWeight.Bold, color = TextSub)
                        Text("去家长页添加任务吧", style = MaterialTheme.typography.bodySmall, color = TextSub)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(grouped) { group ->
                            PersonTaskGroup(
                                group = group,
                                badgeDefinitions = state.badgeDefinitions,
                                onComplete = { viewModel.completeTask(it) },
                                onUndo = { viewModel.undoTask(it) }
                            )
                        }
                    }
                }
            } else {
                // 扭蛋 Tab — vertically centered card
                val incompleteCount = state.tasks.count { it.completedCount < it.dailyLimit }
                if (state.monthlyTasks.isEmpty()) {
                    // No monthly tasks: center the gacha card
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        GachaTriggerCard(incompleteCount = incompleteCount) {
                            val randomTask = viewModel.getRandomTask()
                            if (randomTask != null) {
                                viewModel.startGacha()
                                scope.launch {
                                    delay(1800)
                                    viewModel.finishGacha(randomTask)
                                }
                            }
                        }
                    }
                } else {
                    // With monthly tasks: scrollable, card at top
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        item {
                            GachaTriggerCard(incompleteCount = incompleteCount) {
                                val randomTask = viewModel.getRandomTask()
                                if (randomTask != null) {
                                    viewModel.startGacha()
                                    scope.launch {
                                        delay(1800)
                                        viewModel.finishGacha(randomTask)
                                    }
                                }
                            }
                        }
                        item {
                            Spacer(Modifier.height(24.dp))
                            Text(
                                "🏆 恒心榜单",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = OnBackground,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        items(state.monthlyTasks, key = { it.id }) { task ->
                            MonthlyTaskCard(
                                task = task,
                                familyMembers = state.familyMembers,
                                badgeDefinitions = state.badgeDefinitions,
                                onClick = { viewModel.completeTask(task) }
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }
        }

        // Home Run overlay
        if (state.showHomeRunAnimation) {
            HomeRunOverlay(onDismiss = { viewModel.dismissHomeRunAnimation() })
        }

        // Tap burst Lottie overlay
        if (state.showTapBurst) {
            MascotOverlay(
                animType = MascotAnimType.TAP_BURST,
                label = "太棒了！",
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.3f)),
                onDismiss = { viewModel.dismissTapBurst() }
            )
        }

        // Gacha overlay
        if (state.showGacha) {
            GachaOverlay(
                resultTask = state.gachaResultTask,
                spinning = state.gachaSpinning,
                onSpin = {
                    viewModel.startGacha()
                    scope.launch {
                        delay(1800)
                        val randomTask = viewModel.getRandomTask()
                        viewModel.finishGacha(randomTask)
                    }
                },
                onClaim = { viewModel.claimGachaTask(it) },
                onRetry = {
                    viewModel.startGacha()
                    scope.launch {
                        delay(1800)
                        val randomTask = viewModel.getRandomTask()
                        viewModel.finishGacha(randomTask)
                    }
                },
                onDismiss = { viewModel.dismissGacha() }
            )
        }

        if (state.showMoodDialog) {
            MoodDialog(
                onDismiss = { viewModel.toggleMoodDialog(false) },
                onSuccess = { mood ->
                    viewModel.convertMood(mood)
                }
            )
        }
    }
}

// === Helper: build person groups ===
private fun buildPersonGroups(
    tasks: List<TaskEntity>,
    familyMembers: List<com.stickergo.app.data.model.FamilyMemberEntity>
): List<PersonGroup> {
    val groups = mutableListOf<PersonGroup>()
    val assignedTaskIds = mutableSetOf<String>()

    familyMembers.forEach { member ->
        val memberTasks = tasks.filter { it.familyMemberId == member.id }
        if (memberTasks.isNotEmpty()) {
            groups.add(
                PersonGroup(
                    familyMember = member,
                    tasks = memberTasks,
                    label = "${member.icon} ${member.name} · ${member.mbtiType}",
                    icon = member.icon
                )
            )
            assignedTaskIds.addAll(memberTasks.map { it.id })
        }
    }

    val unassignedTasks = tasks.filter { it.id !in assignedTaskIds }
    if (unassignedTasks.isNotEmpty()) {
        val xiaoman = familyMembers.find { it.name == "小满" }
        groups.add(
            PersonGroup(
                familyMember = xiaoman,
                tasks = unassignedTasks,
                label = if (xiaoman != null) "${xiaoman.icon} 小满 · ${xiaoman.mbtiType}" else "🧒 小满",
                icon = xiaoman?.icon ?: "🧒"
            )
        )
    }

    return groups
}

// === Gacha trigger card ===
@Composable
private fun GachaTriggerCard(incompleteCount: Int, onStart: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onStart),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGlass)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("🎰", fontSize = 56.sp)
            Spacer(Modifier.height(12.dp))
            Text(
                "随机扭蛋挑战",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = OnBackground
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "还有 ${incompleteCount} 个任务未完成\n交给命运决定今天做什么吧！",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSub,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onStart,
                colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                shape = RoundedCornerShape(14.dp)
            ) { Text("🔮 抽取任务") }
        }
    }
}

@Composable
private fun BalanceBar(magnets: Int, starTokens: Int, streak: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGlass),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Magnets with background
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(Color.White, shape = RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                AppIcon(AppIcons.Magnet, "磁贴", size = 18.dp)
                Spacer(Modifier.width(4.dp))
                Text("$magnets", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = OnBackground)
            }
            Spacer(Modifier.width(10.dp))
            // Stars
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(Color.White, shape = RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                AppIcon(AppIcons.Star, "星星", size = 18.dp)
                Spacer(Modifier.width(4.dp))
                Text("$starTokens", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = OnBackground)
            }
            // Streak
            if (streak > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(Color.White, shape = RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    AppIcon(AppIcons.Fire, "连续", size = 18.dp)
                    Spacer(Modifier.width(4.dp))
                    Text("${streak}天", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = OnBackground)
                }
            }
        }
    }
}

@Composable
private fun TaskCard(
    task: TaskEntity,
    familyMembers: List<com.stickergo.app.data.model.FamilyMemberEntity>,
    badgeDefinitions: List<com.stickergo.app.service.BadgeDefinition>,
    onClick: () -> Unit,
    onUndo: () -> Unit
) {
    val isCompleted = task.completedCount >= task.dailyLimit
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
        label = "press"
    )

    val bgGradient = if (isCompleted) {
        Brush.linearGradient(listOf(Color(0xFFE5E7EB), Color(0xFFF1F5F9)))
    } else {
        Brush.linearGradient(listOf(Color.White, Color.White))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .shadow(4.dp, RoundedCornerShape(20.dp), spotColor = Color(0x20000000))
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = !isCompleted,
                onClick = onClick
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(modifier = Modifier.background(bgGradient)) {
            if (isCompleted) {
                IconButton(
                    onClick = onUndo,
                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(28.dp)
                ) {
                    Icon(Icons.Default.Undo, contentDescription = "撤销", modifier = Modifier.size(16.dp), tint = TextSub)
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(
                            brush = if (isCompleted) Brush.linearGradient(listOf(Color(0xFFD1D5DB), Color(0xFFE5E7EB)))
                            else Brush.linearGradient(listOf(Color(0xFFE0E7FF), Color(0xFFF3E8FF))),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        AppIcon(AppIcons.Check, "已完成", size = 26.dp)
                    } else {
                        Text(
                            text = task.icon,
                            fontSize = 26.sp,
                            color = Color.Unspecified
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    color = if (isCompleted) TextSub else OnBackground
                )
                // Family + Badge tags
                val familyName = familyMembers.find { it.id == task.familyMemberId }
                val badgeIcon = badgeDefinitions.find { it.id == task.badgeTag }
                if (familyName != null || badgeIcon != null) {
                    Spacer(Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (familyName != null) {
                            Text("${familyName.icon}${familyName.name}", style = MaterialTheme.typography.labelSmall, color = BrandSecondary, fontSize = 9.sp)
                        }
                        if (badgeIcon != null) {
                            Text("${badgeIcon.icon}", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                if (isCompleted) {
                    Text("已完成", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium, color = TextSub)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("+${task.magnetReward} ", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium, color = MagnetGold)
                        AppIcon(AppIcons.Magnet, null, size = 14.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyTaskCard(
    task: TaskEntity,
    familyMembers: List<com.stickergo.app.data.model.FamilyMemberEntity>,
    badgeDefinitions: List<com.stickergo.app.service.BadgeDefinition>,
    onClick: () -> Unit
) {
    val progress = task.monthlyProgress.toFloat() / task.targetDays.coerceAtLeast(1)
    val isCompleted = task.monthlyProgress >= task.targetDays
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
        label = "press"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = !isCompleted,
                onClick = onClick
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCompleted) Color(0xFFDCFCE7) else SurfaceGlass
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(BgYellow, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(task.icon, fontSize = 20.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(task.title, fontWeight = FontWeight.SemiBold, color = OnBackground)
                    // Family + Badge tags
                    val familyName = familyMembers.find { it.id == task.familyMemberId }
                    val badgeIcon = badgeDefinitions.find { it.id == task.badgeTag }
                    if (familyName != null || badgeIcon != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (familyName != null) {
                                Text("${familyName.icon}${familyName.name}", style = MaterialTheme.typography.labelSmall, color = BrandSecondary, fontSize = 9.sp)
                            }
                            if (badgeIcon != null) {
                                Text("${badgeIcon.icon}", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp)
                            }
                        }
                    }
                    Text(
                        "${task.monthlyProgress}/${task.targetDays}天",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSub
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("+${task.magnetReward}", color = MagnetGold, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                    AppIcon(AppIcons.Magnet, null, size = 14.dp)
                }
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (isCompleted) Success else BrandPrimary,
                trackColor = Color(0xFFE2E8F0)
            )
        }
    }
}

@Composable
private fun HomeRunOverlay(onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(40.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AppIcon(AppIcons.Diamond, "钻石", size = 64.dp)
                Spacer(Modifier.height(16.dp))
                Text("全垒打！", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = BrandPrimary)
                Spacer(Modifier.height(8.dp))
                Text("所有日常任务完成！太棒了！", style = MaterialTheme.typography.bodyMedium, color = TextSub)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("+5 ", style = MaterialTheme.typography.labelLarge, color = MagnetGold, fontWeight = FontWeight.Bold)
                    AppIcon(AppIcons.Magnet, null, size = 16.dp)
                    Text(" 奖励", style = MaterialTheme.typography.labelLarge, color = MagnetGold, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
