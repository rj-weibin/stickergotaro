package com.stickergo.app.ui.family

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.stickergo.app.data.model.FamilyMemberEntity
import com.stickergo.app.ui.badges.ImportJsonDialog
import com.stickergo.app.ui.theme.*

// 16 MBTI types
val MBTI_TYPES = listOf(
    "INTJ", "INTP", "ENTJ", "ENTP",
    "INFJ", "INFP", "ENFJ", "ENFP",
    "ISTJ", "ISFJ", "ESTJ", "ESFJ",
    "ISTP", "ISFP", "ESTP", "ESFP"
)

val MBTI_EMOJIS = mapOf(
    "INTJ" to "♟️", "INTP" to "🔬", "ENTJ" to "👑", "ENTP" to "💡",
    "INFJ" to "🌙", "INFP" to "🎨", "ENFJ" to "🌟", "ENFP" to "🎯",
    "ISTJ" to "📋", "ISFJ" to "🛡️", "ESTJ" to "⚙️", "ESFJ" to "💝",
    "ISTP" to "🔧", "ISFP" to "🎸", "ESTP" to "🏄", "ESFP" to "🎉"
)

val MBTI_DESCRIPTIONS = mapOf(
    "INTJ" to "战略思维强，理性规划，擅长下棋、制定计划和策略游戏",
    "INTP" to "逻辑分析型，善于思考，擅长实验、探索和研究",
    "ENTJ" to "领导力强，果断高效，擅长制定目标和组织活动",
    "ENTP" to "创意发明家，善于辩论，喜欢挑战新想法",
    "INFJ" to "洞察力强，温和有远见，擅长倾听和引导",
    "INFP" to "温柔感性，富有想象力，擅长讲故事、画画和角色扮演",
    "ENFJ" to "热情激励者，善于鼓舞他人，擅长带领和关怀",
    "ENFP" to "活泼好动、充满想象力，喜欢探索新鲜事物，是天生的创意小能手",
    "ISTJ" to "严谨负责，注重秩序，擅长规律性任务和整理",
    "ISFJ" to "细心体贴，责任感强，擅长整理收纳、照顾植物和做点心",
    "ESTJ" to "务实高效，组织能力强，擅长管理和执行",
    "ESFJ" to "热情好客，关心他人，擅长招待和手工制作",
    "ISTP" to "不善言辞，但拥有非常宝贵的动手能力，擅长组装、修理和制作",
    "ISFP" to "安静感受型，审美敏锐，擅长艺术和音乐",
    "ESTP" to "冒险精神，行动派，擅长户外运动和挑战",
    "ESFP" to "活力四射，热爱表演，擅长娱乐和社交"
)

val FAMILY_ICONS = listOf("🧒", "👦", "👧", "👶", "👴", "👵", "👨", "👩", "🦸", "🦸‍♀️", "🥷", "🐻", "🐰", "🐶", "🐱")

@Composable
fun FamilyProfileScreen(viewModel: FamilyViewModel = hiltViewModel(), onBack: () -> Unit = {}) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
            .statusBarsPadding()
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "返回")
            }
            Text("家人档案", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = OnBackground)
            Spacer(Modifier.weight(1f))
            // Export (copy)
            IconButton(onClick = {
                val json = viewModel.exportMembers()
                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("家人档案", json))
            }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.ContentCopy, contentDescription = "导出", modifier = Modifier.size(18.dp), tint = TextSub)
            }
            // Import
            IconButton(onClick = { viewModel.showImportDialog() }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Upload, contentDescription = "导入", modifier = Modifier.size(18.dp), tint = TextSub)
            }
            // Add
            FilledIconButton(
                onClick = { viewModel.showAddDialog() },
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = BrandPrimary),
                modifier = Modifier.size(36.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "添加家人", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("每位家人都有独特的 MBTI 特质，共创任务让孩子体验多样化能力培养", style = MaterialTheme.typography.bodySmall, color = TextSub)
        Spacer(Modifier.height(16.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(state.members, key = { it.id }) { member ->
                FamilyMemberCard(
                    member = member,
                    onEdit = { viewModel.startEdit(member) },
                    onDelete = { viewModel.confirmDelete(member) }
                )
            }
        }

        state.message?.let { msg ->
            Spacer(Modifier.height(8.dp))
            Text(msg, style = MaterialTheme.typography.bodySmall, color = if (msg.contains("✅")) BrandPrimary else Error)
        }
    }

    // Add dialog
    if (state.showAddDialog) {
        FamilyMemberFormDialog(
            title = "添加家人",
            onDismiss = { viewModel.dismissAddDialog() },
            onConfirm = { name, mbti, desc, icon, traits, interests, familyRole, parentingTips ->
                viewModel.addMember(name, mbti, desc, icon, traits, interests, familyRole, parentingTips)
            }
        )
    }

    // Edit dialog
    state.editingMember?.let { member ->
        FamilyMemberFormDialog(
            title = "编辑家人",
            initialName = member.name,
            initialMbti = member.mbtiType,
            initialDesc = member.description,
            initialIcon = member.icon,
            initialTraits = member.traits,
            initialInterests = member.interests,
            initialFamilyRole = member.familyRole,
            initialParentingTips = member.parentingTips,
            onDismiss = { viewModel.dismissEdit() },
            onConfirm = { name, mbti, desc, icon, traits, interests, familyRole, parentingTips ->
                viewModel.updateMember(member, name, mbti, desc, icon, traits, interests, familyRole, parentingTips)
            }
        )
    }

    // Delete confirmation
    state.showDeleteConfirm?.let { member ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissDelete() },
            title = { Text("删除家人？") },
            text = { Text("确定删除「${member.name}」吗？\n关联的任务将保留但不再显示家人标识") },
            confirmButton = {
                Button(
                    onClick = { viewModel.deleteMember() },
                    colors = ButtonDefaults.buttonColors(containerColor = Error)
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissDelete() }) { Text("取消") }
            }
        )
    }

    // Import dialog
    if (state.showImportDialog) {
        ImportJsonDialog(
            title = "导入家人档案",
            onDismiss = { viewModel.dismissImportDialog() },
            onConfirm = { jsonStr ->
                viewModel.importMembers(jsonStr)
            }
        )
    }
}

@Composable
private fun FamilyMemberCard(
    member: FamilyMemberEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }
    val traitsList = member.traits.split(",").filter { it.isNotBlank() }
    val interestsList = member.interests.split(",").filter { it.isNotBlank() }

    Card(
        modifier = Modifier.fillMaxWidth().clickable { isExpanded = !isExpanded },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Avatar
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(BgPurple.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(member.icon, fontSize = 28.sp)
                }
                Spacer(Modifier.width(14.dp))
                // Info
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(member.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = OnBackground)
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BgPurple.copy(alpha = 0.2f)
                        ) {
                            Text(
                                member.mbtiType,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        member.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSub,
                        maxLines = if (isExpanded) 10 else 2
                    )
                }
                // Actions
                IconButton(onClick = { onEdit() }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "编辑", modifier = Modifier.size(18.dp), tint = TextSub)
                }
                IconButton(onClick = { onDelete() }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "删除", modifier = Modifier.size(18.dp), tint = Error.copy(alpha = 0.7f))
                }
            }

            // Expanded rich profile
            if (isExpanded) {
                Spacer(Modifier.height(12.dp))
                if (member.familyRole.isNotBlank()) {
                    Text("🎭 ${member.familyRole}", style = MaterialTheme.typography.bodySmall, color = BrandPrimary, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                }
                if (traitsList.isNotEmpty()) {
                    Text("✨ 特质", style = MaterialTheme.typography.labelMedium, color = TextSub, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        traitsList.forEach { trait ->
                            Surface(shape = RoundedCornerShape(6.dp), color = BgPurple.copy(alpha = 0.15f)) {
                                Text(trait, style = MaterialTheme.typography.labelSmall, color = BrandSecondary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                if (interestsList.isNotEmpty()) {
                    Text("🎯 兴趣", style = MaterialTheme.typography.labelMedium, color = TextSub, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        interestsList.forEach { interest ->
                            Surface(shape = RoundedCornerShape(6.dp), color = BgYellow.copy(alpha = 0.2f)) {
                                Text(interest, style = MaterialTheme.typography.labelSmall, color = OnBackground, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                if (member.parentingTips.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFFEF3C7)) {
                        Text("💡 ${member.parentingTips}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF92400E), modifier = Modifier.padding(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun FamilyMemberFormDialog(
    title: String,
    initialName: String = "",
    initialMbti: String = "ENFP",
    initialDesc: String = "",
    initialIcon: String = "👤",
    initialTraits: String = "",
    initialInterests: String = "",
    initialFamilyRole: String = "",
    initialParentingTips: String = "",
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var mbti by remember { mutableStateOf(initialMbti) }
    var desc by remember { mutableStateOf(initialDesc) }
    var icon by remember { mutableStateOf(initialIcon) }
    var traits by remember { mutableStateOf(initialTraits) }
    var interests by remember { mutableStateOf(initialInterests) }
    var familyRole by remember { mutableStateOf(initialFamilyRole) }
    var parentingTips by remember { mutableStateOf(initialParentingTips) }
    var showMbtiPicker by remember { mutableStateOf(false) }
    var showIconPicker by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(28.dp)) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))

                // Icon + Name row
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(BgPurple.copy(alpha = 0.2f))
                            .clickable { showIconPicker = !showIconPicker },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(icon, fontSize = 28.sp)
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("称呼") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                // Icon picker
                if (showIconPicker) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FAMILY_ICONS.take(8).forEach { e ->
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (icon == e) BrandPrimary.copy(alpha = 0.2f) else Color(0xFFF1F5F9))
                                    .clickable { icon = e; showIconPicker = false },
                                contentAlignment = Alignment.Center
                            ) { Text(e, fontSize = 18.sp) }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // MBTI selector
                Text("MBTI 类型", style = MaterialTheme.typography.labelMedium, color = TextSub)
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF8FAFC))
                        .clickable { showMbtiPicker = !showMbtiPicker }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(mbti, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = OnBackground)
                        Spacer(Modifier.weight(1f))
                        Text(MBTI_EMOJIS[mbti] ?: "❓", fontSize = 20.sp)
                    }
                }

                if (showMbtiPicker) {
                    Spacer(Modifier.height(8.dp))
                    // 4x4 grid
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MBTI_TYPES.chunked(4).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                row.forEach { type ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (mbti == type) BrandPrimary.copy(alpha = 0.2f) else Color(0xFFF1F5F9))
                                            .clickable {
                                                mbti = type
                                                showMbtiPicker = false
                                                // Auto-fill description if empty or matches a preset
                                                val preset = MBTI_DESCRIPTIONS[type]
                                                if (preset != null && (desc.isBlank() || MBTI_DESCRIPTIONS.values.contains(desc))) {
                                                    desc = preset
                                                }
                                            }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(type, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (mbti == type) BrandPrimary else TextSub)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Description
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("人物描述") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    minLines = 2
                )

                Spacer(Modifier.height(12.dp))

                // Family Role
                OutlinedTextField(
                    value = familyRole,
                    onValueChange = { familyRole = it },
                    label = { Text("家庭角色") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(8.dp))

                // Traits
                OutlinedTextField(
                    value = traits,
                    onValueChange = { traits = it },
                    label = { Text("特质（逗号分隔）") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    placeholder = { Text("话少活好,工具箱比衣柜重要") }
                )
                Spacer(Modifier.height(8.dp))

                // Interests
                OutlinedTextField(
                    value = interests,
                    onValueChange = { interests = it },
                    label = { Text("兴趣（逗号分隔）") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    placeholder = { Text("做木工,修收音机,研究结构") }
                )
                Spacer(Modifier.height(8.dp))

                // Parenting Tips
                OutlinedTextField(
                    value = parentingTips,
                    onValueChange = { parentingTips = it },
                    label = { Text("育儿建议") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    minLines = 2
                )

                Spacer(Modifier.height(20.dp))

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Copy button
                    TextButton(onClick = {
                        val text = "$icon $name ($mbti)\n$desc"
                        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("家人档案", text))
                        android.widget.Toast.makeText(context, "已复制到剪贴板", android.widget.Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "复制", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("复制")
                    }
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(name, mbti, desc, icon, traits, interests, familyRole, parentingTips) },
                        enabled = name.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
                    ) { Text("保存") }
                }
            }
        }
    }
}
