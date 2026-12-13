package com.example.aplicacioncarabineros

import com.example.aplicacioncarabineros.util.Calificaciones
import com.example.aplicacioncarabineros.util.NivelLogro
import com.example.aplicacioncarabineros.util.ValidacionesRubrica
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de la nota chilena (1,0 a 7,0 con 60% de exigencia), de los niveles de logro
 * y de las validaciones del formulario de rúbricas.
 */
class CalificacionesTest {

    // ---- Nota ----
    @Test fun ceroPuntosEsUno() = assertEquals(1.0, Calificaciones.nota(0.0, 50), 0.0)
    @Test fun sesentaPorCientoEsCuatro() = assertEquals(4.0, Calificaciones.nota(30.0, 50), 0.0)
    @Test fun puntajeCompletoEsSiete() = assertEquals(7.0, Calificaciones.nota(50.0, 50), 0.0)
    @Test fun treintaPorCientoEsDosComaCinco() = assertEquals(2.5, Calificaciones.nota(15.0, 50), 0.0)
    @Test fun ochentaPorCientoEsCincoComaCinco() = assertEquals(5.5, Calificaciones.nota(40.0, 50), 0.0)
    @Test fun puntajeSobreElMaximoNoPasaDeSiete() = assertEquals(7.0, Calificaciones.nota(99.0, 50), 0.0)
    @Test fun rubricaSinPuntajeDaUno() = assertEquals(1.0, Calificaciones.nota(10.0, 0), 0.0)

    @Test fun cuatroApruebaYTresComaNueveNo() {
        assertTrue(Calificaciones.aprobado(4.0))
        assertFalse(Calificaciones.aprobado(3.9))
    }

    @Test fun notaSeMuestraConComa() = assertEquals("5,5", Calificaciones.formatoNota(5.5))

    // ---- Niveles de logro ----
    @Test fun medianamenteLogradoDaSesentaPorCiento() =
        assertEquals(6.0, Calificaciones.puntaje(10, NivelLogro.MEDIANAMENTE_LOGRADO), 0.0001)

    @Test fun noLogradoDaCero() = assertEquals(0.0, Calificaciones.puntaje(10, NivelLogro.NO_LOGRADO), 0.0)

    @Test fun nivelSeLeeDesdeTexto() = assertEquals(NivelLogro.POR_LOGRAR, NivelLogro.desde("POR_LOGRAR"))

    @Test fun nivelDesconocidoEsNull() = assertNull(NivelLogro.desde("EXCELENTE"))

    // ---- Validaciones del formulario ----
    @Test fun nombreDeRubricaVacioEsError() = assertNotNull(ValidacionesRubrica.validarNombre("  "))
    @Test fun nombreDeRubricaValido() = assertNull(ValidacionesRubrica.validarNombre("Formación física"))
    @Test fun puntajeCeroEsError() = assertNotNull(ValidacionesRubrica.validarPuntaje("0"))
    @Test fun puntajeConLetrasEsError() = assertNotNull(ValidacionesRubrica.validarPuntaje("diez"))
    @Test fun puntajeValido() = assertNull(ValidacionesRubrica.validarPuntaje("10"))
    @Test fun puntajeSobreCienEsError() = assertNotNull(ValidacionesRubrica.validarPuntaje("101"))
}
