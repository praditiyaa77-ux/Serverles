package com.emy.botserver.whatsapp

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.emy.botserver.EmyApplication
import com.emy.botserver.MainActivity
import com.emy.botserver.R
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.combine

class WaService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var watcher: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel("wa", "Koneksi WhatsApp", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val note = NotificationCompat.Builder(this, "wa")
            .setSmallIcon(R.drawable.ic_bot)
            .setContentTitle("Emy Bot Server")
            .setContentText("Bot sedang berjalan")
            .setContentIntent(open)
            .setOngoing(true)
            .build()
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, 1, note, type)
        val wa = (application as EmyApplication).container.wa
        wa.restore()
        com.emy.botserver.runtime.ScriptRunner.restore(applicationContext)
        watcher?.cancel()
        watcher = scope.launch { combine(wa.needed, com.emy.botserver.runtime.ScriptRunner.needed) { a, b -> a || b }.collect { if (!it) stopSelf() } }
        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
