# 首页重构：人物归集任务 + 随机扭蛋任务 — Implementation Plan

> **For Claude:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** 重构首页 UI，将任务按家人角色分组展示（带顺滑展开动画），并新增随机扭蛋抽取任务功能（带扭蛋机动效）。

**Architecture:** 
- 首页新增"人物任务"和"🎰 扭蛋"两个 Tab
- 人物任务 Tab：按家庭角色分组展示任务，点击人物卡片展开/收起任务列表，使用 AnimatedVisibility 实现弹性展开动画，配合 Lottie 过渡动效
- 扭蛋 Tab：点击触发随机抽取，展示扭蛋机风格的旋转/摇晃/开蛋动画，结果弹出任务卡片
- HomeViewModel 新增分组逻辑和随机抽取逻辑

**Tech Stack:** Kotlin Compose + Lottie Compose + Coroutine + Room

---

## 资源准备

需要从 lottiefiles.com 寻找两个免费动画：

| 文件名 | 用途 | 搜索关键词 | 时长 | 建议大小 |
|--------|------|-----------|------|---------|
| `gacha_machine.json` | 扭蛋机抽取动画 | `gacha capsule machine toy` | 2-3s | <150KB |
| `expand_open.json` | 人物分组展开动画 | `open expand reveal cute` | 1s | <50KB |

> **备选方案**：如果找不到合适的 Lottie，扭蛋动画用 Compose Animation（旋转圆盘 + 弹跳球）替代；展开用 AnimatedVisibility 原生效果。

---

## 文件变更清单

| 操作 | 文件 | 说明 |
|------|------|------|
| 新建 | `native-android/.../ui/home/GachaOverlay.kt` | 扭蛋机弹窗组件 |
| 新建 | `native-android/.../ui/home/PersonTaskGroup.kt` | 人物任务分组卡片 |
| 修改 | `native-android/.../ui/home/HomeScreen.kt` | 重构 Tab 结构 |
| 修改 | `native-android/.../ui/home/HomeViewModel.kt` | 新增分组+随机逻辑 |
| 修改 | `native-android/.../ui/components/MascotOverlay.kt` | 新增 GACHA_MACHINE 动画类型 |
| 新增 | `native-android/.../res/raw/gacha_machine.json` | 扭蛋机 Lottie 动画 |
| 新增 | `native-android/.../res/raw/expand_open.json` | 展开 Lottie 动画 |

---

### Task 1: 添加新 Lottie 动画类型到 MascotOverlay

**Files:**
- Modify: `native-android/app/src/main/java/com/stickergo/app/ui/components/MascotOverlay.kt:139-144`

**Step 1: 扩展 MascotAnimType 枚举**

```kotlin
enum class MascotAnimType {
    TAP_BURST,
    SMOOTHYMON_TYPING,
    CUTE_BABY_GIRL,
    GAMING_CONSOLE,
    GACHA_MACHINE     // 扭蛋机
}
```

**Step 2: 添加动画资源映射**

在 `MascotOverlay` 和 `MascotInline` 的 `LottieCompositionSpec.RawRes` when 块中添加：
```kotlin
MascotAnimType.GACHA_MACHINE -> com.stickergo.app.R.raw.gacha_machine
```

**Step 3: 添加动画尺寸**

在 `Modifier.size` when 块中添加：
```kotlin
MascotAnimType.GACHA_MACHINE -> 280.dp
```

**Step 4: 编译验证**

```bash
cd native-android && ./gradlew assembleDebug
```

---

### Task 2: 扩展 HomeUiState + HomeViewModel

**Files:**
- Modify: `native-android/app/src/main/java/com/stickergo/app/ui/home/HomeViewModel.kt`

**Step 1: 新增 HomeUiState 字段**

```kotlin
data class HomeUiState(
    val tasks: List<TaskEntity> = emptyList(),
    val monthlyTasks: List<TaskEntity> = emptyList(),
    val prefs: UserPrefs = UserPrefs(),
    val familyMembers: List<FamilyMemberEntity> = emptyList(),
    val badgeDefinitions: List<BadgeDefinition> = emptyList(),
    val isHomeRun: Boolean = false,
    val showHomeRunAnimation: Boolean = false,
    val showMoodDialog: Boolean = false,
    val showTapBurst: Boolean = false,
    // 新增
    val selectedTab: Int = 0,           // 0=人物任务, 1=扭蛋
    val showGacha: Boolean = false,     // 扭蛋机弹窗
    val gachaResultTask: TaskEntity? = null,  // 扭蛋抽到的任务
    val gachaSpinning: Boolean = false  // 扭蛋转动中
)
```

**Step 2: 新增方法 — setTab / startGacha / dismissGacha**

```kotlin
fun setTab(index: Int) {
    _uiState.update { it.copy(selectedTab = index) }
}

fun startGacha() {
    _uiState.update { it.copy(showGacha = true, gachaSpinning = true, gachaResultTask = null) }
}

fun finishGacha(task: TaskEntity?) {
    _uiState.update { it.copy(gachaSpinning = false, gachaResultTask = task) }
}

fun dismissGacha() {
    _uiState.update { it.copy(showGacha = false, gachaResultTask = null, gachaSpinning = false) }
}

fun claimGachaTask(task: TaskEntity) {
    // 将扭蛋任务激活到首页
    viewModelScope.launch {
        taskDao.upsert(task.copy(isActive = true))
        dismissGacha()
    }
}
```

**Step 3: 新增方法 — getRandomTask**

```kotlin
fun getRandomTask(): TaskEntity? {
    val allTasks = _uiState.value.tasks + _uiState.value.monthlyTasks
    val incompleteTasks = allTasks.filter { 
        if (it.type == "daily") it.completedCount < it.dailyLimit 
        else it.monthlyProgress < it.targetDays 
    }
    if (incompleteTasks.isEmpty()) return null
    return incompleteTasks.random()
}
```

**Step 4: 编译验证**

```bash
cd native-android && ./gradlew assembleDebug
```

---

### Task 3: 创建 PersonTaskGroup 人物分组组件

**Files:**
- Create: `native-android/app/src/main/java/com/stickergo/app/ui/home/PersonTaskGroup.kt`

**Step 1: 创建 PersonTaskGroup 可组合函数**

```kotlin
package com.stickergo.app.ui.home

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stickergo.app.data.model.FamilyMemberEntity
import com.stickergo.app.data.model.TaskEntity
import com.stickergo.app.ui.components.MascotInline
import com.stickergo.app.ui.components.MascotAnimType
import com.stickergo.app.ui.theme.*

data class PersonGroup(
    val familyMember: FamilyMemberEntity?,
    val tasks: List<TaskEntity>,
    val label: String,
    val icon: String
)

@Composable
fun PersonTaskGroup(
    group: PersonGroup,
    badgeDefinitions: List<com.stickergo.app.service.BadgeDefinition>,
    onComplete: (TaskEntity) -> Unit,
    onUndo: (TaskEntity) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val completedCount = group.tasks.count { 
        if (it.type == "daily") it.completedCount >= it.dailyLimit 
        else it.monthlyProgress >= it.targetDays 
    }
    val progress = if (group.tasks.isNotEmpty()) completedCount.toFloat() / group.tasks.size else 0f

    Card(
        modifier = Modifier.fillMaxWidth().animateContentSize(
            animationSpec = spring(dampingRatio = 0.7f, stiffness = 300f)
        ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            // Header — click to expand/collapse
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Avatar
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(BgPurple.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(group.icon, fontSize = 24.sp)
                }
                Spacer(Modifier.width(12.dp))
                // Name + task count
                Column(modifier = Modifier.weight(1f)) {
                    Text(group.label, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = OnBackground)
                    Text(
                        "${completedCount}/${group.tasks.size} 完成",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSub
                    )
                }
                // Progress ring
                Text(
                    "${(progress * 100).toInt()}%",
                    color = if (progress >= 1f) BrandPrimary else TextSub,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = if (expanded) Icons.Default.Check else Icons.Default.Check,
                    contentDescription = null,
                    tint = if (expanded) BrandPrimary else TextSub
                )
            }

            // Task list — animated expand
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = spring(dampingRatio = 0.7f, stiffness = 300f)) + fadeIn(),
                exit = shrinkVertically(animationSpec = spring(dampingRatio = 0.7f, stiffness = 300f)) + fadeOut()
            ) {
                Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                    group.tasks.forEach { task ->
                        MiniTaskRow(
                            task = task,
                            badgeDefinitions = badgeDefinitions,
                            onComplete = onComplete,
                            onUndo = onUndo
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniTaskRow(
    task: TaskEntity,
    badgeDefinitions: List<com.stickergo.app.service.BadgeDefinition>,
    onComplete: (TaskEntity) -> Unit,
    onUndo: (TaskEntity) -> Unit
) {
    val isCompleted = task.type == "daily" && task.completedCount >= task.dailyLimit ||
                      task.type == "monthly" && task.monthlyProgress >= task.targetDays
    val badgeIcon = badgeDefinitions.find { it.id == task.badgeTag }?.icon

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (!isCompleted) onComplete(task) }
            .padding(vertical = 8.dp)
            .background(Color(0xFFF8FAFC), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Undo button for completed tasks
        if (isCompleted) {
            IconButton(onClick = { onUndo(task) }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Check, contentDescription = "撤销", modifier = Modifier.size(16.dp), tint = Success)
            }
        } else {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(BgPurple.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Text(task.icon, fontSize = 16.sp)
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                task.title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = if (isCompleted) TextSub else OnBackground
            )
            if (task.type == "monthly") {
                Text(
                    "${task.monthlyProgress}/${task.targetDays}天",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSub
                )
            }
        }
        if (badgeIcon != null) {
            Text(badgeIcon, fontSize = 14.sp)
        }
        if (!isCompleted) {
            Text(
                "+${task.magnetReward}🧲",
                style = MaterialTheme.typography.labelSmall,
                color = MagnetGold,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
```

**Step 2: 编译验证**

```bash
cd native-android && ./gradlew assembleDebug
```

---

### Task 4: 创建 GachaOverlay 扭蛋机弹窗

**Files:**
- Create: `native-android/app/src/main/java/com/stickergo/app/ui/home/GachaOverlay.kt`

**Step 1: 创建 GachaOverlay 可组合函数**

```kotlin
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
    onClaim: (TaskEntity) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    // Display text cycling animation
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
                .fillMaxWidth(0.85f)
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("🎰 随机挑战", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("把命运交给扭蛋机！", style = MaterialTheme.typography.bodyMedium, color = TextSub)

                Spacer(Modifier.height(24.dp))

                // Gacha animation area
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (spinning) BgPurple.copy(alpha = 0.1f) else Color(0xFFF8FAFC)),
                    contentAlignment = Alignment.Center
                ) {
                    if (spinning) {
                        // Spinning animation
                        val infiniteTransition = rememberInfiniteTransition(label = "spin")
                        val rotation by infiniteTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(600, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "rotation"
                        )
                        Text(
                            text = displayTexts[displayIndex],
                            fontSize = 64.sp,
                            modifier = Modifier.offset(
                                x = (10 * kotlin.math.sin(rotation * 0.05f)).dp,
                                y = (5 * kotlin.math.cos(rotation * 0.07f)).dp
                            )
                        )
                    } else if (resultTask != null) {
                        // Show result
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🎉", fontSize = 48.sp)
                            Spacer(Modifier.height(8.dp))
                            Text("抽到了！", fontWeight = FontWeight.Bold, color = BrandPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text(resultTask.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(resultTask.icon, fontSize = 40.sp)
                            Text("+${resultTask.magnetReward} 🧲", style = MaterialTheme.typography.labelMedium, color = MagnetGold)
                        }
                    } else {
                        Text("👆 点击下方按钮抽取", style = MaterialTheme.typography.bodySmall, color = TextSub, textAlign = TextAlign.Center)
                    }
                }

                Spacer(Modifier.height(24.dp))

                if (resultTask != null && !spinning) {
                    // Claim & retry
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = onRetry) { Text("再抽一次") }
                        Button(
                            onClick = { onClaim(resultTask) },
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
                                // Simulate spin delay
                                delay(1800)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("🔮 开始抽取", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                } else {
                    CircularProgressIndicator(color = BrandPrimary)
                    Text("正在抽取中...", style = MaterialTheme.typography.bodySmall, color = TextSub)
                }

                if (!spinning) {
                    Spacer(Modifier.height(16.dp))
                    TextButton(onClick = onDismiss) { Text("关闭") }
                }
            }
        }
    }
}
```

**Step 2: 编译验证**

```bash
cd native-android && ./gradlew assembleDebug
```

---

### Task 5: 重构 HomeScreen 主布局

**Files:**
- Modify: `native-android/app/src/main/java/com/stickergo/app/ui/home/HomeScreen.kt`

**Step 1: 新增 import**

```kotlin
import com.stickergo.app.data.model.FamilyMemberEntity
import androidx.compose.animation.*
import androidx.compose.animation.core.*
```

**Step 2: 替换 Tab 行 (lines 87-130) 为新的人物/扭蛋 Tab**

删除旧的 `selectedTab` 和 Tab Row(⚡今日挑战/🏆恒心榜单)，替换为：

```kotlin
var selectedTab by remember { mutableStateOf(0) }

// Tabs: 人物任务 | 扭蛋
Row(
    modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 16.dp),
    horizontalArrangement = Arrangement.Center
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { viewModel.setTab(0) }
            )
            .weight(1f)
    ) {
        Text("👨‍👩‍👧", fontSize = 18.sp)
        Spacer(Modifier.width(6.dp))
        Text(
            "人物任务",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = if (selectedTab == 0) OnBackground else TextSub
        )
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { viewModel.setTab(1) }
            )
            .weight(1f)
    ) {
        Text("🎰", fontSize = 18.sp)
        Spacer(Modifier.width(6.dp))
        Text(
            "扭蛋",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = if (selectedTab == 1) OnBackground else TextSub
        )
    }
}
```

**Step 3: 替换 task grid (lines 132-149) 为 PersonTaskGroup 列表**

```kotlin
if (selectedTab == 0) {
    // 人物任务 Tab — 按家人分组
    // 构建分组
    val grouped = remember(state.tasks, state.familyMembers) {
        buildPersonGroups(state.tasks, state.familyMembers)
    }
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
} else {
    // 扭蛋 Tab
    GachaTriggerCard(
        incompleteCount = state.tasks.count { it.completedCount < it.dailyLimit },
        onStart = {
            val randomTask = viewModel.getRandomTask()
            if (randomTask != null) {
                viewModel.startGacha()
                // After animation delay, show result
                scope.launch {
                    delay(1800)
                    viewModel.finishGacha(randomTask)
                }
            }
        }
    )
}
```

**Step 4: 添加 GachaOverlay 弹窗**

在 `HomeRunOverlay` 和 `MoodDialog` 附近添加：

```kotlin
// Gacha overlay
if (state.showGacha) {
    GachaOverlay(
        resultTask = state.gachaResultTask,
        spinning = state.gachaSpinning,
        onSpin = { viewModel.startGacha() },
        onClaim = { viewModel.claimGachaTask(it) },
        onRetry = {
            val randomTask = viewModel.getRandomTask()
            if (randomTask != null) viewModel.startGacha() else viewModel.dismissGacha()
        },
        onDismiss = { viewModel.dismissGacha() }
    )
}
```

**Step 5: 添加 group 构建辅助函数**

```kotlin
data class PersonGroup(
    val familyMember: FamilyMemberEntity?,
    val tasks: List<TaskEntity>,
    val label: String,
    val icon: String
)

private fun buildPersonGroups(
    tasks: List<TaskEntity>,
    familyMembers: List<FamilyMemberEntity>
): List<PersonGroup> {
    val groups = mutableListOf<PersonGroup>()
    val assignedTaskIds = mutableSetOf<String>()

    // Build groups for each family member that has tasks
    familyMembers.forEach { member ->
        val memberTasks = tasks.filter { it.familyMemberId == member.id }
        if (memberTasks.isNotEmpty()) {
            groups.add(PersonGroup(
                familyMember = member,
                tasks = memberTasks,
                label = "${member.icon} ${member.name} · ${member.mbtiType}",
                icon = member.icon
            ))
            assignedTaskIds.addAll(memberTasks.map { it.id })
        }
    }

    // Unassigned tasks → "小满自己的任务"
    val unassignedTasks = tasks.filter { it.id !in assignedTaskIds }
    if (unassignedTasks.isNotEmpty()) {
        // Find 小满 in family members, or use a default
        val xiaoman = familyMembers.find { it.name == "小满" }
        groups.add(PersonGroup(
            familyMember = xiaoman,
            tasks = unassignedTasks,
            label = if (xiaoman != null) "${xiaoman.icon} 小满 · ${xiaoman.mbtiType}" else "🧒 小满",
            icon = xiaoman?.icon ?: "🧒"
        ))
    }

    return groups
}
```

**Step 6: 编译验证**

```bash
cd native-android && ./gradlew assembleDebug
```

---

### Task 6: GachaTriggerCard 空白状态组件

**Files:**
- Create: 追加到 `HomeScreen.kt` 末尾

```kotlin
@Composable
private fun GachaTriggerCard(
    incompleteCount: Int,
    onStart: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onStart),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceGlass)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("🎰", fontSize = 56.sp)
                Spacer(Modifier.height(12.dp))
                Text("随机扭蛋挑战", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = OnBackground)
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

        Spacer(Modifier.height(24.dp))

        // Monthly tasks section
        Text(
            "🏆 恒心榜单",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = OnBackground,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
    }
}
```

---

### Task 7: 端到端集成测试 + 编译

**Files:**
- 全部

**Step 1: 完整编译**

```bash
cd native-android && ./gradlew assembleDebug
```

**Step 2: 安装到手机测试**

```bash
adb install -r native-android/app/build/outputs/apk/debug/app-debug.apk
```

**Step 3: 测试清单**

- [ ] 首页显示"人物任务"和"🎰 扭蛋"两个 Tab
- [ ] 点击人物卡片可以展开/收起任务列表，动画顺滑
- [ ] 展开后的任务行显示任务图标、名称、进度、奖励
- [ ] 点击任务行可以完成/撤销
- [ ] 未分配家人的任务归到"小满"分组
- [ ] 切换到扭蛋 Tab 看到扭蛋触发卡片
- [ ] 点击"抽取任务"打开扭蛋机弹窗
- [ ] 扭蛋旋转动画播放
- [ ] 结果展示任务名称和图标
- [ ] "加入任务"按钮将任务添加到首页并关闭弹窗
- [ ] "再抽一次"重新抽取
- [ ] 完成/撤销任务后分组进度更新

**Step 4: Commit**

```bash
git add -A
git commit -m "feat: 页面重构 — 人物归集任务 + 随机扭蛋动画"
```

---

## 备选方案说明

如果找不到合适的 Lottie 动画文件：
- 扭蛋机动画降级为 Compose Animation（旋转 + 弹跳 emoji + 变色循环）
- 展开动画降级为 AnimatedVisibility 原生效果（已实现）
- 不影响功能可用性，仅视觉丰富度降低
