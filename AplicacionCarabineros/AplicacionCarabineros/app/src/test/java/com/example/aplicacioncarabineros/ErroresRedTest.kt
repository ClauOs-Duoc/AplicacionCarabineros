package com.example.aplicacioncarabineros

import com.example.aplicacioncarabineros.data.remote.codigoHttp
import com.example.aplicacioncarabineros.data.remote.esFalloDeConexion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/** Pruebas de cómo se distingue "no hay conexión" de "la API respondió con un error". */
class ErroresRedTest {

    @Test fun sinInternetEsFalloDeConexion() {
        assertTrue(IOException("sin internet").esFalloDeConexion())
    }

    @Test fun errorDelServidor500EsFalloDeConexion() {
        assertTrue(errorHttp(500).esFalloDeConexion())
    }

    @Test fun conflicto409NoEsFalloDeConexion() {
        val error = errorHttp(409)
        assertFalse(error.esFalloDeConexion())
        assertEquals(409, error.codigoHttp())
    }

    @Test fun unErrorCualquieraNoTieneCodigoHttp() {
        val error = IllegalStateException("otro problema")
        assertFalse(error.esFalloDeConexion())
        assertNull(error.codigoHttp())
    }
}