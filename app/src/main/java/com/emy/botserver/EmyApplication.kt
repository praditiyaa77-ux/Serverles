package com.emy.botserver

import android.app.Application
import android.content.Context
import androidx.room.Room
import com.emy.botserver.database.AppDatabase
import com.emy.botserver.database.BotRepository
import com.emy.botserver.monitoring.SystemMetrics
import com.emy.botserver.security.SecretStore

/** Dependency container manual (cukup untuk skala proyek ini; tanpa framework DI). */
class AppContainer(context: Context) {
    val secrets = SecretStore(context)
    private val db = Room.databaseBuilder(context, AppDatabase::class.java, "emy_bot_server.db").build()
    val bots = BotRepository(db.botDao(), secrets)
    val wa = com.emy.botserver.whatsapp.WaManager(context)
    val metrics = SystemMetrics(context)
}

class EmyApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(applicationContext)
    }
}
