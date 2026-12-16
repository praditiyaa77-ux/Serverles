package com.emy.botserver.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.emy.botserver.filemanager.SafeFs
import com.emy.botserver.ui.ScreenHeader
import kotlinx.coroutines.*
import java.io.File

private class Ask(val title: String, val initial: String, val run: (String) -> Unit)

@Composable
fun FilesScreen() {
    val context = LocalContext.current
    val resolver = context.contentResolver
    val scope = rememberCoroutineScope()
    val fs = remember { SafeFs(context.filesDir.resolve("bots")) }
    var dir by remember { mutableStateOf(fs.root) }
    var version by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var ask by remember { mutableStateOf<Ask?>(null) }
    var deleting by remember { mutableStateOf<File?>(null) }
    var editing by remember { mutableStateOf<Pair<File, String>?>(null) }
    var exporting by remember { mutableStateOf<File?>(null) }
    val files = remember(dir, version) { dir.listFiles().orEmpty().sortedWith(compareBy({ !it.isDirectory }, { it.name })) }

    fun op(block: () -> Unit) {
        if (busy) return
        busy = true; message = "Memproses"
        scope.launch {
            message = withContext(Dispatchers.IO) { runCatching(block) }.fold({ "Selesai" }, { "Gagal: ${it.message}" })
            busy = false; version++
        }
    }
    fun name(uri: Uri): String = resolver.query(uri, null, null, null, null)?.use {
        if (it.moveToFirst()) it.getString(it.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME)) else null
    }?.let { File(it).name } ?: "import.bin"

    val import = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if (uri != null) op {
            val target = fs.resolve(dir, name(uri))
            require(!target.exists()) { "Berkas sudah ada" }
            resolver.openInputStream(uri)!!.use { i -> target.outputStream().use { i.copyTo(it) } }
        }
    }
    val importZip = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if (uri != null) op {
            val target = fs.resolve(dir, name(uri).removeSuffix(".zip"))
            require(!target.exists()) { "Folder sudah ada" }
            check(target.mkdir()) { "Gagal membuat folder" }
            try {
                fs.unzip(resolver.openInputStream(uri)!!, target) { n -> message = "Ekstrak: $n entri" }
            } catch (e: Exception) { target.deleteRecursively(); throw e }
        }
    }
    val export = rememberLauncherForActivityResult(CreateDocument("application/octet-stream")) { uri ->
        val src = exporting
        if (uri != null && src != null) op {
            val out = resolver.openOutputStream(uri, "wt")!!
            if (src.isDirectory) fs.zip(src, out) { n -> message = "ZIP: $n berkas" }
            else out.use { o -> src.inputStream().use { it.copyTo(o) } }
        }
    }

    editing?.let { (file, text) ->
        var value by remember(file) { mutableStateOf(text) }
        BackHandler { editing = null }
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(file.name, { editing = null }) { TextButton({ op { file.writeText(value) }; editing = null }) { Text("Simpan") } }
            OutlinedTextField(value, { value = it }, Modifier.fillMaxSize().padding(12.dp))
        }
        return
    }
    BackHandler(dir != fs.root) { dir = dir.parentFile!! }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Files", if (dir != fs.root) ({ dir = dir.parentFile!! }) else null)
        Row(Modifier.padding(horizontal = 8.dp)) {
            TextButton({ ask = Ask("Folder baru", "") { n -> op { check(fs.resolve(dir, n).mkdir()) { "Gagal membuat folder" } } } }) { Text("Folder") }
            TextButton({ import.launch(arrayOf("*/*")) }) { Text("Impor") }
            TextButton({ importZip.launch(arrayOf("application/zip")) }) { Text("Impor ZIP") }
            TextButton({ exporting = dir; export.launch("${dir.name}.zip") }) { Text("Ekspor ZIP") }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (message.isNotEmpty()) Text(message, Modifier.padding(horizontal = 16.dp))
        if (files.isEmpty()) Text("Folder kosong", Modifier.padding(16.dp))
        LazyColumn {
            items(files, key = { it.path }) { f ->
                var menu by remember { mutableStateOf(false) }
                ListItem(
                    headlineContent = { Text(f.name) },
                    supportingContent = { Text(if (f.isDirectory) "Folder" else "${f.length()} byte") },
                    modifier = Modifier.clickable {
                        if (f.isDirectory) dir = f
                        else if (f.length() > 256 * 1024 || f.readBytes().contains(0)) message = "Editor hanya untuk teks sampai 256 KB"
                        else editing = f to f.readText()
                    },
                    trailingContent = {
                        TextButton({ menu = true }) { Text("Aksi") }
                        DropdownMenu(menu, { menu = false }) {
                            fun item(label: String, act: () -> Unit) = @Composable { DropdownMenuItem({ Text(label) }, { menu = false; act() }) }
                            val rel = f.relativeTo(fs.root).path
                            item("Ganti nama") { ask = Ask("Nama baru", f.name) { n -> op { require('/' !in n) { "Nama tidak valid" }; fs.transfer(f, f.resolveSibling(n).relativeTo(fs.root).path, true) } } }()
                            item("Salin ke") { ask = Ask("Path tujuan", "$rel-salinan") { p -> op { fs.transfer(f, p, false) } } }()
                            item("Pindahkan ke") { ask = Ask("Path tujuan", rel) { p -> op { fs.transfer(f, p, true) } } }()
                            item("Ekspor") { exporting = f; export.launch(if (f.isDirectory) "${f.name}.zip" else f.name) }()
                            item("Hapus") { deleting = f }()
                        }
                    },
                )
            }
        }
    }
    ask?.let { a ->
        var value by remember(a) { mutableStateOf(a.initial) }
        AlertDialog({ ask = null }, title = { Text(a.title) }, text = { OutlinedTextField(value, { value = it }, singleLine = true) },
            confirmButton = { TextButton({ ask = null; a.run(value.trim()) }, enabled = value.isNotBlank()) { Text("OK") } },
            dismissButton = { TextButton({ ask = null }) { Text("Batal") } })
    }
    deleting?.let { f ->
        AlertDialog({ deleting = null }, title = { Text("Hapus ${f.name}?") }, text = { Text("Tindakan ini tidak bisa dibatalkan.") },
            confirmButton = { TextButton({ deleting = null; op { fs.delete(f) } }) { Text("Hapus") } },
            dismissButton = { TextButton({ deleting = null }) { Text("Batal") } })
    }
}
