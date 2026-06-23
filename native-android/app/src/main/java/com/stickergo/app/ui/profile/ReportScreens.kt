package com.stickergo.app.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stickergo.app.data.model.LogEntity
import com.stickergo.app.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeeklyReportScreen(logs: List<LogEntity>, onClose: () -> Unit) {
    ReportTemplate(title = "我的周报 📅", logs = logs, days = 7, onClose = onClose)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthlyReportScreen(logs: List<LogEntity>, onClose: () -> Unit) {
    ReportTemplate(title = "我的月报 📊", logs = logs, days = 30, onClose = onClose)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportTemplate(title: String, logs: List<LogEntity>, days: Int, onClose: () -> Unit) {
    val limitTime = System.currentTimeMillis() - days * 24 * 60 * 60 * 1000L
    val recentLogs = logs.filter { it.timestamp >= limitTime }

    val earned = recentLogs.filter { it.type == "earn" || it.type == "homerun" }.sumOf { it.amount }
    val spent = recentLogs.filter { it.type == "spend" }.sumOf { it.amount }
    val wishes = recentLogs.count { it.description.contains("心愿") || it.type == "wish" }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "后退")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PageBackground)
            )
        },
        containerColor = PageBackground
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceGlass)
                ) {
                    Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("总计挣得磁贴", style = MaterialTheme.typography.labelMedium, color = TextSub)
                        Spacer(Modifier.height(8.dp))
                        Text("+$earned", fontSize = 36.sp, fontWeight = FontWeight.Bold, color = Success)
                        Spacer(Modifier.height(16.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("消耗", style = MaterialTheme.typography.labelSmall, color = TextSub)
                                Text("-$spent", fontWeight = FontWeight.Bold, color = Error)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("心愿达成", style = MaterialTheme.typography.labelSmall, color = TextSub)
                                Text("$wishes 次", fontWeight = FontWeight.Bold, color = BrandPrimary)
                            }
                        }
                    }
                }
            }

            item {
                Text("这段时间的详细记录", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            }

            items(recentLogs) { log ->
                val dateFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
                val icon = when (log.type) { "earn" -> "➕"; "spend" -> "➖"; "homerun" -> "💎"; "wish" -> "🎉"; else -> "•" }
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(icon, fontSize = 16.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.description, style = MaterialTheme.typography.bodyMedium, color = OnBackground)
                            Text(dateFormat.format(Date(log.timestamp)), style = MaterialTheme.typography.labelSmall, color = TextSub)
                        }
                        if (log.amount > 0) {
                            Text(if (log.type == "spend") "-${log.amount}" else "+${log.amount}", color = if (log.type == "spend") Error else Success, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(30.dp)) }
        }
    }
}
