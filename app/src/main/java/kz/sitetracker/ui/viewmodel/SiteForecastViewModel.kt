package kz.sitetracker.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kz.sitetracker.data.ConditionsRepository
import kz.sitetracker.data.SiteConditions
import kz.sitetracker.data.toUserMessage

class SiteForecastViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: ConditionsRepository
) : ViewModel() {

    private val siteId: Int = checkNotNull(savedStateHandle["siteId"])

    private val _uiState = MutableStateFlow<UiState<SiteConditions>>(UiState.Loading)
    val uiState: StateFlow<UiState<SiteConditions>> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    fun load() {
        loadJob?.cancel()
        _uiState.value = UiState.Loading
        loadJob = viewModelScope.launch {
            _uiState.value = try {
                UiState.Success(repository.load(siteId))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UiState.Error(e.toUserMessage())
            }
        }
    }
}
