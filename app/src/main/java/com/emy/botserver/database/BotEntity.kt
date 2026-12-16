package com.emy.botserver.database

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class BotType(val label: String) {
    TELEGRAM("Telegram"),
    WHATSAPP_CLOUD("WhatsApp Cloud API"),
    WHATSAPP_WEB("WhatsApp Web"),
}

/** Token/credential TIDAK disimpan di sini; lihat SecretStore (kunci "bot_<id>"). */
@Entity(tableName = "bots")
data class BotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: BotType,
    val phoneNumberId: String? = null,
    val autoRestart: Boolean = true,
    val maxRetries: Int = 3,
    val retryDelaySec: Int = 10,
    val createdAt: Long = System.currentTimeMillis(),
)
