package com.emy.botserver.process

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class BotState(val label: String) {
    STOPPED("Berhenti"), STARTING("Memulai"), RUNNING("Aktif"), ERROR("Error")
}

/** Status runtime bot (in-memory). Diisi oleh process manager pada tahap 4-5; bot tanpa entri = STOPPED. */
object BotStateRegistry {
    private val _states = MutableStateFlow<Map<Long, BotState>>(emptyMap())
    val states: StateFlow<Map<Long, BotState>> = _states.asStateFlow()

    fun set(botId: Long, state: BotState) = _states.update { it + (botId to state) }
    fun clear(botId: Long) = _states.update { it - botId }
}
