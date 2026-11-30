package kz.sitetracker.data

import kz.sitetracker.data.remote.CurrentWeatherDto
import kz.sitetracker.data.remote.DailyForecastDto
import kz.sitetracker.data.remote.ForecastResponse
import java.time.LocalDate
import java.time.LocalDateTime

fun ForecastResponse.toSiteConditions(site: Site) = SiteConditions(
    site = site,
    current = current.toDomain(),
    forecast = daily.toDomain(),
    elevation = elevation
)

fun CurrentWeatherDto.toDomain() = CurrentWeather(
    time = LocalDateTime.parse(time),
    temperature = temperature,
    feelsLike = apparentTemperature,
    humidity = humidity,
    precipitation = precipitation,
    windSpeed = windSpeed,
    windGusts = windGusts,
    kind = WeatherKind.fromCode(weatherCode)
)

fun DailyForecastDto.toDomain(): List<DailyForecast> =
    time.indices.map { i ->
        DailyForecast(
            date = LocalDate.parse(time[i]),
            kind = WeatherKind.fromCode(weatherCode.getOrElse(i) { -1 }),
            temperatureMax = temperatureMax.getOrElse(i) { 0.0 },
            temperatureMin = temperatureMin.getOrElse(i) { 0.0 },
            precipitationSum = precipitationSum.getOrElse(i) { 0.0 },
            windGustsMax = windGustsMax.getOrElse(i) { 0.0 }
        )
    }
