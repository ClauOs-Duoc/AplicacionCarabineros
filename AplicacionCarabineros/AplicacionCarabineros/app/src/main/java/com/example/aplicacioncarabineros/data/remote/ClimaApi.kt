package com.example.aplicacioncarabineros.data.remote

import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/*
 * API EXTERNA: Open-Meteo (https://open-meteo.com)
 * Es gratuita, no necesita clave y entrega el clima según latitud y longitud.
 *
 * Tiene su PROPIO cliente Retrofit (ClimaClient), separado de ApiClient:
 * así la API externa nunca se mezcla ni interfiere con nuestros microservicios de Spring Boot.
 *
 * Ejemplo de la petición que se arma:
 * https://api.open-meteo.com/v1/forecast?latitude=-33.44&longitude=-70.62
 *   &current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m,is_day
 *   &daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max
 *   &timezone=auto&forecast_days=4
 */

// ---- Lo que responde Open-Meteo (JSON -> objetos Kotlin) ----
// @SerializedName une el nombre del JSON (con guion bajo) con el nombre en Kotlin.
// Todo es "nullable" (?) para que la app no se caiga si algún dato no viene.

data class RespuestaClima(
    @SerializedName("current") val actual: ClimaActualRemoto?,
    @SerializedName("daily") val diario: ClimaDiarioRemoto?
)

data class ClimaActualRemoto(
    @SerializedName("temperature_2m") val temperatura: Double?,
    @SerializedName("apparent_temperature") val sensacionTermica: Double?,
    @SerializedName("relative_humidity_2m") val humedad: Int?,
    @SerializedName("weather_code") val codigoClima: Int?,
    @SerializedName("wind_speed_10m") val viento: Double?,
    @SerializedName("is_day") val esDeDia: Int?
)

data class ClimaDiarioRemoto(
    @SerializedName("time") val fechas: List<String>?,
    @SerializedName("weather_code") val codigos: List<Int?>?,
    @SerializedName("temperature_2m_max") val maximas: List<Double?>?,
    @SerializedName("temperature_2m_min") val minimas: List<Double?>?,
    @SerializedName("precipitation_probability_max") val probabilidadLluvia: List<Int?>?
)

// ---- Petición HTTP a Open-Meteo ----
interface ClimaApi {
    @GET("v1/forecast")
    suspend fun obtenerPronostico(
        @Query("latitude") latitud: Double,
        @Query("longitude") longitud: Double,
        @Query("current") actual: String =
            "temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m,is_day",
        @Query("daily") diario: String =
            "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max",
        @Query("timezone") zonaHoraria: String = "auto", // usa la hora local de esa ubicación
        @Query("forecast_days") dias: Int = 4
    ): RespuestaClima
}

/** Cliente Retrofit SOLO para Open-Meteo (distinto de ApiClient, que es para Spring Boot). */
object ClimaClient {
    const val URL_BASE = "https://api.open-meteo.com/"

    private val cliente = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    val servicio: ClimaApi by lazy {
        Retrofit.Builder()
            .baseUrl(URL_BASE)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ClimaApi::class.java)
    }
}
