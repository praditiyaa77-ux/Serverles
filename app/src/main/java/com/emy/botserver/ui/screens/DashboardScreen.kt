package com.emy.botserver.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emy.botserver.R
import com.emy.botserver.core.Format
import com.emy.botserver.process.BotState
import com.emy.botserver.ui.*
import com.emy.botserver.ui.theme.EmyColors

@Composable
fun DashboardScreen(vm: DashboardViewModel, onOpenBots: () -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    val m = s.metrics
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Emy Bot Server")
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricTile("TOTAL BOT", "${s.bots.size}", Modifier.weight(1f))
                    MetricTile("AKTIF", "${s.running}", Modifier.weight(1f), accent = EmyColors.Green)
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricTile(
                        "CPU APLIKASI",
                        m?.appCpuPercent?.let { "%.0f%%".format(it) } ?: "Mengukur...",
                        Modifier.weight(1f), progress = m?.appCpuPercent?.div(100f),
                    )
                    MetricTile(
                        "RAM APLIKASI", m?.let { Format.bytes(it.appRamBytes) } ?: "...",
                        Modifier.weight(1f),
                        progress = m?.let { it.appRamBytes.toFloat() / it.deviceRamTotal },
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricTile(
                        "STORAGE", m?.let { "${Format.bytes(it.storageTotal - it.storageFree)} / ${Format.bytes(it.storageTotal)}" } ?: "...",
                        Modifier.weight(1f),
                        progress = m?.let { (it.storageTotal - it.storageFree).toFloat() / it.storageTotal },
                        accent = EmyColors.Blue,
                    )
                    MetricTile("UPTIME APLIKASI", m?.let { Format.duration(it.uptimeMs) } ?: "...", Modifier.weight(1f))
                }
            }
            item {
                Panel(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusDot(EmyColors.Yellow)
                        Spacer(Modifier.width(8.dp))
                        Text("Runtime Node.js: belum terintegrasi", style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Error terbaru: tidak ada error tercatat",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Proses bot", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = onOpenBots) { Text("Kelola") }
                }
            }
            if (s.bots.isEmpty()) {
                item {
                    Text(
                        "Belum ada bot. Tambahkan bot pertama di tab Bot.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else items(s.bots, key = { it.id }) { bot ->
                val st = s.states[bot.id] ?: BotState.STOPPED
                Panel(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusDot(stateColor(st))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(bot.name, style = MaterialTheme.typography.titleMedium)
                            Text(bot.type.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(st.label, style = MaterialTheme.typography.labelLarge, color = stateColor(st))
                    }
                }
            }
        }
    }
}

fun stateColor(s: BotState) = when (s) {
    BotState.RUNNING -> EmyColors.Green
    BotState.STARTING -> EmyColors.Yellow
    BotState.ERROR -> EmyColors.Red
    BotState.STOPPED -> EmyColors.TextDim
}
