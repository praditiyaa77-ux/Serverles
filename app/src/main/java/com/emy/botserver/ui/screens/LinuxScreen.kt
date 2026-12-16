package com.emy.botserver.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emy.botserver.linux.LinuxRuntime
import com.emy.botserver.terminal.LinuxSessions
import com.emy.botserver.terminal.PtySession
import com.emy.botserver.ui.ScreenHeader
import kotlinx.coroutines.launch

@Composable
fun LinuxTerminal(modeChips: @Composable () -> Unit) {
    val c = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { LinuxRuntime.refresh(c) }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Terminal")
        modeChips()
        when {
            !LinuxRuntime.hasBinaries(c) ->
                Text("Biner proot tidak ada di APK ini. Bangun ulang lewat CI terbaru.", Modifier.padding(16.dp))
            !LinuxRuntime.installed -> Column(Modifier.padding(16.dp)) {
                Text("Linux (Alpine) belum terpasang. Unduhan sekitar 4 MB, diperiksa SHA-256.")
                Spacer(Modifier.height(12.dp))
                Button({ scope.launch { LinuxRuntime.install(c.applicationContext) } }, enabled = !LinuxRuntime.busy) { Text("Pasang Linux") }
                Spacer(Modifier.height(8.dp))
                Text(LinuxRuntime.status, style = MaterialTheme.typography.bodySmall)
            }
            else -> Console(LinuxSessions.main)
        }
    }
}

@Composable
private fun Console(s: PtySession) {
    val c = LocalContext.current
    val list = rememberLazyListState()
    var input by remember { mutableStateOf("") }
    LaunchedEffect(s.screen.tick) { list.scrollToItem(s.screen.lines.lastIndex) }
    val send = { s.write(input + "\n"); input = "" }
    Column(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            val cols = (maxWidth.value / 6.6f).toInt().coerceIn(40, 120)
            val rows = 30
            LaunchedEffect(cols) { if (!s.running) s.start(c, rows, cols) else s.resize(rows, cols) }
            LazyColumn(state = list, modifier = Modifier.fillMaxSize()) {
                items(s.screen.lines) { Text(it, fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 14.sp) }
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
            listOf("Ctrl+C" to "\u0003", "Ctrl+D" to "\u0004", "Tab" to "\t", "Esc" to "\u001b",
                "↑" to "\u001b[A", "↓" to "\u001b[B", "←" to "\u001b[D", "→" to "\u001b[C").forEach { (l, k) ->
                TextButton({ s.write(k) }) { Text(l) }
            }
            if (!s.running) TextButton({ s.screen.clear(); s.start(c, 30, 60) }) { Text("Mulai ulang") }
        }
        OutlinedTextField(input, { input = it }, Modifier.fillMaxWidth().padding(12.dp), singleLine = true,
            label = { Text(if (s.running) "Perintah" else "Sesi berhenti") }, enabled = s.running,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send() }),
            trailingIcon = { TextButton({ send() }, enabled = s.running) { Text("Kirim") } })
    }
}
