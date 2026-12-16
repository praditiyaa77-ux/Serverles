package com.emy.botserver.core

import com.emy.botserver.database.BotType

data class BotInput(
    val id: Long = 0,
    val name: String,
    val type: BotType,
    val token: String,
    val phoneNumberId: String,
    val autoRestart: Boolean,
    val maxRetries: String,
    val retryDelaySec: String,
)

/** Validasi input form bot. Mengembalikan map field -> pesan error (kosong = valid). */
object BotValidator {
    val TELEGRAM_TOKEN = Regex("^\\d{6,12}:[A-Za-z0-9_-]{30,}$")

    const val F_NAME = "name"
    const val F_TOKEN = "token"
    const val F_PHONE = "phone"
    const val F_RETRIES = "retries"
    const val F_DELAY = "delay"

    fun validate(i: BotInput, isEdit: Boolean): Map<String, String> {
        val e = linkedMapOf<String, String>()
        val name = i.name.trim()
        if (name.isEmpty()) e[F_NAME] = "Nama wajib diisi"
        else if (name.length > 40) e[F_NAME] = "Maksimal 40 karakter"

        val token = i.token.trim()
        val tokenRequired = !isEdit && i.type != BotType.WHATSAPP_WEB
        if (token.isEmpty()) {
            if (tokenRequired) e[F_TOKEN] = "Token wajib diisi"
        } else when (i.type) {
            BotType.TELEGRAM ->
                if (!TELEGRAM_TOKEN.matches(token)) e[F_TOKEN] = "Format token Telegram tidak valid"
            BotType.WHATSAPP_CLOUD ->
                if (token.length < 20) e[F_TOKEN] = "Access token terlalu pendek"
            BotType.WHATSAPP_WEB -> Unit
        }

        if (i.type == BotType.WHATSAPP_CLOUD) {
            val p = i.phoneNumberId.trim()
            if (p.isEmpty()) e[F_PHONE] = "Phone Number ID wajib diisi"
            else if (!p.all { it.isDigit() } || p.length !in 5..20) e[F_PHONE] = "Harus berupa angka (5-20 digit)"
        }

        val r = i.maxRetries.trim().toIntOrNull()
        if (r == null || r !in 0..10) e[F_RETRIES] = "Isi 0 sampai 10"
        val d = i.retryDelaySec.trim().toIntOrNull()
        if (d == null || d !in 5..3600) e[F_DELAY] = "Isi 5 sampai 3600 detik"
        return e
    }
}
