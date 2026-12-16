package com.emy.botserver.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.emy.botserver.filemanager.SafeFs
import com.emy.botserver.terminal.TermSessions
import com.emy.botserver.ui.ScreenHeader

@Composable
private fun ShTerminal(modeChips: @Composable () -> Unit) {
    val context = LocalContext.current
    val clip = LocalClipboardManager.current
    val fs = remember { SafeFs(context.filesDir.resolve("bots")) }
    val dirs = remember { listOf(fs.root) + fs.root.listFiles().orEmpty().filter { it.isDirectory } }
    var dir by remember { mutableStateOf(fs.root) }
    val s = TermSessions.get(dir)
    var cmd by remember { mutableStateOf("") }
    var at by remember { mutableIntStateOf(-1) }
    val list = rememberLazyListState()
    LaunchedEffect(s.lines.size) { if (s.lines.isNotEmpty()) list.scrollToItem(s.lines.lastIndex) }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Terminal") {
            TextButton({ clip.setText(AnnotatedString(s.lines.joinToString("\n"))) }) { Text("Salin") }
            TextButton({ s.lines.clear() }) { Text("Bersihkan") }
        }
        modeChips()
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
            dirs.forEach { d -> FilterChip(d == dir, { dir = d; at = -1 }, { Text(if (d == fs.root) "Umum" else d.name) }, Modifier.padding(end = 8.dp)) }
        }
        SelectionContainer(Modifier.weight(1f).padding(12.dp)) {
            LazyColumn(state = list, modifier = Modifier.fillMaxSize()) {
                items(s.lines) { Text(it, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall) }
            }
        }
        Row(Modifier.padding(horizontal = 12.dp)) {
            TextButton({
                if (s.history.isNotEmpty()) { at = if (at <= 0) s.history.lastIndex else at - 1; cmd = s.history[at] }
            }) { Text("Riwayat") }
            if (s.running) TextButton({ s.stop() }) { Text("Hentikan") }
        }
        OutlinedTextField(cmd, { cmd = it }, Modifier.fillMaxWidth().padding(12.dp), singleLine = true,
            label = { Text(s.cwd.relativeTo(fs.root).path.ifEmpty { "/" }) },
            trailingIcon = { TextButton({ s.run(fs, cmd.trim()); cmd = ""; at = -1 }, enabled = !s.running) { Text("Kirim") } })
    }
}

@Composable
fun TerminalScreen() {
    var linux by rememberSaveable { mutableStateOf(true) }
    val chips: @Composable () -> Unit = {
        Row(Modifier.padding(horizontal = 12.dp)) {
            FilterChip(linux, { linux = true }, { Text("Linux") }, Modifier.padding(end = 8.dp))
            FilterChip(!linux, { linux = false }, { Text("Android sh") })
        }
    }
    if (linux) LinuxTerminal(chips) else ShTerminal(chips)
}
