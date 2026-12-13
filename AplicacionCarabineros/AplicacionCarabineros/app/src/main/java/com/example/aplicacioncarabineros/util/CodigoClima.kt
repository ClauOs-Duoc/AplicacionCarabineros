package com.example.aplicacioncarabineros.util

/**
 * Traduce el código WMO que entrega Open-Meteo a un texto en español y un emoji.
 * Ejemplo: 0 -> "Despejado" ☀️ , 61 -> "Lluvia débil" 🌧️
 * Es una función pura (sin Android), por eso se puede probar con pruebas unitarias.
 */
object CodigoClima {

    fun descripcion(codigo: Int): String = when (codigo) {
        0 -> "Despejado"
        1 -> "Mayormente despejado"
        2 -> "Parcialmente nublado"
        3 -> "Nublado"
        45, 48 -> "Neblina"
        51, 53, 55 -> "Llovizna"
        56, 57 -> "Llovizna helada"
        61 -> "Lluvia débil"
        63 -> "Lluvia moderada"
        65 -> "Lluvia intensa"
        66, 67 -> "Lluvia helada"
        71, 73, 75, 77 -> "Nieve"
        80, 81, 82 -> "Chubascos"
        85, 86 -> "Chubascos de nieve"
        95, 96, 99 -> "Tormenta eléctrica"
        else -> "Sin información"
    }

    fun emoji(codigo: Int, esDeDia: Boolean = true): String = when (codigo) {
        0, 1 -> if (esDeDia) "☀️" else "🌙"
        2 -> if (esDeDia) "⛅" else "☁️"
        3 -> "☁️"
        45, 48 -> "🌫️"
        in 51..67, in 80..82 -> "🌧️"
        in 71..77, 85, 86 -> "❄️"
        95, 96, 99 -> "⛈️"
        else -> "🌡️"
    }

    /**
     * Recomendación para actividades en terreno (el contexto de la escuela).
     * Lluvia, nieve o tormenta -> mejor bajo techo. Calor extremo -> hidratación.
     */
    fun recomendacion(codigo: Int, temperatura: Double): String = when {
        codigo >= 95 -> "Tormenta: suspender actividades al aire libre"
        codigo in 51..86 -> "Precipitaciones: preferir instrucción bajo techo"
        temperatura >= 30 -> "Calor alto: reforzar hidratación en terreno"
        temperatura <= 5 -> "Frío intenso: usar equipo de abrigo"
        else -> "Condiciones aptas para instrucción en terreno"
    }
}
