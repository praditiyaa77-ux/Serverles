package com.emy.botserver.ui.screens

import android.content.pm.PackageManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.emy.botserver.R
import com.emy.botserver.ui.*

@Composable
fun SettingsScreen(onNavigate: (String) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Pengaturan")
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            NavRow(R.drawable.ic_activity, "Monitoring") { onNavigate("monitoring") }
            NavRow(R.drawable.ic_archive, "Backup & Restore") { onNavigate("backup") }
            NavRow(R.drawable.ic_info, "Tentang") { onNavigate("about") }
        }
    }
}

@Composable
private fun NavRow(icon: Int, label: String, onClick: () -> Unit) =
    Panel(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Ic(icon, null)
            Spacer(Modifier.width(12.dp))
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Ic(R.drawable.ic_chevron_right, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val version = remember(ctx) {
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "-"
    }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Tentang", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Panel(Modifier.fillMaxWidth()) {
                Text("Emy Bot Server", style = MaterialTheme.typography.titleMedium)
                Text("Versi $version", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Panel(Modifier.fillMaxWidth()) {
                Text("Keterbatasan Android", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "- Android dapat menghentikan proses background kapan saja; uptime tidak setara VPS.\n" +
                    "- CPU sistem tidak dapat dibaca aplikasi biasa; yang ditampilkan adalah CPU proses aplikasi ini.\n" +
                    "- Tidak semua proyek Node.js kompatibel dengan Android (native module, arsitektur CPU).\n" +
                    "- Webhook WhatsApp Cloud API membutuhkan endpoint HTTPS publik; perangkat ini tidak otomatis menjadi endpoint publik.\n" +
                    "- Mode WhatsApp Web belum diuji pada perangkat nyata.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
