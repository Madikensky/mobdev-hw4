package kz.sitetracker.data

import kotlinx.serialization.SerializationException
import kz.sitetracker.data.remote.ApiErrorDto
import kz.sitetracker.data.remote.NetworkModule
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** Turns any failure of an API call into a short message that can be shown to the user. */
fun Throwable.toUserMessage(): String = when (this) {
    is SocketTimeoutException -> "The weather server is taking too long to respond. Try again."
    is UnknownHostException -> "No internet connection. Check your network and try again."
    is IOException -> "Network error: ${message ?: "connection failed"}."
    is HttpException -> httpMessage()
    is SerializationException, is IllegalArgumentException -> "Received unexpected data from the server."
    is SiteNotFoundException -> message ?: "Site not found."
    else -> "Something went wrong: ${message ?: javaClass.simpleName}"
}

private fun HttpException.httpMessage(): String {
    val reason = runCatching {
        response()?.errorBody()?.string()
            ?.let { NetworkModule.json.decodeFromString<ApiErrorDto>(it).reason }
    }.getOrNull()
    return when {
        !reason.isNullOrBlank() -> "Server rejected the request (${code()}): $reason"
        code() == 429 -> "Too many requests. Please wait a minute and try again."
        code() in 500..599 -> "The weather service is unavailable (${code()}). Try again later."
        else -> "Request failed with HTTP ${code()}."
    }
}
