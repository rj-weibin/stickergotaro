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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stickergo.app.data.model.FamilyMemberEntity
import com.stickergo.app.data.model.TaskEntity
import com.stickergo.app.ui.theme.*
import com.stickergo.app.ui.components.MascotInline
import com.stickergo.app.ui.components.MascotAnimType
import com.airbnb.lottie.compose.LottieConstants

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

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = tween(
                    durationMillis = 400,
                    easing = FastOutSlowInEasing
                )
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
                // Avatar circle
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
                // Name + progress
                Column(modifier = Modifier.weight(1f)) {
                    Text(group.label, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = OnBackground)
                    Text(
                        "${completedCount}/${group.tasks.size} 完成",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSub
                    )
                }
                // Expand indicator
                Text(
                    if (expanded) "▾" else "▸",
                    color = TextSub,
                    fontSize = 18.sp
                )
            }

            // Task list — animated expand
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = 300f)
                ) + fadeIn(),
                exit = shrinkVertically(
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = 300f)
                ) + fadeOut()
            ) {
                Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                    Divider(
                        color = Color(0xFFF1F5F9),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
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
            .padding(vertical = 4.dp)
            .background(Color(0xFFF8FAFC), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Status icon
        if (isCompleted) {
            IconButton(onClick = { onUndo(task) }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Check, contentDescription = "撤销", modifier = Modifier.size(16.dp), tint = Success)
            }
        } else {
            // Assign different halloween smoothymon per task icon
            val monsterType = when (task.icon) {
                "🌅" -> MascotAnimType.SMOOTHYMON_HW1
                "📚" -> MascotAnimType.SMOOTHYMON_HW2
                "🏃" -> MascotAnimType.SMOOTHYMON_HW3
                "🧹" -> MascotAnimType.SMOOTHYMON_HW4
                "✏️" -> MascotAnimType.SMOOTHYMON_HW1
                "💝" -> MascotAnimType.SMOOTHYMON_HW2
                "🎨" -> MascotAnimType.SMOOTHYMON_HW3
                else -> MascotAnimType.SMOOTHYMON_TYPING
            }
            MascotInline(
                animType = monsterType,
                modifier = Modifier.size(32.dp),
                autoPlay = true,
                iterations = LottieConstants.IterateForever,
                size = 32
            )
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
