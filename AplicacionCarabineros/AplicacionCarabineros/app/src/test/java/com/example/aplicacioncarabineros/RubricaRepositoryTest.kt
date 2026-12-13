package com.example.aplicacioncarabineros

import com.example.aplicacioncarabineros.data.AlmacenRubricasMemoria
import com.example.aplicacioncarabineros.data.RubricaRepository
import com.example.aplicacioncarabineros.model.Alumno
import com.example.aplicacioncarabineros.util.NivelLogro
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import java.io.IOException

/**
 * Pruebas del repositorio de RÚBRICAS con la API FALSA (FakeApiService) y la copia local en memoria.
 * Comprueban que la app envía bien los datos, recibe la nota y que FUNCIONA SIN SEÑAL.
 */
class RubricaRepositoryTest {

    private val api = FakeApiService()
    private val almacen = AlmacenRubricasMemoria()
    private val repository = RubricaRepository(api, almacen)

    private fun alumno(id: Long, nombre: String, grupoId: Long? = null) = Alumno(
        id = id, nombreCompleto = nombre, rut = "11.111.111-$id",
        telefono = "+56911111111", correo = "a$id@correo.cl", grupoId = grupoId
    )

    // Rúbrica de 2 criterios: 10 + 10 = 20 puntos
    private suspend fun crearRubrica() = repository.crear(
        "Formación física", "Unidad 1", creadorId = 1,
        criterios = listOf("Resistencia" to 10, "Presentación personal" to 10)
    )

    @Test fun crearRubricaEnviaLosCriteriosYCalculaElTotal() = runBlocking {
        val rubrica = crearRubrica()
        assertEquals(2, rubrica.criterios.size)
        assertEquals(20, rubrica.puntajeTotal)
        assertEquals(1, repository.listar().datos.size)
    }

    @Test fun evaluarAlumnoDevuelveLaNotaCorrecta() = runBlocking {
        api.alumnos.add(alumno(50, "Ana Rojas Díaz"))
        val rubrica = crearRubrica()
        val (c1, c2) = rubrica.criterios

        // Logrado (10) + Medianamente logrado (6) = 16 de 20 = 80% -> nota 5,5
        val resultado = repository.evaluar(
            rubrica, alumnoId = 50, grupoId = null, evaluadorId = 1, comentario = "Bien",
            niveles = mapOf(c1.id to NivelLogro.LOGRADO, c2.id to NivelLogro.MEDIANAMENTE_LOGRADO)
        )

        assertFalse(resultado.pendiente)
        assertEquals(16.0, resultado.puntajeObtenido, 0.001)
        assertEquals(5.5, resultado.nota, 0.0)
        assertEquals("MEDIANAMENTE_LOGRADO", api.ultimaEvaluacionEnviada!!.respuestas[1].nivel)
    }

    @Test fun evaluarGrupoCreaUnaNotaPorIntegrante() = runBlocking {
        api.alumnos.addAll(listOf(alumno(60, "A", grupoId = 7), alumno(61, "B", grupoId = 7), alumno(62, "C")))
        val rubrica = crearRubrica()
        val niveles = rubrica.criterios.associate { it.id to NivelLogro.LOGRADO }

        val resultado = repository.evaluar(rubrica, null, 7, 1, "", niveles)

        assertEquals(2, resultado.alumnosEvaluados) // solo los 2 del grupo 7
        assertEquals(7.0, resultado.nota, 0.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun noSePuedeEvaluarAlumnoYGrupoALaVez() = runBlocking<Unit> {
        val rubrica = crearRubrica()
        repository.evaluar(rubrica, alumnoId = 1, grupoId = 1, evaluadorId = 1, comentario = "", niveles = emptyMap())
    }

    @Test(expected = IllegalArgumentException::class)
    fun usuarioCreadoSinConexionNoPuedeCrearRubricas() = runBlocking<Unit> {
        repository.crear("Rúbrica", "", creadorId = 1_800_000_000_000L, criterios = listOf("Criterio" to 5))
    }

    @Test fun eliminarRubricaConEvaluacionesDa409() = runBlocking {
        api.alumnos.add(alumno(70, "Pedro"))
        val rubrica = crearRubrica()
        repository.evaluar(rubrica, 70, null, 1, "", rubrica.criterios.associate { it.id to NivelLogro.POR_LOGRAR })

        val codigo = try {
            repository.eliminar(rubrica.rubrica.id); 0
        } catch (e: HttpException) {
            e.code()
        }
        assertEquals(409, codigo)
    }

    // ---------- SIN SEÑAL ----------

    @Test(expected = IOException::class)
    fun sinConexionYSinCopiaGuardadaInformaElError() = runBlocking<Unit> {
        api.sinConexion = true
        repository.listar()
    }

    @Test fun sinConexionMuestraLaUltimaCopiaGuardada() = runBlocking {
        crearRubrica()
        repository.listar()          // con señal: se guarda la copia
        api.sinConexion = true

        val lectura = repository.listar()

        assertTrue(lectura.sinConexion)
        assertEquals("Formación física", lectura.datos.first().rubrica.nombre)
    }

    @Test fun evaluarSinSenalQuedaEnColaConLaNotaCalculada() = runBlocking {
        api.alumnos.add(alumno(80, "Luis"))
        val rubrica = crearRubrica()
        api.sinConexion = true

        val resultado = repository.evaluar(
            rubrica, 80, null, 1, "",
            rubrica.criterios.associate { it.id to NivelLogro.LOGRADO }
        )

        assertTrue(resultado.pendiente)
        assertEquals(7.0, resultado.nota, 0.0)        // misma fórmula que la API
        assertEquals(1, repository.pendientes())
        assertTrue(api.evaluaciones.isEmpty())          // todavía no llegó al servidor
    }

    @Test fun alVolverLaSenalSeEnviaLaColaYQuedaVacia() = runBlocking {
        api.alumnos.add(alumno(90, "Sofía"))
        val rubrica = crearRubrica()
        api.sinConexion = true
        repository.evaluar(rubrica, 90, null, 1, "", rubrica.criterios.associate { it.id to NivelLogro.LOGRADO })

        api.sinConexion = false                         // vuelve la señal
        val (enviadas, descartadas) = repository.enviarPendientes()

        assertEquals(1, enviadas)
        assertEquals(0, descartadas)
        assertEquals(0, repository.pendientes())
        assertEquals(1, api.evaluaciones.size)          // ahora sí está en el servidor
    }

    @Test fun siSeCortaLaSenalAlEnviarLaColaNoSePierdeNada() = runBlocking {
        api.alumnos.add(alumno(95, "Tomás"))
        val rubrica = crearRubrica()
        api.sinConexion = true
        repository.evaluar(rubrica, 95, null, 1, "", rubrica.criterios.associate { it.id to NivelLogro.LOGRADO })

        val (enviadas, _) = repository.enviarPendientes() // sigue sin señal

        assertEquals(0, enviadas)
        assertEquals(1, repository.pendientes())
    }
}
