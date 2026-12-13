package com.example.aplicacioncarabineros

import com.example.aplicacioncarabineros.data.IdsLocales
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de la regla que separa los ids de Neon (pequeños) de los locales (enormes). */
class IdsLocalesTest {

    @Test fun losIdsDeNeonNoSonLocales() {
        assertFalse(IdsLocales.esLocal(1L))
        assertFalse(IdsLocales.esLocal(15_000L))
    }

    @Test fun unIdNuevoSiEsLocal() {
        assertTrue(IdsLocales.esLocal(IdsLocales.nuevo()))
    }
}