package com.emy.botserver.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emy.botserver.R
import com.emy.botserver.core.BotInput
import com.emy.botserver.core.BotValidator
import com.emy.botserver.database.BotEntity
import com.emy.botserver.database.BotType
import com.emy.botserver.process.BotState
import com.emy.botserver.process.BotStateRegistry
import com.emy.botserver.ui.*
import com.emy.botserver.ui.theme.EmyColors

@Composable
fun BotsScreen(vm: BotsViewModel, onPair: (Long) -> Unit) {
    val bots by vm.bots.collectAsStateWithLifecycle()
    val states by BotStateRegistry.states.collectAsStateWithLifecycle()
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<BotEntity?>(null) }
    var deleting by remember { mutableStateOf<BotEntity?>(null) }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Manajemen Bot", actions = {
            IconButton(onClick = { editing = null; showEditor = true }) { Ic(R.drawable.ic_plus, "Tambah bot") }
        })
        when {
            bots == null -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            bots!!.isEmpty() -> Column(Modifier.padding(16.dp)) {
                Panel(Modifier.fillMaxWidth()) {
                    Text("Belum ada bot", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Tambahkan bot Telegram atau WhatsApp dengan tombol + di kanan atas. Token disimpan terenkripsi di Android Keystore.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(bots!!, key = { it.id }) { bot ->
                    val st = states[bot.id] ?: BotState.STOPPED
                    Panel(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusDot(stateColor(st))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(bot.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${bot.type.label} - ${st.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    if (bot.autoRestart) "Auto restart: maks ${bot.maxRetries}x, jeda ${bot.retryDelaySec} d" else "Auto restart: mati",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (bot.type == BotType.WHATSAPP_WEB) TextButton(onClick = { onPair(bot.id) }) { Text("Tautkan") }
                            IconButton(onClick = { editing = bot; showEditor = true }) { Ic(R.drawable.ic_edit, "Edit ${bot.name}") }
                            IconButton(onClick = { deleting = bot }) { Ic(R.drawable.ic_trash, "Hapus ${bot.name}", tint = EmyColors.Red) }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) BotEditorDialog(vm, editing, onDismiss = { showEditor = false })

    deleting?.let { bot ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Hapus bot?") },
            text = { Text("\"${bot.name}\" beserta token tersimpannya akan dihapus permanen.") },
            confirmButton = {
                TextButton(onClick = { vm.delete(bot.id); deleting = null }) { Text("Hapus", color = EmyColors.Red) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Batal") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BotEditorDialog(vm: BotsViewModel, initial: BotEntity?, onDismiss: () -> Unit) {
    val isEdit = initial != null
    val saving by vm.saving.collectAsStateWithLifecycle()
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var type by remember { mutableStateOf(initial?.type ?: BotType.TELEGRAM) }
    var token by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(initial?.phoneNumberId ?: "") }
    var auto by remember { mutableStateOf(initial?.autoRestart ?: true) }
    var retries by remember { mutableStateOf((initial?.maxRetries ?: 3).toString()) }
    var delaySec by remember { mutableStateOf((initial?.retryDelaySec ?: 10).toString()) }
    var errors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    fun field(k: String) = errors[k]

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(if (isEdit) "Edit bot" else "Tambah bot") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    name, { name = it }, label = { Text("Nama") }, singleLine = true,
                    isError = field(BotValidator.F_NAME) != null,
                    supportingText = field(BotValidator.F_NAME)?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!isEdit) {
                    Text("Tipe", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BotType.entries.forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                }
                if (type != BotType.WHATSAPP_WEB) {
                    OutlinedTextField(
                        token, { token = it },
                        label = { Text(if (type == BotType.TELEGRAM) "Bot token" else "Access token") },
                        placeholder = { if (isEdit) Text("Kosongkan untuk tetap memakai token lama") },
                        singleLine = true, visualTransformation = PasswordVisualTransformation(),
                        isError = field(BotValidator.F_TOKEN) != null,
                        supportingText = field(BotValidator.F_TOKEN)?.let { { Text(it) } },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (type == BotType.WHATSAPP_CLOUD) {
                    OutlinedTextField(
                        phone, { phone = it }, label = { Text("Phone Number ID") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = field(BotValidator.F_PHONE) != null,
                        supportingText = field(BotValidator.F_PHONE)?.let { { Text(it) } },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (type == BotType.WHATSAPP_WEB) {
                    Text(
                        "Mode WhatsApp Web memakai pairing QR dan belum diimplementasikan (tahap 6). Konfigurasi tetap bisa disimpan.",
                        style = MaterialTheme.typography.bodySmall, color = EmyColors.Yellow,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Auto restart", Modifier.weight(1f))
                    Switch(auto, { auto = it })
                }
                if (auto) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        retries, { retries = it }, label = { Text("Maks retry") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = field(BotValidator.F_RETRIES) != null,
                        supportingText = field(BotValidator.F_RETRIES)?.let { { Text(it) } },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        delaySec, { delaySec = it }, label = { Text("Jeda (detik)") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = field(BotValidator.F_DELAY) != null,
                        supportingText = field(BotValidator.F_DELAY)?.let { { Text(it) } },
                        modifier = Modifier.weight(1f),
                    )
                }
                field("form")?.let { Text(it, color = EmyColors.Red, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(enabled = !saving, onClick = {
                val input = BotInput(initial?.id ?: 0, name, type, token, phone, auto, retries, delaySec)
                vm.save(input, isEdit) { result -> if (result.isEmpty()) onDismiss() else errors = result }
            }) {
                if (saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Simpan")
            }
        },
        dismissButton = { TextButton(enabled = !saving, onClick = onDismiss) { Text("Batal") } },
    )
}
