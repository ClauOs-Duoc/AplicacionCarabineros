package com.example.aplicacioncarabineros

import com.example.aplicacioncarabineros.data.ClimaRepository
import com.example.aplicacioncarabineros.data.remote.ClimaActualRemoto
import com.example.aplicacioncarabineros.data.remote.ClimaApi
import com.example.aplicacioncarabineros.data.remote.ClimaDiarioRemoto
import com.example.aplicacioncarabineros.data.remote.RespuestaClima
import com.example.aplicacioncarabineros.model.Ubicacion
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/**
 * Pruebas del repositorio del CLIMA (API externa).
 * No se conecta a internet: se usa una ClimaApi FALSA que devuelve una respuesta fija
 * o simula que no hay conexión. Así la prueba es rápida y siempre da el mismo resultado.
 */
class ClimaRepositoryTest {

    /** API falsa: devuelve "respuesta" o lanza un error si sinInternet = true */
    private class FakeClimaApi(
        private val respuesta: RespuestaClima,
        private val sinInternet: Boolean = false
    ) : ClimaApi {
        var latitudPedida: Double? = null

        override suspend fun obtenerPronostico(
            latitud: Double, longitud: Double, actual: String,
            diario: String, zonaHoraria: String, dias: Int
        ): RespuestaClima {
            latitudPedida = latitud
            if (sinInternet) throw IOException("Sin conexión")
            return respuesta
        }
    }

    private val ubicacionGps = Ubicacion(-33.43, -70.61, "Providencia", esGps = true)

    private val respuestaCompleta = RespuestaClima(
        actual = ClimaActualRemoto(
            temperatura = 24.6, sensacionTermica = 23.0, humedad = 40,
            codigoClima = 0, viento = 12.0, esDeDia = 1
        ),
        diario = ClimaDiarioRemoto(
            fechas = listOf("2026-11-30", "2026-12-01", "2026-12-02"),
            codigos = listOf(0, 61, 3),
            maximas = listOf(28.0, 22.0, 25.0),
            minimas = listOf(12.0, 11.0, 13.0),
            probabilidadLluvia = listOf(0, 80, null)
        )
    )

    @Test fun obtenerClimaConvierteLaRespuestaDeOpenMeteo() = runBlocking {
        val repo = ClimaRepository(FakeClimaApi(respuestaCompleta))

        val clima = repo.obtenerClima(ubicacionGps)

        assertEquals(24.6, clima.temperatura, 0.001)
        assertEquals(40, clima.humedad)
        assertEquals("Providencia", clima.lugar)
        assertTrue(clima.usaGps)
        assertTrue(clima.esDeDia)
        assertEquals(3, clima.pronostico.size)
        assertEquals(80, clima.pronostico[1].probabilidadLluvia)
    }

    @Test fun seConsultanLasCoordenadasDeLaUbicacion() = runBlocking {
        val api = FakeClimaApi(respuestaCompleta)
        ClimaRepository(api).obtenerClima(Ubicacion.POR_DEFECTO)
        assertEquals(Ubicacion.POR_DEFECTO.latitud, api.latitudPedida!!, 0.0001)
    }

    @Test fun ubicacionPorDefectoNoUsaGps() = runBlocking {
        val clima = ClimaRepository(FakeClimaApi(respuestaCompleta)).obtenerClima(Ubicacion.POR_DEFECTO)
        assertFalse(clima.usaGps)
        assertEquals("Santiago (por defecto)", clima.lugar)
    }

    @Test fun esDeNocheCuandoIsDayEsCero() {
        val noche = respuestaCompleta.copy(actual = respuestaCompleta.actual!!.copy(esDeDia = 0))
        assertFalse(ClimaRepository.convertir(noche, ubicacionGps).esDeDia)
    }

    @Test fun diasSinMaximaOMinimaSeDescartan() {
        val incompleta = respuestaCompleta.copy(
            diario = respuestaCompleta.diario!!.copy(maximas = listOf(28.0, null, 25.0))
        )
        val clima = ClimaRepository.convertir(incompleta, ubicacionGps)
        assertEquals(2, clima.pronostico.size)
    }

    @Test fun sinPronosticoDiarioLaListaQuedaVacia() {
        val sinDiario = respuestaCompleta.copy(diario = null)
        assertTrue(ClimaRepository.convertir(sinDiario, ubicacionGps).pronostico.isEmpty())
    }

    @Test(expected = IllegalStateException::class)
    fun respuestaSinTemperaturaLanzaError() {
        val mala = respuestaCompleta.copy(actual = respuestaCompleta.actual!!.copy(temperatura = null))
        ClimaRepository.convertir(mala, ubicacionGps)
    }

    @Test(expected = IOException::class)
    fun sinInternetElErrorLlegaAlViewModel() = runBlocking<Unit> {
        ClimaRepository(FakeClimaApi(respuestaCompleta, sinInternet = true)).obtenerClima(ubicacionGps)
    }
}
