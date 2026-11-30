package kz.sitetracker.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kz.sitetracker.data.remote.OpenMeteoApi

/** The same sites as in Task 3, now with coordinates so their weather can be requested. */
class SiteRepository {

    private val sites = listOf(
        Site(1, "Central Tower", "12 Abay Ave", City.ALMATY, SiteStatus.ACTIVE, 43.2389, 76.8897),
        Site(2, "North Plant", "5 Lenin St", City.ASTANA, SiteStatus.ACTIVE, 51.1694, 71.4491),
        Site(3, "Southern Hub", "41 Tauke Khan Ave", City.SHYMKENT, SiteStatus.UNDER_CONSTRUCTION, 42.3417, 69.5901),
        Site(4, "Old Depot", "7 Zhandosov St", City.ALMATY, SiteStatus.DECOMMISSIONED, 43.2220, 76.8512),
        Site(5, "Roof Antenna 17", "", City.KARAGANDA, SiteStatus.INACTIVE, 49.8047, 73.1094),
        Site(6, "Steppe Relay", "Aktobe ring road, km 14", City.AKTOBE, SiteStatus.ACTIVE, 50.2839, 57.1670),
        Site(7, "Medeu Mast", "Medeu gorge", City.ALMATY, SiteStatus.ACTIVE, 43.1575, 77.0590)
    )

    fun getAll(): List<Site> = sites

    fun get(id: Int): Site? = sites.firstOrNull { it.id == id }
}

/**
 * Loads live weather for sites from Open-Meteo.
 * Functions are `suspend` and switch to [ioDispatcher], so callers (ViewModels) never block the main thread.
 * Errors are not swallowed here: they propagate to the ViewModel, which turns them into an error UI state.
 */
class ConditionsRepository(
    private val api: OpenMeteoApi,
    private val siteRepository: SiteRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    /** Requests all sites in parallel (one coroutine per site) and waits for every response. */
    suspend fun loadAll(): List<SiteConditions> = withContext(ioDispatcher) {
        coroutineScope {
            siteRepository.getAll()
                .map { site -> async { fetch(site) } }
                .awaitAll()
        }
    }

    suspend fun load(siteId: Int): SiteConditions = withContext(ioDispatcher) {
        val site = siteRepository.get(siteId) ?: throw SiteNotFoundException(siteId)
        fetch(site)
    }

    private suspend fun fetch(site: Site): SiteConditions =
        api.getForecast(latitude = site.latitude, longitude = site.longitude).toSiteConditions(site)
}

class SiteNotFoundException(id: Int) : Exception("Site #$id was not found")
