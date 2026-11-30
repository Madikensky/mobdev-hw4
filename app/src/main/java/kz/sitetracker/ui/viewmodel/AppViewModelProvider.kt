package kz.sitetracker.ui.viewmodel

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kz.sitetracker.AppContainer
import kz.sitetracker.SiteTrackerApplication

object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            ConditionsViewModel(container().conditionsRepository)
        }
        initializer {
            SiteForecastViewModel(createSavedStateHandle(), container().conditionsRepository)
        }
    }
}

private fun CreationExtras.container(): AppContainer =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SiteTrackerApplication).container
