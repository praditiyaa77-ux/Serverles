package com.emy.botserver.terminal

import android.content.Context
import android.os.ParcelFileDescriptor
import androidx.compose.runtime.*
import com.emy.botserver.linux.LinuxRuntime
import kotlinx.coroutines.*
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStreamReader
import java.util.concurrent.Executors

/** Satu shell Linux (proot) di atas PTY. Bertahan selama proses aplikasi hidup. */
class PtySession {
    val screen = TermBuffer()
    var running by mutableStateOf(false)
        private set
    private var pfd: ParcelFileDescriptor? = null
    private var out: FileOutputStream? = null
    private var pid = 0
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writer = Executors.newSingleThreadExecutor().asCoroutineDispatcher()

    fun start(c: Context, rows: Int, cols: Int) {
        if (running) return
        val l = LinuxRuntime.launch(c.applicationContext)
        val r = Pty.start(l.cmd, l.argv.toTypedArray(), l.env.toTypedArray(), l.cwd, rows, cols)
        if (r == null) { screen.feed("[app] Gagal membuka PTY\r\n"); return }
        val p = ParcelFileDescriptor.adoptFd(r[0].toInt())
        pfd = p
        pid = r[1].toInt()
        out = FileOutputStream(p.fileDescriptor)
        running = true
        scope.launch {
            val reader = InputStreamReader(FileInputStream(p.fileDescriptor), Charsets.UTF_8)
            val buf = CharArray(4096)
            try {
                while (true) {
                    val n = reader.read(buf)
                    if (n < 0) break
                    val s = String(buf, 0, n)
                    withContext(Dispatchers.Main) { screen.feed(s) }
                }
            } catch (_: IOException) { /* EIO saat anak selesai */ }
            val code = Pty.waitFor(pid)
            withContext(Dispatchers.Main) {
                screen.feed("\r\n[proses selesai, kode $code]\r\n")
                running = false
            }
            runCatching { p.close() }
        }
    }

    fun write(s: String) {
        val o = out ?: return
        scope.launch(writer) { runCatching { o.write(s.toByteArray()); o.flush() } }
    }

    fun resize(rows: Int, cols: Int) {
        val f = pfd ?: return
        if (running) Pty.resize(f.fd, rows, cols)
    }

    fun stop() { if (running) Pty.kill(pid, 9) }
}

object LinuxSessions { val main = PtySession() }
