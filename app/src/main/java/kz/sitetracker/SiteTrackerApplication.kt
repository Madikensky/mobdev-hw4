package kz.sitetracker

import android.app.Application
import kz.sitetracker.data.ConditionsRepository
import kz.sitetracker.data.SiteRepository
import kz.sitetracker.data.remote.NetworkModule

class AppContainer {
    private val api = NetworkModule.createOpenMeteoApi()
    val siteRepository = SiteRepository()
    val conditionsRepository = ConditionsRepository(api, siteRepository)
}

class SiteTrackerApplication : Application() {
    val container: AppContainer by lazy { AppContainer() }
}
