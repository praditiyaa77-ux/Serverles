package com.emy.botserver.filemanager

import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.*

/** Semua path dibatasi di dalam root. */
class SafeFs(root: File) {
    val root: File = root.apply { mkdirs() }.canonicalFile

    fun resolve(base: File, path: String): File {
        val f = File(base, path).canonicalFile
        require(f == root || f.path.startsWith(root.path + File.separator)) { "Path di luar direktori yang diizinkan" }
        return f
    }

    fun delete(f: File) {
        require(resolve(root, f.relativeTo(root).path) != root) { "Root tidak boleh dihapus" }
        check(f.deleteRecursively()) { "Gagal menghapus" }
    }

    fun transfer(src: File, target: String, move: Boolean) {
        val dst = resolve(root, target)
        require(!dst.exists()) { "Tujuan sudah ada" }
        require(!dst.path.startsWith(src.path + File.separator)) { "Tujuan ada di dalam sumber" }
        if (move) check(src.renameTo(dst)) { "Gagal memindahkan" } else check(src.copyRecursively(dst)) { "Gagal menyalin" }
    }

    fun unzip(input: InputStream, dir: File, progress: (Int) -> Unit) {
        var total = 0L
        var count = 0
        val buf = ByteArray(64 * 1024)
        ZipInputStream(input).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                require(++count <= 5000) { "Terlalu banyak entri ZIP" }
                val out = resolve(dir, e.name)
                if (e.isDirectory) out.mkdirs() else {
                    require(!out.exists()) { "Berkas sudah ada: ${e.name}" }
                    out.parentFile?.mkdirs()
                    out.outputStream().use { o ->
                        while (true) {
                            val n = zip.read(buf)
                            if (n < 0) break
                            total += n
                            require(total <= 200L * 1024 * 1024) { "Isi ZIP melebihi 200 MB" }
                            o.write(buf, 0, n)
                        }
                    }
                }
                progress(count)
            }
        }
        require(count > 0) { "ZIP kosong atau tidak valid" }
    }

    fun zip(dir: File, output: OutputStream, progress: (Int) -> Unit) {
        var count = 0
        ZipOutputStream(output).use { z ->
            dir.walkTopDown().filter { it.isFile && it.canonicalFile.path.startsWith(root.path) }.forEach {
                z.putNextEntry(ZipEntry(it.relativeTo(dir).invariantSeparatorsPath))
                it.inputStream().use { s -> s.copyTo(z) }
                z.closeEntry()
                progress(++count)
            }
        }
    }
}
