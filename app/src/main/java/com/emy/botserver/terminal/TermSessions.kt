package com.emy.botserver.terminal

import androidx.compose.runtime.*
import com.emy.botserver.filemanager.SafeFs
import kotlinx.coroutines.*
import java.io.File

class TermSession(val home: File) {
    var cwd by mutableStateOf(home)
    val lines = mutableStateListOf<String>()
    val history = mutableListOf<String>()
    var running by mutableStateOf(false)
    private var process: Process? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private fun print(s: String) {
        lines.add(s.take(2000))
        if (lines.size > 1000) lines.removeRange(0, lines.size - 1000)
    }

    fun run(fs: SafeFs, cmd: String) {
        if (running || cmd.isBlank()) return
        history.add(cmd)
        print("$ $cmd")
        if (cmd == "cd" || cmd.startsWith("cd ")) {
            runCatching {
                val arg = cmd.removePrefix("cd").trim()
                val next = if (arg.isEmpty()) home else fs.resolve(cwd, arg)
                require(next.isDirectory) { "Bukan direktori" }
                cwd = next
            }.onFailure { print("cd: ${it.message}") }
            return
        }
        running = true
        scope.launch {
            try {
                val p = withContext(Dispatchers.IO) {
                    ProcessBuilder("/system/bin/sh", "-c", cmd).directory(cwd).redirectErrorStream(true)
                        .apply { environment()["HOME"] = home.path }.start()
                }
                process = p
                p.outputStream.close()
                withContext(Dispatchers.IO) {
                    p.inputStream.bufferedReader().useLines { seq ->
                        seq.forEach { line -> scope.launch { print(line) } }
                    }
                    p.waitFor()
                }.let { if (it != 0) print("[exit $it]") }
            } catch (e: Exception) {
                print("error: ${e.message}")
            } finally {
                running = false
                process = null
            }
        }
    }

    fun stop() { process?.destroy() }
}

object TermSessions {
    private val map = mutableMapOf<String, TermSession>()
    fun get(dir: File) = map.getOrPut(dir.path) { TermSession(dir) }
}
