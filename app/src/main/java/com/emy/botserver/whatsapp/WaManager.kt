package com.emy.botserver.whatsapp

import android.content.Context
import com.emy.wa.Listener
import com.emy.wa.Session
import com.emy.wa.Wa
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class WaState(val status: String = "belum terhubung", val qr: String? = null, val code: String? = null, val busy: Boolean = false)

/** Satu sesi dan satu database terpisah per bot. Panggil dari main thread. */
class WaManager(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val states = mutableMapOf<Long, MutableStateFlow<WaState>>()
    private val sessions = mutableMapOf<Long, Session>()
    private val generation = mutableMapOf<Long, Int>()

    private val prefs = context.getSharedPreferences("wa_active", Context.MODE_PRIVATE)
    private val retries = mutableMapOf<Long, Int>()
    private val _needed = MutableStateFlow(false)
    val needed: StateFlow<Boolean> = _needed

    private fun linked() = prefs.all.keys.mapNotNull { it.toLongOrNull() }

    private fun refresh() {
        _needed.value = sessions.isNotEmpty() || linked().isNotEmpty() || states.values.any { it.value.busy }
    }

    /** Sambungkan ulang sesi yang sebelumnya tertaut, mis. setelah proses dimatikan sistem. */
    fun restore() {
        linked().filter { it !in sessions }.forEach { connect(it, "") }
        refresh()
    }

    fun state(id: Long): MutableStateFlow<WaState> = states.getOrPut(id) { MutableStateFlow(WaState()) }

    /** phone kosong = QR, selain itu pairing code. */
    fun start(id: Long, phone: String) {
        if (state(id).value.busy) return
        retries.remove(id)
        connect(id, phone)
        androidx.core.content.ContextCompat.startForegroundService(context, android.content.Intent(context, WaService::class.java))
    }

    private fun connect(id: Long, phone: String) {
        if (state(id).value.busy) return
        close(id)
        val gen = generation.getValue(id)
        state(id).value = WaState("menghubungkan", busy = true)
        refresh()
        fun post(change: (WaState) -> WaState) {
            scope.launch { if (generation[id] == gen) state(id).update(change) }
        }
        val listener = object : Listener {
            override fun onQR(code: String) = post { it.copy(status = "pindai QR", qr = code) }
            override fun onPairingCode(code: String) = post { it.copy(status = "masukkan kode di WhatsApp", code = code) }
            override fun onStatus(status: String) {
                scope.launch {
                    if (generation[id] != gen) return@launch
                    val ok = status == "connected" || status == "success"
                    state(id).update { if (ok) it.copy(status = status, qr = null, code = null) else it.copy(status = status) }
                    if (ok) {
                        retries.remove(id)
                        prefs.edit().putBoolean("$id", true).apply()
                    } else if (status == "logged out") {
                        stop(id)
                        state(id).value = WaState(status)
                    } else if (status == "timeout" || status.startsWith("err") || status.startsWith("pairing failed")) {
                        close(id)
                        state(id).value = WaState(status)
                    }
                    refresh()
                }
            }
        }
        scope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { Wa.start(db(id).absolutePath, phone, listener) } }
            result.onSuccess { if (generation[id] == gen) sessions[id] = it else it.stop() }
            if (generation[id] == gen) state(id).update {
                it.copy(busy = false, status = result.exceptionOrNull()?.let { e -> "gagal: ${e.message}" } ?: it.status)
            }
            refresh()
            // Retry terbatas, hanya untuk sesi yang pernah tertaut.
            val attempt = (retries[id] ?: 0) + 1
            if (result.isFailure && generation[id] == gen && prefs.contains("$id") && attempt <= 5) {
                retries[id] = attempt
                delay(30_000)
                if (generation[id] == gen) connect(id, "")
            }
        }
    }

    fun stop(id: Long) {
        prefs.edit().remove("$id").apply()
        close(id)
        refresh()
    }

    private fun close(id: Long) {
        generation[id] = (generation[id] ?: 0) + 1
        sessions.remove(id)?.stop()
        state(id).value = WaState()
    }

    fun remove(id: Long) {
        stop(id)
        listOf("", "-wal", "-shm", "-journal").forEach { java.io.File(db(id).path + it).delete() }
    }

    private fun db(id: Long) = context.filesDir.resolve("wa-$id.db")
}
