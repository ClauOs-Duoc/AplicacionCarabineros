package com.example.aplicacioncarabineros.data.remote

import com.example.aplicacioncarabineros.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/** Configura Retrofit una sola vez y la entrega a los repositorios. */
object ApiClient {

    // La URL viene de gradle.properties (API_URL) a través de BuildConfig.
    // Por defecto es la API en Render (nube), que funciona en el emulador y en el celular.
    // Para usar la API de tu PC con el emulador: API_URL=http://10.0.2.2:8080/
    val URL_BASE: String = BuildConfig.API_URL

    private val cliente = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)   // si no hay servidor, falla rápido y se usa SQLite
        .readTimeout(70, TimeUnit.SECONDS)     // Render gratis puede tardar ~1 min en despertar
        .writeTimeout(30, TimeUnit.SECONDS)    // para subir documentos
        .build()

    val servicio: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(URL_BASE)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create()) // convierte JSON <-> objetos Kotlin
            .build()
            .create(ApiService::class.java)
    }
}