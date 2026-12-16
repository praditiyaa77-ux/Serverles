package com.emy.botserver.database

import com.emy.botserver.core.BotInput
import com.emy.botserver.security.SecretStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class BotRepository(private val dao: BotDao, private val secrets: SecretStore) {
    fun observeAll(): Flow<List<BotEntity>> = dao.observeAll()

    /** Input sudah divalidasi oleh BotValidator. Token disimpan terenkripsi, bukan di Room. */
    suspend fun save(input: BotInput): Long = withContext(Dispatchers.IO) {
        val base = BotEntity(
            id = input.id,
            name = input.name.trim(),
            type = input.type,
            phoneNumberId = if (input.type == BotType.WHATSAPP_CLOUD) input.phoneNumberId.trim() else null,
            autoRestart = input.autoRestart,
            maxRetries = input.maxRetries.trim().toInt(),
            retryDelaySec = input.retryDelaySec.trim().toInt(),
        )
        val id = if (input.id == 0L) {
            dao.insert(base)
        } else {
            val existing = dao.get(input.id) ?: error("Bot tidak ditemukan")
            dao.update(base.copy(createdAt = existing.createdAt))
            input.id
        }
        val token = input.token.trim()
        if (input.type == BotType.WHATSAPP_WEB) secrets.remove(secretKey(id))
        else if (token.isNotEmpty()) secrets.put(secretKey(id), token)
        id
    }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        dao.delete(id)
        secrets.remove(secretKey(id))
    }

    fun hasToken(id: Long): Boolean = secrets.has(secretKey(id))

    private fun secretKey(id: Long) = "bot_$id"
}
