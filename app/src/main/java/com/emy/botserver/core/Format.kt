package com.emy.botserver.core

import java.util.Locale

object Format {
    fun bytes(v: Long): String {
        if (v < 1024) return "$v B"
        val units = arrayOf("KB", "MB", "GB", "TB")
        var x = v.toDouble()
        var i = -1
        do { x /= 1024; i++ } while (x >= 1024 && i < units.lastIndex)
        return String.format(Locale.US, if (x >= 100) "%.0f %s" else "%.1f %s", x, units[i])
    }

    /** Durasi ringkas berbahasa Indonesia: h=hari, j=jam, m=menit, d=detik. */
    fun duration(ms: Long): String {
        val s = (ms / 1000).coerceAtLeast(0)
        val d = s / 86400
        val h = (s % 86400) / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return when {
            d > 0 -> "${d}h ${h}j"
            h > 0 -> "${h}j ${m}m"
            m > 0 -> "${m}m ${sec}d"
            else -> "${sec}d"
        }
    }
}
