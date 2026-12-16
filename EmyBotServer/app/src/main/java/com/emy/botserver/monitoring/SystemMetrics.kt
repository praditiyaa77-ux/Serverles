package com.emy.botserver.monitoring

import android.app.ActivityManager
import android.content.Context
import android.os.Debug
import android.os.Process
import android.os.SystemClock
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

/**
 * Metrik nyata dari proses aplikasi ini.
 * Catatan: sejak Android 8, CPU sistem (/proc/stat) tidak bisa dibaca aplikasi biasa,
 * jadi CPU yang ditampilkan adalah penggunaan CPU PROSES APLIKASI ini saja (dinormalisasi per core).
 */
class SystemMetrics(private val context: Context) {
    data class Snapshot(
        val appRamBytes: Long,
        val deviceRamTotal: Long,
        val deviceRamFree: Long,
        val storageTotal: Long,
        val storageFree: Long,
        val uptimeMs: Long,
        val appCpuPercent: Float?,
    )

    fun observe(intervalMs: Long = 2000): Flow<Snapshot> = flow {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        var lastCpu = Process.getElapsedCpuTime()
        var lastWall = SystemClock.elapsedRealtime()
        var first = true
        while (true) {
            val wallNow = SystemClock.elapsedRealtime()
            val cpuNow = Process.getElapsedCpuTime()
            val wall = wallNow - lastWall
            val pct = if (!first && wall > 0)
                ((cpuNow - lastCpu).toFloat() / wall / cores * 100f).coerceIn(0f, 100f) else null
            val mem = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
            val fs = StatFs(context.filesDir.path)
            emit(
                Snapshot(
                    appRamBytes = Debug.getPss() * 1024L,
                    deviceRamTotal = mem.totalMem,
                    deviceRamFree = mem.availMem,
                    storageTotal = fs.totalBytes,
                    storageFree = fs.availableBytes,
                    uptimeMs = SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime(),
                    appCpuPercent = pct,
                )
            )
            first = false
            lastCpu = cpuNow
            lastWall = wallNow
            delay(intervalMs)
        }
    }.flowOn(Dispatchers.Default)
}
