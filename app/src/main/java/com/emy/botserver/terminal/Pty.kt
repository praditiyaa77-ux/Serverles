package com.emy.botserver.terminal

object Pty {
    init { System.loadLibrary("emypty") }

    /** Mengembalikan [fd master, pid], atau null bila gagal. argv harus sudah memuat argv[0]. */
    @JvmStatic external fun start(cmd: String, argv: Array<String>, env: Array<String>, cwd: String, rows: Int, cols: Int): LongArray?
    @JvmStatic external fun resize(fd: Int, rows: Int, cols: Int)
    @JvmStatic external fun waitFor(pid: Int): Int
    @JvmStatic external fun kill(pid: Int, sig: Int)
}
