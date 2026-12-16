package com.emy.botserver.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.emy.botserver.AppContainer
import com.emy.botserver.core.BotInput
import com.emy.botserver.core.BotValidator
import com.emy.botserver.database.BotEntity
import com.emy.botserver.monitoring.SystemMetrics
import com.emy.botserver.process.BotState
import com.emy.botserver.process.BotStateRegistry
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class DashboardState(
    val bots: List<BotEntity> = emptyList(),
    val states: Map<Long, BotState> = emptyMap(),
    val metrics: SystemMetrics.Snapshot? = null,
) {
    val running get() = bots.count { states[it.id] == BotState.RUNNING }
}

class DashboardViewModel(c: AppContainer) : ViewModel() {
    val state: StateFlow<DashboardState> =
        combine(c.bots.observeAll(), BotStateRegistry.states, c.metrics.observe()) { b, s, m ->
            DashboardState(b, s, m)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardState())
}

class BotsViewModel(private val c: AppContainer) : ViewModel() {
    val bots: StateFlow<List<BotEntity>?> = c.bots.observeAll()
        .map<List<BotEntity>, List<BotEntity>?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    /** done(emptyMap) = sukses; selain itu map field->pesan ("form" = error umum). */
    fun save(input: BotInput, isEdit: Boolean, done: (Map<String, String>) -> Unit) {
        val errors = BotValidator.validate(input, isEdit)
        if (errors.isNotEmpty()) { done(errors); return }
        viewModelScope.launch {
            _saving.value = true
            val r = runCatching { c.bots.save(input) }
            _saving.value = false
            done(r.fold({ emptyMap() }, { mapOf("form" to (it.message ?: "Gagal menyimpan")) }))
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            runCatching { c.wa.remove(id); c.bots.delete(id) }
            BotStateRegistry.clear(id)
        }
    }

    fun hasToken(id: Long) = c.bots.hasToken(id)
}

class VmFactory(private val c: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(DashboardViewModel::class.java) -> DashboardViewModel(c)
        modelClass.isAssignableFrom(BotsViewModel::class.java) -> BotsViewModel(c)
        else -> error("ViewModel tidak dikenal: ${modelClass.name}")
    } as T
}
