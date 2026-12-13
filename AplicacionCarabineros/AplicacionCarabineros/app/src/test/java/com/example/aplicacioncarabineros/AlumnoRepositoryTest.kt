package com.example.aplicacioncarabineros

import com.example.aplicacioncarabineros.data.AlumnoRepository
import com.example.aplicacioncarabineros.data.IdsLocales
import com.example.aplicacioncarabineros.model.Alumno
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas del repositorio de alumnos, con y sin conexión, usando fakes. */
class AlumnoRepositoryTest {

    private val dao = FakeAlumnoDao()
    private val api = FakeApiService()
    private val repository = AlumnoRepository(dao = dao, api = api)

    private fun alumno(id: Long, rut: String) = Alumno(
        id = id,
        nombreCompleto = "Juan Perez Soto",
        rut = rut,
        telefono = "+56911111111",
        correo = "juan@correo.cl"
    )

    @Test fun agregarConConexionGuardaEnApiYEnRoom() = runBlocking {
        // Act
        val ok = repository.agregarAlumno("  Juan Perez Soto ", "11.111.111-1", "+56911111111", "Juan@Correo.cl")
        // Assert
        assertTrue(ok)
        assertEquals(1, api.alumnos.size)
        val enApi = api.alumnos.first()
        val enRoom = dao.alumnos[enApi.id]           // mismo id en Neon y en Room
        assertNotNull(enRoom)
        assertEquals("Juan Perez Soto", enRoom!!.nombreCompleto)   // sin espacios sobrantes
        assertEquals("juan@correo.cl", enRoom.correo)              // en minúsculas
        assertFalse(IdsLocales.esLocal(enRoom.id))
    }

    @Test fun agregarSinConexionGuardaSoloEnRoomConIdLocal() = runBlocking {
        api.sinConexion = true
        val ok = repository.agregarAlumno("Juan Perez Soto", "11.111.111-1", "+56911111111", "juan@correo.cl")
        assertTrue(ok)
        assertTrue(api.alumnos.isEmpty())            // no llegó a Neon
        assertEquals(1, dao.alumnos.size)            // pero sí quedó en el dispositivo
        assertTrue(IdsLocales.esLocal(dao.alumnos.keys.first()))
    }

    @Test fun rutRepetidoEnRoomDevuelveFalseSinLlamarALaApi() = runBlocking {
        dao.alumnos[4L] = alumno(4L, "11.111.111-1")
        val ok = repository.agregarAlumno("Otro Alumno", "11.111.111-1", "+56922222222", "otro@correo.cl")
        assertFalse(ok)
        assertEquals(0, api.llamadas)
    }

    @Test fun rutRepetidoEnLaApiDevuelveFalse() = runBlocking {
        api.codigoError = 409
        val ok = repository.agregarAlumno("Juan Perez Soto", "11.111.111-1", "+56911111111", "juan@correo.cl")
        assertFalse(ok)
        assertTrue(dao.alumnos.isEmpty())
    }

    @Test fun refrescarSinDaoDeGruposDevuelveFalse() = runBlocking {
        // Solo la lista de alumnos recibe el DAO de grupos; sin él no se puede refrescar
        assertFalse(repository.refrescar())
    }
}