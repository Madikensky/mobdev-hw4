package kz.sitetracker.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kz.sitetracker.data.ConditionsRepository
import kz.sitetracker.data.SiteConditions
import kz.sitetracker.data.WorkSafety
import kz.sitetracker.data.toUserMessage
import java.time.LocalDateTime

data class ConditionsOverview(
    val sites: List<SiteConditions>,
    val loadedAt: LocalDateTime
) {
    fun count(safety: WorkSafety) = sites.count { it.current.safety == safety }
}

class ConditionsViewModel(
    private val repository: ConditionsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<ConditionsOverview>>(UiState.Loading)
    val uiState: StateFlow<UiState<ConditionsOverview>> = _uiState.asStateFlow()

    private val _safetyFilter = MutableStateFlow<WorkSafety?>(null)
    val safetyFilter: StateFlow<WorkSafety?> = _safetyFilter.asStateFlow()

    /** One-time message (e.g. refresh failed while old data is on screen). */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    /** Full load: shows the loading indicator, then success or error. Used on start and by "Retry". */
    fun load() {
        loadJob?.cancel()
        _uiState.value = UiState.Loading
        loadJob = viewModelScope.launch {
            _uiState.value = try {
                UiState.Success(ConditionsOverview(repository.loadAll(), LocalDateTime.now()))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UiState.Error(e.toUserMessage())
            }
        }
    }

    /** Pull-to-refresh: keeps the current list visible; on failure keeps it and shows a message. */
    fun refresh() {
        val current = _uiState.value as? UiState.Success ?: return load()
        if (current.isRefreshing) return
        _uiState.value = current.copy(isRefreshing = true)
        loadJob = viewModelScope.launch {
            try {
                _uiState.value = UiState.Success(ConditionsOverview(repository.loadAll(), LocalDateTime.now()))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = current.copy(isRefreshing = false)
                _message.value = e.toUserMessage()
            }
        }
    }

    fun onSafetyFilterChange(safety: WorkSafety?) = _safetyFilter.update { safety }

    fun onMessageShown() = _message.update { null }
}
