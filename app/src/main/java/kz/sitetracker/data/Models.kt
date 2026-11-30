package kz.sitetracker.data

import java.time.LocalDate
import java.time.LocalDateTime

enum class City(val title: String) {
    ALMATY("Almaty"),
    ASTANA("Astana"),
    SHYMKENT("Shymkent"),
    KARAGANDA("Karaganda"),
    AKTOBE("Aktobe")
}

enum class SiteStatus(val title: String) {
    ACTIVE("Active"),
    INACTIVE("Inactive"),
    UNDER_CONSTRUCTION("Under construction"),
    DECOMMISSIONED("Decommissioned")
}

data class Site(
    val id: Int,
    val name: String,
    val address: String,
    val city: City,
    val status: SiteStatus,
    val latitude: Double,
    val longitude: Double
)

/** Simplified groups of WMO weather codes returned by Open-Meteo in `weather_code`. */
enum class WeatherKind(val title: String, val emoji: String) {
    CLEAR("Clear", "☀️"),
    PARTLY_CLOUDY("Partly cloudy", "⛅"),
    OVERCAST("Overcast", "☁️"),
    FOG("Fog", "🌫️"),
    DRIZZLE("Drizzle", "🌦️"),
    FREEZING_RAIN("Freezing rain", "🧊"),
    RAIN("Rain", "🌧️"),
    SNOW("Snow", "🌨️"),
    THUNDERSTORM("Thunderstorm", "⛈️"),
    UNKNOWN("Unknown", "❔");

    companion object {
        fun fromCode(code: Int): WeatherKind = when (code) {
            0 -> CLEAR
            1, 2 -> PARTLY_CLOUDY
            3 -> OVERCAST
            45, 48 -> FOG
            51, 53, 55 -> DRIZZLE
            56, 57, 66, 67 -> FREEZING_RAIN
            61, 63, 65, 80, 81, 82 -> RAIN
            71, 73, 75, 77, 85, 86 -> SNOW
            95, 96, 99 -> THUNDERSTORM
            else -> UNKNOWN
        }
    }
}

/** Whether field crews may climb towers / work outdoors at the site. */
enum class WorkSafety(val title: String) {
    SAFE("Safe to work"),
    CAUTION("Work with caution"),
    UNSAFE("Unsafe – postpone");

    companion object {
        const val UNSAFE_GUSTS = 15.0
        const val CAUTION_GUSTS = 10.0
        const val COLD_LIMIT = -20.0
        const val HEAT_LIMIT = 35.0

        fun evaluate(gusts: Double, temperature: Double, kind: WeatherKind): WorkSafety = when {
            gusts >= UNSAFE_GUSTS || kind == WeatherKind.THUNDERSTORM -> UNSAFE
            gusts >= CAUTION_GUSTS ||
                temperature <= COLD_LIMIT ||
                temperature >= HEAT_LIMIT ||
                kind == WeatherKind.FREEZING_RAIN ||
                kind == WeatherKind.SNOW -> CAUTION
            else -> SAFE
        }
    }
}

data class CurrentWeather(
    val time: LocalDateTime,
    val temperature: Double,
    val feelsLike: Double,
    val humidity: Int,
    val precipitation: Double,
    val windSpeed: Double,
    val windGusts: Double,
    val kind: WeatherKind
) {
    val safety: WorkSafety get() = WorkSafety.evaluate(windGusts, temperature, kind)
}

data class DailyForecast(
    val date: LocalDate,
    val kind: WeatherKind,
    val temperatureMax: Double,
    val temperatureMin: Double,
    val precipitationSum: Double,
    val windGustsMax: Double
) {
    /** The coldest moment of the day is the one that matters for the cold limit. */
    val safety: WorkSafety get() = WorkSafety.evaluate(windGustsMax, temperatureMin, kind)
}

data class SiteConditions(
    val site: Site,
    val current: CurrentWeather,
    val forecast: List<DailyForecast>,
    val elevation: Double?
)
