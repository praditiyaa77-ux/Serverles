package com.emy.botserver.terminal

import androidx.compose.runtime.*

/**
 * Emulator minimal: teks polos, \r \n \b \t, hapus baris (K), hapus layar (J), geser kursor (C D G), hapus karakter (P).
 * Warna dan layar penuh (nano, vim) belum didukung. Dipanggil dari main thread.
 */
class TermBuffer(private val max: Int = 2000) {
    val lines = mutableStateListOf("")
    var tick by mutableIntStateOf(0)
        private set
    private val sb = StringBuilder()
    private var col = 0
    private var state = 0 // 0 biasa, 1 setelah ESC, 2 CSI, 3 OSC, 4 ESC di dalam OSC
    private val csi = StringBuilder()

    fun feed(text: String) {
        for (ch in text) put(ch)
        commit()
        if (lines.size > max) lines.removeRange(0, lines.size - max)
        tick++
    }

    fun clear() { sb.setLength(0); col = 0; lines.clear(); lines.add(""); tick++ }

    private fun commit() { lines[lines.lastIndex] = sb.toString() }

    private fun newline() { commit(); lines.add(""); sb.setLength(0); col = 0 }

    private fun put(ch: Char) {
        when (state) {
            1 -> { state = when (ch) { '[' -> { csi.setLength(0); 2 }; ']' -> 3; else -> 0 }; return }
            2 -> { if (ch in '@'..'~') { csiDone(ch); state = 0 } else csi.append(ch); return }
            3 -> { if (ch == '\u0007') state = 0 else if (ch == '\u001b') state = 4; return }
            4 -> { state = 0; return }
        }
        when (ch) {
            '\u001b' -> state = 1
            '\n' -> newline()
            '\r' -> col = 0
            '\b' -> col = (col - 1).coerceAtLeast(0)
            '\t' -> repeat(8 - col % 8) { write(' ') }
            else -> if (ch >= ' ') write(ch)
        }
    }

    private fun write(ch: Char) {
        while (sb.length < col) sb.append(' ')
        if (col < sb.length) sb.setCharAt(col, ch) else sb.append(ch)
        col++
    }

    private fun csiDone(final: Char) {
        val n = csi.toString().trimStart('?').substringBefore(';').toIntOrNull()
        when (final) {
            'K' -> when (n ?: 0) { 0 -> if (col < sb.length) sb.setLength(col); else -> { sb.setLength(0); col = 0 } }
            'J' -> if (n == 2 || n == 3) { sb.setLength(0); col = 0; lines.clear(); lines.add("") }
            'C' -> col += n ?: 1
            'D' -> col = (col - (n ?: 1)).coerceAtLeast(0)
            'G' -> col = ((n ?: 1) - 1).coerceAtLeast(0)
            'P' -> if (col < sb.length) sb.delete(col, minOf(sb.length, col + (n ?: 1)))
        }
    }
}
