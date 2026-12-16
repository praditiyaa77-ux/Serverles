package com.emy.botserver.linux

import android.content.Context
import android.system.Os
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class Launch(val cmd: String, val argv: List<String>, val env: List<String>, val cwd: String)

/** Linux userland: proot (dari jniLibs) + rootfs Alpine yang diunduh sekali dan diperiksa SHA-256. */
object LinuxRuntime {
    private const val BASE = "https://dl-cdn.alpinelinux.org/alpine/v3.21/releases/aarch64"
    private const val FILE = "alpine-minirootfs-3.21.3-aarch64.tar.gz"

    var status by mutableStateOf("")
    var busy by mutableStateOf(false)
    var installed by mutableStateOf(false)

    private fun lib(c: Context) = File(c.applicationInfo.nativeLibraryDir)
    fun rootfs(c: Context) = c.filesDir.resolve("linux/rootfs")
    fun hasBinaries(c: Context) = lib(c).resolve("libproot.so").exists() && lib(c).resolve("libproot-loader.so").exists()
    fun refresh(c: Context) { installed = rootfs(c).resolve(".ready").exists() }

    fun launch(c: Context): Launch {
        val l = lib(c).path
        val tmp = c.cacheDir.resolve("proot").apply { mkdirs() }
        val proot = "$l/libproot.so"
        val argv = listOf(
            proot, "--kill-on-exit", "--link2symlink", "-0", "-r", rootfs(c).path,
            "-b", "/dev", "-b", "/proc", "-b", "/sys", "-w", "/root", "/bin/sh", "-l",
        )
        val env = listOf(
            "HOME=/root", "USER=root", "TERM=xterm-256color", "LANG=C.UTF-8", "TMPDIR=/tmp",
            "PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin",
            "PROOT_LOADER=$l/libproot-loader.so", "PROOT_TMP_DIR=${tmp.path}", "LD_LIBRARY_PATH=$l",
        )
        return Launch(proot, argv, env, c.filesDir.path)
    }

    suspend fun install(c: Context) = withContext(Dispatchers.IO) {
        if (busy) return@withContext
        busy = true
        try {
            val root = rootfs(c)
            root.deleteRecursively(); root.mkdirs()
            val tmp = File(c.cacheDir, FILE)
            status = "Mengambil checksum..."
            val expected = fetchText("$BASE/$FILE.sha256").trim().substringBefore(' ')
            require(expected.length == 64) { "Checksum tidak valid" }
            status = "Mengunduh rootfs..."
            download("$BASE/$FILE", tmp)
            status = "Memeriksa checksum..."
            check(sha256(tmp).equals(expected, true)) { "Checksum tidak cocok" }
            status = "Mengekstrak..."
            extract(tmp, root)
            configure(root)
            root.resolve(".ready").createNewFile()
            tmp.delete()
            status = "Selesai"
        } catch (e: Exception) {
            status = "Gagal: ${e.message}"
            rootfs(c).deleteRecursively()
        } finally {
            busy = false
            refresh(c)
        }
    }

    private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000; readTimeout = 30_000
        check(responseCode == 200) { "HTTP $responseCode" }
    }

    private fun fetchText(url: String) = open(url).inputStream.use { it.readBytes().decodeToString() }

    private fun download(url: String, to: File) {
        open(url).inputStream.use { i -> to.outputStream().use { o -> i.copyTo(o) } }
    }

    private fun sha256(f: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { i -> val b = ByteArray(64 * 1024); while (true) { val n = i.read(b); if (n < 0) break; md.update(b, 0, n) } }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun inside(base: String, f: File) = f.canonicalPath.let { it == base || it.startsWith("$base/") }

    private fun extract(tgz: File, root: File) {
        val base = root.canonicalPath
        TarArchiveInputStream(GzipCompressorInputStream(tgz.inputStream().buffered())).use { tar ->
            var n = 0
            while (true) {
                val e = tar.nextTarEntry ?: break
                require(++n <= 20_000) { "Terlalu banyak entri" }
                val name = e.name.removePrefix("./").trimEnd('/')
                if (name.isEmpty() || name == ".") continue
                require(!name.startsWith("/") && name.split('/').none { it == ".." }) { "Path tidak aman: $name" }
                val out = File(root, name)
                out.parentFile!!.mkdirs()
                require(inside(base, out.parentFile!!)) { "Path di luar rootfs: $name" }
                when {
                    e.isDirectory -> out.mkdirs()
                    e.isSymbolicLink -> { out.delete(); Os.symlink(e.linkName, out.path) }
                    e.isLink -> {
                        val src = File(root, e.linkName.removePrefix("./"))
                        require(inside(base, src)) { "Hardlink tidak aman: $name" }
                        src.copyTo(out, true)
                    }
                    e.isFile -> { out.delete(); out.outputStream().use { tar.copyTo(it) } }
                    else -> continue
                }
                if (!e.isSymbolicLink) Os.chmod(out.path, (e.mode and 0xFFF) or (if (e.isDirectory) 0x1C0 else 0x180))
            }
        }
    }

    private fun configure(root: File) {
        root.resolve("etc/resolv.conf").apply { parentFile!!.mkdirs() }.writeText("nameserver 1.1.1.1\nnameserver 8.8.8.8\n")
        root.resolve("etc/hosts").writeText("127.0.0.1 localhost\n::1 localhost\n")
        root.resolve("etc/profile.d").mkdirs()
        root.resolve("etc/profile.d/emy.sh").writeText("export PS1='\\u@emy:\\w \\$ '\n")
        root.resolve("root").mkdirs()
        root.resolve("tmp").mkdirs()
    }
}
