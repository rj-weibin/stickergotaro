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
import com.airbnb.lottie.compose.*
import com.stickergo.app.ui.components.AppIcon
import com.stickergo.app.ui.components.AppIcons
import com.stickergo.app.ui.components.MascotOverlay
import com.stickergo.app.ui.components.MascotInline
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
        val allTasks = state.tasks + state.monthlyTasks
        val grouped = remember(allTasks, state.familyMembers) {
            buildPersonGroups(allTasks, state.familyMembers)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Balance bar
            item {
                BalanceBar(
                    magnets = state.prefs.magnets,
                    starTokens = state.prefs.starTokens,
                    streak = state.prefs.streak
                )
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }

            // Mood converter + Gacha entry side by side
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Mood converter — compact card
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp)
                            .clickable { viewModel.toggleMoodDialog(true) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("🌈", fontSize = 22.sp)
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("心情转换", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = OnBackground)
                            }
                        }
                    }

                    // Gacha entry — compact card with wiggle animation
                    Box(modifier = Modifier.weight(1f)) {
                        GachaMiniCard(
                        incompleteCount = 30, // pool has 30 tasks
                        onClick = {
                            viewModel.startGacha()
                            scope.launch {
                                delay(1800)
                                viewModel.finishGacha()
                            }
                        }
                    )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }

            // 人物任务 heading
            item {
                Text(
                    "👨‍👩‍👧 人物任务",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = OnBackground
                )
                Spacer(Modifier.height(12.dp))
            }

            // Person task groups
            if (grouped.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 60.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("🥳", fontSize = 48.sp)
                        Spacer(Modifier.height(12.dp))
                        Text("还没有任务", fontWeight = FontWeight.Bold, color = TextSub)
                        Text("去家长页添加任务吧", style = MaterialTheme.typography.bodySmall, color = TextSub)
                    }
                }
            } else {
                items(grouped) { group ->
                    PersonTaskGroup(
                        group = group,
                        badgeDefinitions = state.badgeDefinitions,
                        onComplete = { viewModel.completeTask(it) },
                        onUndo = { viewModel.undoTask(it) }
                    )
                    Spacer(Modifier.height(14.dp))
                }
            }

            // Bottom safe area
            item { Spacer(Modifier.height(80.dp)) }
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
                        viewModel.finishGacha()
                    }
                },
                onClaim = { viewModel.claimGachaTask() },
                onRetry = {
                    viewModel.startGacha()
                    scope.launch {
                        delay(1800)
                        viewModel.finishGacha()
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

    val xiaoman = familyMembers.find { it.name == "小满" }

    // Build groups for non-小满 family members
    familyMembers.filter { it.name != "小满" }.forEach { member ->
        val memberTasks = tasks.filter { it.familyMemberId == member.id }
        if (memberTasks.isNotEmpty()) {
            groups.add(
                PersonGroup(
                    familyMember = member,
                    tasks = memberTasks.distinctBy { it.title },
                    label = "${member.icon} ${member.name} · ${member.mbtiType}",
                    icon = member.icon
                )
            )
            assignedTaskIds.addAll(memberTasks.map { it.id })
        }
    }

    // 小满's tasks = explicitly assigned + unassigned
    val xiaomanTasks = tasks.filter {
        (xiaoman != null && it.familyMemberId == xiaoman.id) || it.id !in assignedTaskIds && it.familyMemberId.isBlank()
    }.distinctBy { it.title }

    // Collect unassigned tasks that are NOT 小满's
    val unassignedTasks = tasks.filter { it.id !in assignedTaskIds && it.familyMemberId != xiaoman?.id }
    val mergedXiaomanTasks = (xiaomanTasks + unassignedTasks).distinctBy { it.title }

    if (mergedXiaomanTasks.isNotEmpty()) {
        groups.add(0, PersonGroup(
            familyMember = xiaoman,
            tasks = mergedXiaomanTasks,
            label = if (xiaoman != null) "${xiaoman.icon} 小满 · ${xiaoman.mbtiType}" else "🧒 小满",
            icon = xiaoman?.icon ?: "🧒"
        ))
    }

    return groups
}

// === Compact gacha entry card (for side-by-side with mood) ===
@Composable
private fun GachaMiniCard(incompleteCount: Int, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGlass)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MascotInline(
                animType = MascotAnimType.SMOOTHYMON_TYPING,
                modifier = Modifier.size(40.dp),
                autoPlay = true,
                iterations = LottieConstants.IterateForever,
                size = 40
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("扭蛋抽抽", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = OnBackground)
                Text("${incompleteCount}个待办", style = MaterialTheme.typography.labelSmall, color = TextSub)
            }
        }
    }
}

// === Gacha trigger card (full size, for old layout — kept for reference) ===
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
                // ── Lottie monster sprite replaces static emoji circle ──
                Box(
                    modifier = Modifier.size(56.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .background(
                                    brush = Brush.linearGradient(listOf(Color(0xFFD1D5DB), Color(0xFFE5E7EB))),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            AppIcon(AppIcons.Check, "已完成", size = 26.dp)
                        }
                    } else {
                        MascotInline(
                            animType = MascotAnimType.SMOOTHYMON_TYPING,
                            modifier = Modifier.size(52.dp),
                            autoPlay = true,
                            iterations = LottieConstants.IterateForever,
                            size = 52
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
