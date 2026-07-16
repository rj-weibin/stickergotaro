package com.stickergo.app.ui.shop

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.stickergo.app.data.model.RewardEntity
import com.stickergo.app.data.model.WishEntity
import com.stickergo.app.ui.components.AppIcon
import com.stickergo.app.ui.components.AppIcons
import com.stickergo.app.ui.components.ImagePreviewDialog
import com.stickergo.app.ui.components.MascotOverlay
import com.stickergo.app.ui.components.MascotAnimType
import com.stickergo.app.ui.theme.*
import java.io.File

@Composable
fun ShopScreen(viewModel: ShopViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    var showAddWish by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(PageBackground)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Tab row with rounded style
        TabRow(
            selectedTabIndex = state.tab,
            containerColor = SurfaceGlass,
            contentColor = BrandPrimary,
            indicator = {},
            divider = {},
            modifier = Modifier.clip(RoundedCornerShape(16.dp))
        ) {
            Tab(
                selected = state.tab == 0,
                onClick = { viewModel.setTab(0) },
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (state.tab == 0) BrandPrimary else Color.Transparent)
            ) {
                Text(
                    "⭐ 心愿卡",
                    modifier = Modifier.padding(12.dp),
                    color = if (state.tab == 0) Color.White else TextSub,
                    fontWeight = FontWeight.Medium
                )
            }
            Tab(
                selected = state.tab == 1,
                onClick = { viewModel.setTab(1) },
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (state.tab == 1) BrandPrimary else Color.Transparent)
            ) {
                Text(
                    "🎁 奖励商店",
                    modifier = Modifier.padding(12.dp),
                    color = if (state.tab == 1) Color.White else TextSub,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        when (state.tab) {
            0 -> WishesList(
                wishes = state.wishes.filter { it.status == "active" },
                magnets = state.prefs.magnets,
                starTokens = state.prefs.starTokens,
                onRedeem = { viewModel.redeemWish(it) },
                onDelete = { viewModel.deleteWish(it) },
                onUpdate = { wish, title, desc, cost, currency, photoUri, keepOldPhoto ->
                    viewModel.updateWish(wish, title, desc, cost, currency, photoUri, keepOldPhoto)
                }
            )
            1 -> RewardsList(state.rewards, state.prefs.magnets, state.prefs.starTokens) { viewModel.redeemReward(it) }
        }
    }

    // Math gate dialog
    if (state.showMathGate) {
        MathGateDialog(
            question = state.mathQuestion,
            onAnswer = { viewModel.verifyMathAnswer(it) },
            onDismiss = { viewModel.dismissMathGate() }
        )
    }

    // Add wish dialog with photo support
    if (showAddWish) {
        WishFormDialog(
            onDismiss = { showAddWish = false },
            onConfirm = { title, desc, cost, currency, photoUri, _ ->
                viewModel.addWish(title, desc, cost, currency, photoUri)
                showAddWish = false
            }
        )
    }
    // FAB
    if (state.tab == 0) {
        FloatingActionButton(
            onClick = { showAddWish = true },
            containerColor = BrandPrimary, contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 80.dp)
        ) { Icon(Icons.Default.Add, contentDescription = "添加心愿") }
    }
    } // Closes Box

    // Reward animation overlay
    if (state.showRewardAnim) {
        MascotOverlay(
            animType = MascotAnimType.GAMING_CONSOLE,
            label = state.rewardAnimLabel,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f)),
            onDismiss = { viewModel.dismissRewardAnim() }
        )
    }
}

@Composable
private fun RewardsList(
    rewards: List<RewardEntity>,
    magnets: Int,
    starTokens: Int,
    onRedeem: (RewardEntity) -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(rewards, key = { it.id }) { reward ->
            val canAfford = if (reward.currencyType == "star") starTokens >= reward.cost else magnets >= reward.cost
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceGlass),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Icon with gradient bg
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                brush = Brush.linearGradient(listOf(BgPink, BgPurple)),
                                shape = RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(reward.icon, fontSize = 24.sp)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(reward.title, fontWeight = FontWeight.SemiBold, color = OnBackground)
                        Text(reward.description, style = MaterialTheme.typography.bodySmall, color = TextSub)
                    }
                    Button(
                        onClick = { onRedeem(reward) },
                        enabled = canAfford,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (reward.currencyType == "star") StarPurple else BrandPrimary
                        )
                    ) {
                        val symbol = if (reward.currencyType == "star") "⭐" else "🧲"
                        Text("${reward.cost}$symbol", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun WishesList(
    wishes: List<WishEntity>,
    magnets: Int,
    starTokens: Int,
    onRedeem: (WishEntity) -> Unit,
    onDelete: (WishEntity) -> Unit,
    onUpdate: (WishEntity, String, String, Int, String, Uri?, Boolean) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(wishes, key = { it.id }) { wish ->
            WishCard(wish, magnets, starTokens, onRedeem, onDelete, onUpdate)
        }
    }
}

@Composable
private fun WishCard(
    wish: WishEntity, 
    magnets: Int, 
    starTokens: Int,
    onRedeem: (WishEntity) -> Unit,
    onDelete: (WishEntity) -> Unit,
    onUpdate: (WishEntity, String, String, Int, String, Uri?, Boolean) -> Unit
) {
    val canAfford = if (wish.currencyType == "star") starTokens >= wish.costAmount else magnets >= wish.costAmount
    var isExpanded by remember { mutableStateOf(false) }
    var isEditing by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (isEditing) {
        WishFormDialog(
            initialTitle = wish.title,
            initialDesc = wish.description,
            initialCost = wish.costAmount.toString(),
            initialCurrency = wish.currencyType,
            initialPhotoPath = wish.photoPath,
            onDismiss = { isEditing = false },
            onConfirm = { title, desc, cost, currency, photoUri, keepOldPhoto ->
                onUpdate(wish, title, desc, cost, currency, photoUri, keepOldPhoto)
                isEditing = false
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("确定删除？") },
            text = { Text("\"${wish.title}\" 心愿卡将被永久删除") },
            confirmButton = {
                Button(
                    onClick = { showDeleteConfirm = false; onDelete(wish) },
                    colors = ButtonDefaults.buttonColors(containerColor = Error)
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") }
            }
        )
    }

    val imageHeight by animateDpAsState(
        targetValue = if (isExpanded && wish.photoPath != null) 320.dp else 160.dp,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 300f),
        label = "wishImageHeight"
    )

    Card(
        modifier = Modifier.fillMaxWidth().clickable { isExpanded = !isExpanded },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.animateContentSize(
            animationSpec = spring(dampingRatio = 0.6f, stiffness = 280f)
        )) {
            // Photo if exists
            wish.photoPath?.let { path ->
                AsyncImage(
                    model = File(path),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(imageHeight)
                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
                    contentScale = ContentScale.FillWidth
                )
            }
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(wish.title, fontWeight = FontWeight.Bold, color = OnBackground)
                    if (wish.description.isNotBlank()) {
                        Text(wish.description, style = MaterialTheme.typography.bodySmall, color = TextSub)
                    }
                }
                Spacer(Modifier.width(8.dp))
                IconButton(onClick = { isEditing = true }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "编辑", modifier = Modifier.size(18.dp), tint = TextSub)
                }
                IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "删除", modifier = Modifier.size(18.dp), tint = Error.copy(0.7f))
                }
                Button(
                    onClick = { onRedeem(wish) },
                    enabled = canAfford,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (wish.currencyType == "star") StarPurple else BrandPrimary
                    )
                ) {
                    val symbol = if (wish.currencyType == "star") "⭐" else "🧲"
                    Text("${wish.costAmount}$symbol", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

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
                Text(
                    question,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandPrimary
                )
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
private fun WishFormDialog(
    initialTitle: String = "",
    initialDesc: String = "",
    initialCost: String = "",
    initialCurrency: String = "magnet",
    initialPhotoPath: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Int, String, Uri?, Boolean) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var desc by remember { mutableStateOf(initialDesc) }
    var cost by remember { mutableStateOf(initialCost) }
    var currency by remember { mutableStateOf(initialCurrency) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var keepOldPhoto by remember { mutableStateOf(true) }

    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            photoUri = uri
            keepOldPhoto = false
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(28.dp)) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(AppIcons.Sparkle, null, size = 22.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(if (initialTitle.isEmpty()) "添加心愿" else "编辑心愿", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(16.dp))

                // Photo picker
                if (photoUri != null) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.height(12.dp))
                } else if (keepOldPhoto && initialPhotoPath != null) {
                    AsyncImage(
                        model = File(initialPhotoPath),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.height(12.dp))
                }
                OutlinedButton(
                    onClick = { photoLauncher.launch("image/*") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = BrandPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text(if (photoUri != null) "更换照片" else "拍下心愿照片", color = BrandPrimary)
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("心愿名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("描述(可选)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = cost,
                    onValueChange = { cost = it },
                    label = { Text("所需数量") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("货币: ", color = TextSub)
                    Spacer(Modifier.width(8.dp))
                    FilterChip(
                        selected = currency == "magnet",
                        onClick = { currency = "magnet" },
                        label = { Text("🧲磁贴") },
                        shape = RoundedCornerShape(10.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    FilterChip(
                        selected = currency == "star",
                        onClick = { currency = "star" },
                        label = { Text("⭐星星") },
                        shape = RoundedCornerShape(10.dp)
                    )
                }
                Spacer(Modifier.height(20.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(title, desc, cost.toIntOrNull() ?: 0, currency, photoUri, keepOldPhoto) },
                        enabled = title.isNotBlank() && (cost.toIntOrNull() ?: 0) > 0,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
                    ) { Text("保存") }
                }
            }
        }
    }
}
