package kz.sitetracker.data

import kotlinx.coroutines.test.runTest
import kz.sitetracker.data.remote.NetworkModule
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class ConditionsRepositoryTest {

    private val server = MockWebServer()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.shutdown()

    private fun createRepository() = ConditionsRepository(
        api = NetworkModule.createOpenMeteoApi(server.url("/").toString()),
        siteRepository = SiteRepository(),
        ioDispatcher = kotlinx.coroutines.Dispatchers.IO
    )

    @Test
    fun loadParsesResponseIntoDomainModel() = runTest {
        server.enqueue(MockResponse().setBody(SAMPLE_JSON))

        val result = createRepository().load(siteId = 2)

        assertEquals("North Plant", result.site.name)
        assertEquals(-10.5, result.current.temperature, 0.001)
        assertEquals(WeatherKind.PARTLY_CLOUDY, result.current.kind)
        assertEquals(WorkSafety.SAFE, result.current.safety)
        assertEquals(2, result.forecast.size)
        assertEquals(LocalDate.of(2026, 11, 30), result.forecast[0].date)
        assertEquals(WeatherKind.SNOW, result.forecast[0].kind)
        assertEquals(WorkSafety.CAUTION, result.forecast[1].safety) // gusts 12 m/s

        val request = server.takeRequest()
        assertTrue(request.path!!.startsWith("/v1/forecast?latitude=51.1694&longitude=71.4491"))
    }

    @Test
    fun loadAllRequestsEverySite() = runTest {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) = MockResponse().setBody(SAMPLE_JSON)
        }

        val result = createRepository().loadAll()

        assertEquals(SiteRepository().getAll().map { it.id }, result.map { it.site.id })
        assertEquals(SiteRepository().getAll().size, server.requestCount)
    }

    @Test
    fun httpErrorReasonIsShownToUser() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(400)
                .setBody("""{"error":true,"reason":"Latitude must be in range of -90 to 90°."}""")
        )
        try {
            createRepository().load(1)
            fail("Expected an exception")
        } catch (e: Exception) {
            assertEquals(
                "Server rejected the request (400): Latitude must be in range of -90 to 90°.",
                e.toUserMessage()
            )
        }
    }

    @Test
    fun serverErrorGivesFriendlyMessage() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        try {
            createRepository().load(1)
            fail("Expected an exception")
        } catch (e: Exception) {
            assertEquals("The weather service is unavailable (503). Try again later.", e.toUserMessage())
        }
    }

    @Test
    fun unknownSiteFails() = runTest {
        try {
            createRepository().load(999)
            fail("Expected an exception")
        } catch (e: SiteNotFoundException) {
            assertEquals("Site #999 was not found", e.toUserMessage())
        }
    }

    private companion object {
        val SAMPLE_JSON = """
            {"latitude":51.14,"longitude":71.41,"timezone":"Asia/Almaty","elevation":356.0,
             "current_units":{"temperature_2m":"°C","wind_speed_10m":"m/s"},
             "current":{"time":"2026-11-30T19:00","interval":900,"temperature_2m":-10.5,
               "apparent_temperature":-15.9,"relative_humidity_2m":80,"precipitation":0.0,
               "weather_code":1,"wind_speed_10m":3.65,"wind_gusts_10m":6.9},
             "daily":{"time":["2026-11-30","2026-12-01"],"weather_code":[71,3],
               "temperature_2m_max":[-7.5,-8.8],"temperature_2m_min":[-11.1,-12.6],
               "precipitation_sum":[1.2,0.0],"wind_gusts_10m_max":[9.9,12.0]}}
        """.trimIndent()
    }
}
