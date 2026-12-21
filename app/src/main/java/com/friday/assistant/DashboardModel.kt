package com.friday.assistant

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.friday.assistant.domain.Action
import com.friday.assistant.domain.Preferences
import com.friday.assistant.speech.*
import com.friday.assistant.platform.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class DashboardModel(app: Application) : AndroidViewModel(app) {
    val settings = SettingsStore(app)
    internal val lab = VoiceLab(viewModelScope, WhisperEngine(app.assets), PhoneInput(app))
    val typed = MutableStateFlow("")
    val analyzed = MutableStateFlow<String?>(null)

    fun store(value: Preferences) {
        notice(if (settings.save(getApplication(), value)) "" else "Unlock to change settings")
    }

    fun clear() {
        lab.cancel(clear = true)
        typed.value = ""
        analyzed.value = null
        notice("")
    }

    override fun onCleared() { clear() }
    private val diagnostics: Diagnostics = AndroidDiagnostics(app)
    private val snapshot = MutableStateFlow<Snapshot?>(null)
    val data = snapshot.asStateFlow()
    private val feedback = MutableStateFlow("")
    val message = feedback.asStateFlow()
    private var refreshJob: Job? = null

    fun refresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            try {
                snapshot.value = withContext(Dispatchers.IO) { diagnostics.read() }
            } catch (_: RuntimeException) {
                ensureActive()
                snapshot.value = null
                feedback.value = "Check failed. Tap Refresh to retry."
            }
        }
    }

    fun send(session: Session, action: Action) {
        viewModelScope.launch {
            feedback.value = withContext(Dispatchers.IO) { diagnostics.dispatch(session, action) }
            refresh()
        }
    }

    fun notice(text: String) { feedback.value = text }
}
