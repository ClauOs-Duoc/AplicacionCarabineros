package com.example.aplicacioncarabineros.data.remote

import retrofit2.HttpException
import java.io.IOException

/** true si el error significa "el servidor no está disponible": sin internet, API apagada o error 5xx */
fun Exception.esFalloDeConexion(): Boolean =
    this is IOException || (this is HttpException && code() >= 500)

/**
 * true si NO hay un servidor que responda: sin internet, API apagada, error 5xx
 * o 404 en una ruta que siempre existe (pasa cuando la URL apunta a un servidor sin la API, ej. Render sin desplegar).
 * En esos casos la app trabaja SIN CONEXIÓN y guarda en el teléfono.
 */
fun Exception.servidorNoDisponible(): Boolean = esFalloDeConexion() || codigoHttp() == 404

/** Código HTTP de la respuesta (409, 404, 401...) o null si no fue una respuesta del servidor */
fun Exception.codigoHttp(): Int? = (this as? HttpException)?.code()

/**
 * Mensaje entendible para mostrar en pantalla según el error.
 * Se usa en las pantallas que dependen 100% de la API (rúbricas y evaluaciones).
 */
fun Exception.mensajeParaUsuario(): String = when {
    esFalloDeConexion() -> "No hay conexión con el servidor. Revisa tu internet e inténtalo de nuevo."
    codigoHttp() == 400 -> "Los datos enviados no son válidos."
    codigoHttp() == 404 -> "No se encontró la información en el servidor. " +
        "Si tu cuenta o el alumno se crearon sin conexión, vuelve a iniciar sesión con internet."
    codigoHttp() == 409 -> "La operación no se puede realizar porque hay datos relacionados."
    else -> "Ocurrió un error inesperado: ${message ?: "desconocido"}"
}
