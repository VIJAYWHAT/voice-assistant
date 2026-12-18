package com.friday.assistant

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.friday.assistant.domain.Action
import com.friday.assistant.platform.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class DashboardModel(app: Application) : AndroidViewModel(app) {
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
        feedback.value = diagnostics.dispatch(session, action)
        refresh()
    }

    fun notice(text: String) { feedback.value = text }
}
