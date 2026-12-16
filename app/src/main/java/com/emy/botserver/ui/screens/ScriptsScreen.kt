package com.emy.botserver.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.emy.botserver.runtime.ScriptRunner
import com.emy.botserver.ui.ScreenHeader

@Composable
fun ScriptsScreen(onAccounts: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val dirs = remember { context.filesDir.resolve("bots").apply { mkdirs() }.listFiles().orEmpty().filter { it.isDirectory }.sortedBy { it.name } }
    var selected by remember { mutableStateOf(dirs.firstOrNull()) }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Bot Script") { TextButton(onAccounts) { Text("Akun") } }
        val dir = selected
        if (dir == null) {
            Text("Belum ada script. Buka Files, lalu Impor ZIP berisi proyek bot.", Modifier.padding(16.dp))
            return@Column
        }
        val s = ScriptRunner.get(dir)
        var auto by remember(dir) { mutableStateOf(ScriptRunner.autoRestart(context, s)) }
        val native = remember(dir, s.running) { dir.resolve("node_modules").walkTopDown().maxDepth(5).any { it.name == "binding.gyp" } }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
            dirs.forEach { d -> FilterChip(d == dir, { selected = d }, { Text(d.name) }, Modifier.padding(end = 8.dp)) }
        }
        Row(Modifier.padding(horizontal = 8.dp)) {
            TextButton({ ScriptRunner.start(context, s) }, enabled = !s.running) { Text("Start") }
            TextButton({ ScriptRunner.stop(context, s) }) { Text("Stop") }
            TextButton({ ScriptRunner.install(context, s) }, enabled = !s.running) { Text("npm install") }
            TextButton({ s.logs.clear() }) { Text("Bersihkan") }
        }
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (s.running) "Berjalan" else "Berhenti", Modifier.weight(1f))
            Text("Auto restart ")
            Switch(auto, { auto = it; ScriptRunner.setAutoRestart(context, s, it) })
        }
        if (native) Text("Peringatan: ada native module yang mungkin tidak jalan.", Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.error)
        val list = rememberLazyListState()
        LaunchedEffect(s.logs.size) { if (s.logs.isNotEmpty()) list.scrollToItem(s.logs.lastIndex) }
        SelectionContainer(Modifier.weight(1f).padding(12.dp)) {
            LazyColumn(Modifier.fillMaxSize().horizontalScroll(rememberScrollState()), list) {
                items(s.logs) { Text(it, fontFamily = FontFamily.Monospace, softWrap = false, style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}
