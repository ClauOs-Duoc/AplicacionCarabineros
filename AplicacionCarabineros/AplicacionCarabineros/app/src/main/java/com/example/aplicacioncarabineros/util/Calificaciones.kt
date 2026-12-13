package com.example.aplicacioncarabineros.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/**
 * Niveles de logro de cada criterio y el porcentaje del puntaje que otorgan.
 * Son los MISMOS que usa la API de Spring Boot (allí se calcula la nota oficial);
 * en la app se usan para mostrar la nota "en vivo" mientras se evalúa.
 */
enum class NivelLogro(val etiqueta: String, val porcentaje: Double) {
    LOGRADO("Logrado", 1.0),
    MEDIANAMENTE_LOGRADO("Medianamente logrado", 0.6),
    POR_LOGRAR("Por lograr", 0.3),
    NO_LOGRADO("No logrado", 0.0);

    companion object {
        fun desde(texto: String): NivelLogro? = entries.firstOrNull { it.name == texto }
    }
}

/** Nota chilena de 1,0 a 7,0 con 60% de exigencia (con el 60% del puntaje se obtiene un 4,0) */
object Calificaciones {

    const val EXIGENCIA = 0.6
    const val NOTA_APROBACION = 4.0

    fun nota(obtenido: Double, maximo: Int): Double {
        if (maximo <= 0) return 1.0
        val puntos = obtenido.coerceIn(0.0, maximo.toDouble())
        val corte = maximo * EXIGENCIA
        val nota = if (puntos < corte) {
            1.0 + 3.0 * (puntos / corte)                       // de 1,0 a 3,9
        } else {
            4.0 + 3.0 * (puntos - corte) / (maximo - corte)    // de 4,0 a 7,0
        }
        return BigDecimal.valueOf(nota).setScale(1, RoundingMode.HALF_UP).toDouble()
    }

    /** Puntaje de un criterio según el nivel elegido (ej. 10 pts * 60% = 6 pts) */
    fun puntaje(puntajeMaximo: Int, nivel: NivelLogro): Double = puntajeMaximo * nivel.porcentaje

    fun aprobado(nota: Double): Boolean = nota >= NOTA_APROBACION

    /** 5.5 -> "5,5" (formato chileno con coma) */
    fun formatoNota(nota: Double): String = String.format(Locale.forLanguageTag("es-CL"), "%.1f", nota)

    /** 6.0 -> "6" ; 4.5 -> "4,5" */
    fun formatoPuntaje(puntaje: Double): String =
        if (puntaje % 1.0 == 0.0) puntaje.toInt().toString()
        else String.format(Locale.forLanguageTag("es-CL"), "%.1f", puntaje)
}

/** Validaciones del formulario de rúbricas (se prueban con pruebas unitarias) */
object ValidacionesRubrica {

    const val MAX_CRITERIOS = 20
    const val MAX_PUNTAJE = 100

    fun validarNombre(nombre: String): String? = when {
        nombre.isBlank() -> "Ingresa el nombre de la rúbrica"
        nombre.trim().length < 3 -> "El nombre debe tener al menos 3 caracteres"
        nombre.trim().length > 80 -> "Máximo 80 caracteres"
        else -> null
    }

    fun validarNombreCriterio(nombre: String): String? = when {
        nombre.isBlank() -> "Ingresa el criterio"
        nombre.trim().length > 80 -> "Máximo 80 caracteres"
        else -> null
    }

    fun validarPuntaje(texto: String): String? {
        val numero = texto.trim().toIntOrNull() ?: return "Número"
        return if (numero in 1..MAX_PUNTAJE) null else "1 a $MAX_PUNTAJE"
    }
}
