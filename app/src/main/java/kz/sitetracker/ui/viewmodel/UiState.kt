package kz.sitetracker.ui.viewmodel

/** The three states of a screen that shows data loaded from the network. */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>

    /** [isRefreshing] is true while new data is being loaded but the old data is still shown. */
    data class Success<T>(val data: T, val isRefreshing: Boolean = false) : UiState<T>

    data class Error(val message: String) : UiState<Nothing>
}
