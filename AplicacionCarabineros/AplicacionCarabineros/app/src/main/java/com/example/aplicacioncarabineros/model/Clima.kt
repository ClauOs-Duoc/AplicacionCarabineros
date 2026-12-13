package com.example.aplicacioncarabineros.model

/**
 * Clima ya "traducido" para la app (no es una tabla de Room: no se guarda, se pide cada vez).
 * El repositorio convierte la respuesta de Open-Meteo en este objeto simple.
 */
data class Clima(
    val lugar: String,            // "Providencia" o "Santiago (por defecto)"
    val usaGps: Boolean,          // true = ubicación real del teléfono
    val temperatura: Double,
    val sensacionTermica: Double?,
    val humedad: Int?,
    val viento: Double?,
    val codigo: Int,              // código WMO, se traduce con CodigoClima
    val esDeDia: Boolean,
    val pronostico: List<DiaPronostico>
)

data class DiaPronostico(
    val fecha: String,            // "2026-12-01"
    val codigo: Int,
    val maxima: Double,
    val minima: Double,
    val probabilidadLluvia: Int?  // % (puede no venir)
)

/** Una ubicación: coordenadas + nombre para mostrar */
data class Ubicacion(
    val latitud: Double,
    val longitud: Double,
    val nombre: String,
    val esGps: Boolean
) {
    companion object {
        // Escuela de Carabineros de Chile (Providencia, Santiago): se usa si no hay GPS o permiso
        val POR_DEFECTO = Ubicacion(-33.4378, -70.6175, "Santiago (por defecto)", esGps = false)
    }
}
