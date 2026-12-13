package com.example.aplicacioncarabineros.data

import com.example.aplicacioncarabineros.data.remote.ClimaApi
import com.example.aplicacioncarabineros.data.remote.ClimaClient
import com.example.aplicacioncarabineros.data.remote.RespuestaClima
import com.example.aplicacioncarabineros.model.Clima
import com.example.aplicacioncarabineros.model.DiaPronostico
import com.example.aplicacioncarabineros.model.Ubicacion

/**
 * Repositorio del CLIMA (API externa Open-Meteo).
 * Pide el pronóstico para una ubicación y lo convierte al modelo Clima de la app.
 * La api se recibe por parámetro: en las pruebas unitarias se reemplaza por una falsa.
 */
class ClimaRepository(
    private val api: ClimaApi = ClimaClient.servicio
) {

    /** Lanza una excepción si no hay internet o la respuesta viene incompleta. */
    suspend fun obtenerClima(ubicacion: Ubicacion): Clima {
        val respuesta = api.obtenerPronostico(ubicacion.latitud, ubicacion.longitud)
        return convertir(respuesta, ubicacion)
    }

    companion object {
        /** Convierte el JSON de Open-Meteo en un Clima. Público para poder probarlo. */
        fun convertir(respuesta: RespuestaClima, ubicacion: Ubicacion): Clima {
            val actual = respuesta.actual
                ?: throw IllegalStateException("Open-Meteo no envió el clima actual")
            val temperatura = actual.temperatura
                ?: throw IllegalStateException("Open-Meteo no envió la temperatura")

            // Se arma un día por cada fecha, solo si trae máxima y mínima
            val diario = respuesta.diario
            val pronostico = if (diario == null) emptyList() else diario.fechas.orEmpty().mapIndexedNotNull { i, fecha ->
                val maxima = diario.maximas?.getOrNull(i) ?: return@mapIndexedNotNull null
                val minima = diario.minimas?.getOrNull(i) ?: return@mapIndexedNotNull null
                DiaPronostico(
                    fecha = fecha,
                    codigo = diario.codigos?.getOrNull(i) ?: -1,
                    maxima = maxima,
                    minima = minima,
                    probabilidadLluvia = diario.probabilidadLluvia?.getOrNull(i)
                )
            }

            return Clima(
                lugar = ubicacion.nombre,
                usaGps = ubicacion.esGps,
                temperatura = temperatura,
                sensacionTermica = actual.sensacionTermica,
                humedad = actual.humedad,
                viento = actual.viento,
                codigo = actual.codigoClima ?: -1,
                esDeDia = actual.esDeDia != 0,
                pronostico = pronostico
            )
        }
    }
}
