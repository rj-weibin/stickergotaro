package com.stickergo.app.ui.records

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.stickergo.app.data.model.RecordEntity
import com.stickergo.app.ui.components.AppIcon
import com.stickergo.app.ui.components.AppIcons
import com.stickergo.app.ui.theme.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun RecordScreen(viewModel: RecordViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(AppIcons.NoteEdit, "记录", size = 28.dp)
                Spacer(Modifier.width(8.dp))
                Text("成长记录", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = OnBackground)
            }
            FilledIconButton(
                onClick = { viewModel.toggleAddDialog(true) },
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = BrandPrimary)
            ) {
                Icon(Icons.Default.Add, contentDescription = "添加记录", tint = Color.White)
            }
        }

        Spacer(Modifier.height(12.dp))

        // Category filter chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = state.selectedCategory == null,
                    onClick = { viewModel.setCategory(null) },
                    label = { Text("全部") },
                    shape = RoundedCornerShape(12.dp)
                )
            }
            items(RecordViewModel.CATEGORIES) { (key, label) ->
                FilterChip(
                    selected = state.selectedCategory == key,
                    onClick = { viewModel.setCategory(key) },
                    label = { Text(label) },
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Records list
        if (state.records.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AppIcon(AppIcons.BookOpen, "空", size = 48.dp)
                    Spacer(Modifier.height(12.dp))
                    Text("还没有记录", style = MaterialTheme.typography.titleMedium, color = TextSub)
                    Text("点击 + 记录成长瞬间", style = MaterialTheme.typography.bodySmall, color = TextSub)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                items(state.records, key = { it.id }) { record ->
                    RecordCard(
                        record = record,
                        onEdit = { viewModel.startEdit(record) },
                        onDelete = { viewModel.confirmDelete(record) }
                    )
                }
            }
        }
    }

    // Add dialog
    if (state.showAddDialog) {
        RecordFormDialog(
            title = "记录成长瞬间",
            onDismiss = { viewModel.toggleAddDialog(false) },
            onConfirm = { text, category, tags, uri, date ->
                viewModel.addRecord(text, category, tags, uri, date)
                viewModel.toggleAddDialog(false)
            }
        )
    }

    // Edit dialog
    state.editingRecord?.let { record ->
        RecordFormDialog(
            title = "编辑记录",
            initialText = record.text,
            initialCategory = record.category,
            initialTags = record.tags.split(",").filter { it.isNotBlank() }.toSet(),
            existingPhotoPath = record.photoPath,
            initialDate = record.createdAt,
            onDismiss = { viewModel.cancelEdit() },
            onConfirm = { text, category, tags, uri, date ->
                viewModel.updateRecord(record, text, category, tags, uri, date)
            }
        )
    }

    // Delete confirmation
    state.showDeleteConfirm?.let {
        AlertDialog(
            onDismissRequest = { viewModel.dismissDelete() },
            icon = { AppIcon(AppIcons.Warning, "警告", size = 32.dp) },
            title = { Text("确定删除？") },
            text = { Text("删除后不可恢复", color = TextSub) },
            confirmButton = {
                Button(
                    onClick = { viewModel.deleteRecord() },
                    colors = ButtonDefaults.buttonColors(containerColor = Error)
                ) { Text("删除") }
            },
            dismissButton = {
                OutlinedButton(onClick = { viewModel.dismissDelete() }) { Text("取消") }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }
}

@Composable
private fun RecordCard(record: RecordEntity, onEdit: () -> Unit, onDelete: () -> Unit) {
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
    val categoryLabel = RecordViewModel.CATEGORIES.find { it.first == record.category }?.second ?: record.category
    var isExpanded by remember { mutableStateOf(false) }

    // Animated image height: 160dp collapsed → fill-width expanded
    val imageHeight by animateDpAsState(
        targetValue = if (isExpanded && record.photoPath != null) 400.dp else 160.dp,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 300f),
        label = "imageHeight"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { isExpanded = !isExpanded },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .animateContentSize(
                    animationSpec = spring(dampingRatio = 0.6f, stiffness = 280f)
                )
        ) {
            // Header row with category + actions
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(categoryLabel, style = MaterialTheme.typography.labelMedium, color = BrandPrimary, fontWeight = FontWeight.Medium)
                Spacer(Modifier.weight(1f))
                Text(
                    dateFormat.format(Date(record.createdAt)),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSub
                )
                Spacer(Modifier.width(4.dp))
                // Edit & Delete icons
                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "编辑", modifier = Modifier.size(18.dp), tint = TextSub)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "删除", modifier = Modifier.size(18.dp), tint = Error.copy(alpha = 0.7f))
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(record.text, style = MaterialTheme.typography.bodyMedium, color = OnBackground)

            // Photo - animated height transition
            record.photoPath?.let { path ->
                Spacer(Modifier.height(10.dp))
                AsyncImage(
                    model = File(path),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(imageHeight)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.FillWidth
                )
            }

            // Tags
            if (record.tags.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    record.tags.split(",").filter { it.isNotBlank() }.forEach { tag ->
                        Text(
                            "#$tag",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandSecondary,
                            modifier = Modifier
                                .background(BgPurple, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordFormDialog(
    title: String,
    initialText: String = "",
    initialCategory: String = "growth",
    initialTags: Set<String> = emptySet(),
    existingPhotoPath: String? = null,
    initialDate: Long? = null,
    onDismiss: () -> Unit,
    onConfirm: (String, String, List<String>, Uri?, Long?) -> Unit
) {
    var text by remember { mutableStateOf(initialText) }
    var category by remember { mutableStateOf(initialCategory) }
    var selectedTags by remember { mutableStateOf(initialTags) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var showExistingPhoto by remember { mutableStateOf(existingPhotoPath != null) }
    var selectedDate by remember { mutableStateOf(initialDate) }
    var showDatePicker by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            photoUri = uri
            showExistingPhoto = false
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    selectedDate = datePickerState.selectedDateMillis
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(28.dp)) {
            Column(modifier = Modifier.padding(24.dp).verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(AppIcons.Sparkle, null, size = 22.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = OnBackground)
                }
                Spacer(Modifier.height(16.dp))

                // Date picker
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.DateRange, contentDescription = null, tint = BrandPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        selectedDate?.let { dateFormat.format(Date(it)) } ?: "选择日期（默认当前）",
                        color = if (selectedDate != null) OnBackground else TextSub
                    )
                }
                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("写下这一刻...") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp)
                )

                Spacer(Modifier.height(12.dp))
                Text("类别", style = MaterialTheme.typography.labelLarge, color = OnBackground)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(RecordViewModel.CATEGORIES) { (key, label) ->
                        FilterChip(
                            selected = category == key,
                            onClick = { category = key },
                            label = { Text(label, fontSize = 12.sp) },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("标签", style = MaterialTheme.typography.labelLarge, color = OnBackground)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(RecordViewModel.SUGGESTED_TAGS) { tag ->
                        FilterChip(
                            selected = tag in selectedTags,
                            onClick = {
                                selectedTags = if (tag in selectedTags) selectedTags - tag else selectedTags + tag
                            },
                            label = { Text(tag, fontSize = 12.sp) },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                // Photo section
                if (showExistingPhoto && existingPhotoPath != null) {
                    AsyncImage(
                        model = File(existingPhotoPath),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 160.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.FillWidth
                    )
                    Spacer(Modifier.height(8.dp))
                }
                if (photoUri != null) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 160.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.FillWidth
                    )
                    Spacer(Modifier.height(8.dp))
                }
                OutlinedButton(
                    onClick = { photoLauncher.launch("image/*") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = BrandPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (photoUri != null || showExistingPhoto) "更换照片" else "添加照片",
                        color = BrandPrimary
                    )
                }

                Spacer(Modifier.height(20.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(text, category, selectedTags.toList(), photoUri, selectedDate) },
                        enabled = text.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
                    ) { Text(if (initialText.isEmpty()) "保存 (+2🧲)" else "保存") }
                }
            }
        }
    }
}
