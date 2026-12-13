package com.example.aplicacioncarabineros

import com.example.aplicacioncarabineros.util.CodigoClima
import org.junit.Assert.assertEquals
import org.junit.Test

/** Pruebas de la traducción de códigos WMO (Open-Meteo) a texto, emoji y recomendación */
class CodigoClimaTest {

    @Test fun codigoCeroEsDespejado() = assertEquals("Despejado", CodigoClima.descripcion(0))

    @Test fun codigo63EsLluviaModerada() = assertEquals("Lluvia moderada", CodigoClima.descripcion(63))

    @Test fun codigoDesconocidoNoRompeLaApp() =
        assertEquals("Sin información", CodigoClima.descripcion(1234))

    @Test fun despejadoDeNocheMuestraLuna() = assertEquals("🌙", CodigoClima.emoji(0, esDeDia = false))

    @Test fun tormentaSuspendeActividades() = assertEquals(
        "Tormenta: suspender actividades al aire libre",
        CodigoClima.recomendacion(95, 20.0)
    )

    @Test fun lluviaRecomiendaBajoTecho() = assertEquals(
        "Precipitaciones: preferir instrucción bajo techo",
        CodigoClima.recomendacion(61, 15.0)
    )

    @Test fun calorRecomiendaHidratacion() = assertEquals(
        "Calor alto: reforzar hidratación en terreno",
        CodigoClima.recomendacion(0, 32.0)
    )

    @Test fun diaNormalEsAptoParaTerreno() = assertEquals(
        "Condiciones aptas para instrucción en terreno",
        CodigoClima.recomendacion(2, 20.0)
    )
}
