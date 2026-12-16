package com.emy.botserver.runtime

import android.content.Context
import androidx.compose.runtime.*
import com.emy.botserver.filemanager.SafeFs
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.io.File

class Script(val dir: File) {
    val logs = mutableStateListOf<String>()
    var running by mutableStateOf(false)
    var process: Process? = null
    var job: Job? = null
}

/** Satu proses Node.js per folder di bots/. Dipakai dari main thread. */
object ScriptRunner {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val scripts = mutableMapOf<String, Script>()
    private val token = Regex("\\d{6,}:[A-Za-z0-9_-]{30,}")
    private val _needed = MutableStateFlow(false)
    val needed: StateFlow<Boolean> = _needed

    private fun prefs(c: Context) = c.getSharedPreferences("scripts", Context.MODE_PRIVATE)
    fun get(dir: File) = scripts.getOrPut(dir.name) { Script(dir) }
    fun autoRestart(c: Context, s: Script) = prefs(c).getBoolean("auto_${s.dir.name}", true)
    fun setAutoRestart(c: Context, s: Script, on: Boolean) = prefs(c).edit().putBoolean("auto_${s.dir.name}", on).apply()

    fun hasActive(c: Context) = prefs(c).all.keys.any { it.startsWith("run_") }

    fun restore(c: Context) {
        prefs(c).all.keys.filter { it.startsWith("run_") }.forEach {
            val dir = c.filesDir.resolve("bots/" + it.removePrefix("run_"))
            if (dir.isDirectory) start(c, get(dir)) else prefs(c).edit().remove(it).apply()
        }
        refresh()
    }

    private fun refresh() { _needed.value = scripts.values.any { it.job?.isActive == true } }

    private fun log(s: Script, line: String) {
        s.logs.add(token.replace(line, "[token]").take(2000))
        if (s.logs.size > 600) s.logs.removeRange(0, s.logs.size - 600)
    }

    private fun entry(dir: File): String? {
        val main = runCatching { org.json.JSONObject(dir.resolve("package.json").readText()).optString("main") }.getOrDefault("")
        return listOf(main, "index.js", "bot.js", "main.js").firstOrNull { it.isNotEmpty() && dir.resolve(it).isFile }
    }

    fun start(c: Context, s: Script) {
        val file = entry(s.dir) ?: return log(s, "[app] File utama tidak ditemukan (package.json main, index.js, bot.js, main.js)")
        val args = if (s.dir.resolve(".env").isFile) listOf("--env-file=.env", file) else listOf(file)
        prefs(c).edit().putBoolean("run_${s.dir.name}", true).apply()
        launch(c, s, args, supervised = true)
    }

    fun install(c: Context, s: Script) {
        val npm = c.filesDir.resolve("npm-11")
        launch(c, s, listOf(npm.resolve("bin/npm-cli.js").path, "install", "--omit=dev", "--ignore-scripts", "--no-audit"), false) {
            if (!npm.resolve(".ready").exists()) {
                npm.deleteRecursively()
                SafeFs(npm).unzip(c.assets.open("npm.zip"), npm) {}
                npm.resolve(".ready").createNewFile()
            }
        }
    }

    private fun launch(c: Context, s: Script, args: List<String>, supervised: Boolean, prepare: () -> Unit = {}) {
        if (s.job?.isActive == true) return
        val lib = c.applicationInfo.nativeLibraryDir
        s.job = scope.launch {
            var attempt = 0
            try {
                withContext(Dispatchers.IO) { prepare() }
                while (true) {
                    val began = System.currentTimeMillis()
                    val p = withContext(Dispatchers.IO) {
                        ProcessBuilder(listOf("$lib/libnodeexec.so") + args).directory(s.dir).redirectErrorStream(true).apply {
                            environment()["LD_LIBRARY_PATH"] = lib
                            environment()["HOME"] = s.dir.path
                            environment()["TMPDIR"] = c.cacheDir.path
                        }.start()
                    }
                    s.process = p
                    s.running = true
                    val exit = withContext(Dispatchers.IO) {
                        p.inputStream.bufferedReader().forEachLine { line -> scope.launch { log(s, line) } }
                        p.waitFor()
                    }
                    s.running = false
                    log(s, "[app] Proses selesai, kode $exit")
                    if (System.currentTimeMillis() - began > 60_000) attempt = 0
                    if (!supervised || exit == 0 || !autoRestart(c, s) || ++attempt > 5) break
                    log(s, "[app] Restart otomatis $attempt/5 dalam 5 detik")
                    delay(5_000)
                }
                if (supervised) prefs(c).edit().remove("run_${s.dir.name}").apply()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log(s, "[app] Gagal: ${e.message}")
                if (supervised) prefs(c).edit().remove("run_${s.dir.name}").apply()
            } finally {
                s.running = false
                scope.launch { refresh() }
            }
        }
        _needed.value = true
        androidx.core.content.ContextCompat.startForegroundService(c, android.content.Intent(c, com.emy.botserver.whatsapp.WaService::class.java))
    }

    fun stop(c: Context, s: Script) {
        prefs(c).edit().remove("run_${s.dir.name}").apply()
        s.job?.cancel()
        s.process?.destroy()
        s.running = false
        log(s, "[app] Dihentikan")
        scope.launch { s.job?.join(); refresh() }
    }
}
