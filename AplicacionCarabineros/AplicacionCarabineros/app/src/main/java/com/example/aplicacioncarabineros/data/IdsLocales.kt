package com.example.aplicacioncarabineros.data

/**
 * Ids para lo que se crea SIN conexión (queda solo en el dispositivo).
 * Se usa la hora actual en milisegundos: es un número enorme (más de un billón),
 * así que nunca coincide con los ids pequeños (1, 2, 3...) que entrega Neon.
 */
object IdsLocales {
    const val MINIMO = 1_000_000_000_000L

    fun nuevo(): Long = System.currentTimeMillis()

    fun esLocal(id: Long): Boolean = id >= MINIMO
}