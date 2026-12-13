package com.example.aplicacioncarabineros

import com.example.aplicacioncarabineros.data.IdsLocales
import com.example.aplicacioncarabineros.data.UsuarioRepository
import com.example.aplicacioncarabineros.model.Usuario
import com.example.aplicacioncarabineros.util.Seguridad
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException

/** Pruebas del repositorio de usuarios, con y sin conexión, usando fakes. */
class UsuarioRepositoryTest {

    // JUnit crea una instancia nueva por cada prueba: los fakes siempre parten vacíos
    private val dao = FakeUsuarioDao()
    private val api = FakeApiService()
    private val repository = UsuarioRepository(dao, api)

    private fun usuario(id: Long, correo: String) = Usuario(
        id = id,
        nombreUsuario = "Ana Perez",
        correo = correo,
        contrasenaHash = Seguridad.hash("Clave1234")
    )

    // ---------------- REGISTRAR ----------------

    @Test fun registrarConConexionGuardaEnApiYEnRoom() = runBlocking {
        // Act
        val ok = repository.registrarUsuario("Camila Soto", "Camila@Correo.cl", "Clave1234")
        // Assert
        assertTrue(ok)
        assertEquals(1, api.usuarios.size)
        val enApi = api.usuarios.first()
        val enRoom = dao.usuarios[enApi.id]          // mismo id en Neon y en Room
        assertNotNull(enRoom)
        assertEquals("camila@correo.cl", enRoom!!.correo)
        assertFalse(IdsLocales.esLocal(enRoom.id))
    }

    @Test fun registrarGuardaLaContrasenaComoHash() = runBlocking {
        repository.registrarUsuario("Camila Soto", "camila@correo.cl", "Clave1234")
        val guardado = dao.usuarios.values.first()
        assertNotEquals("Clave1234", guardado.contrasenaHash)
        assertEquals(Seguridad.hash("Clave1234"), guardado.contrasenaHash)
    }

    @Test fun registrarSinConexionGuardaSoloEnRoomConIdLocal() = runBlocking {
        // Arrange
        api.sinConexion = true
        // Act
        val ok = repository.registrarUsuario("Camila Soto", "camila@correo.cl", "Clave1234")
        // Assert
        assertTrue(ok)
        assertTrue(api.usuarios.isEmpty())           // no llegó a Neon
        assertEquals(1, dao.usuarios.size)           // pero sí quedó en el dispositivo
        assertTrue(IdsLocales.esLocal(dao.usuarios.keys.first()))
    }

    @Test fun registrarCorreoRepetidoEnLaApiDevuelveFalse() = runBlocking {
        api.codigoError = 409
        val ok = repository.registrarUsuario("Camila Soto", "camila@correo.cl", "Clave1234")
        assertFalse(ok)
        assertTrue(dao.usuarios.isEmpty())
    }

    @Test fun registrarCorreoRepetidoEnRoomNoLlamaALaApi() = runBlocking {
        dao.usuarios[5L] = usuario(5L, "camila@correo.cl")
        val ok = repository.registrarUsuario("Otra Persona", "camila@correo.cl", "Clave1234")
        assertFalse(ok)
        assertEquals(0, api.llamadas)
    }

    @Test(expected = HttpException::class)
    fun registrarConErrorInesperadoDelServidorLoPropaga() = runBlocking<Unit> {
        api.codigoError = 400
        repository.registrarUsuario("Camila Soto", "camila@correo.cl", "Clave1234")
    }

    // ---------------- INICIAR SESIÓN ----------------

    @Test fun iniciarSesionConConexionDejaUnaCopiaEnRoom() = runBlocking {
        // Arrange: el usuario existe solo en Neon
        api.usuarios.add(usuario(7L, "ana@correo.cl"))
        // Act
        val resultado = repository.iniciarSesion("ana@correo.cl", "Clave1234")
        // Assert
        assertNotNull(resultado)
        assertEquals(7L, resultado!!.id)
        assertNotNull(dao.usuarios[7L])              // copia para poder entrar sin conexión
    }

    @Test fun iniciarSesionSinConexionUsaRoom() = runBlocking {
        dao.usuarios[3L] = usuario(3L, "ana@correo.cl")
        api.sinConexion = true
        val resultado = repository.iniciarSesion("ana@correo.cl", "Clave1234")
        assertNotNull(resultado)
        assertEquals(3L, resultado!!.id)
    }

    @Test fun iniciarSesionSinConexionConClaveIncorrectaDevuelveNull() = runBlocking {
        dao.usuarios[3L] = usuario(3L, "ana@correo.cl")
        api.sinConexion = true
        assertNull(repository.iniciarSesion("ana@correo.cl", "OtraClave99"))
    }

    @Test fun iniciarSesionConUsuarioInexistenteDevuelveNull() = runBlocking {
        // La API responde 401 y tampoco existe en Room
        assertNull(repository.iniciarSesion("nadie@correo.cl", "Clave1234"))
    }

    @Test fun usuarioCreadoSinConexionPuedeEntrarConLaApiEncendida() = runBlocking {
        // Arrange: usuario solo del dispositivo (id local); la API no lo conoce y responde 401
        dao.usuarios[IdsLocales.nuevo()] = usuario(IdsLocales.nuevo(), "ana@correo.cl")
        // Act
        val resultado = repository.iniciarSesion("ana@correo.cl", "Clave1234")
        // Assert
        assertNotNull(resultado)
    }

    // ---------------- EDITAR DATOS ----------------

    @Test fun actualizarConContrasenaActualIncorrectaDevuelveError() = runBlocking {
        dao.usuarios[1L] = usuario(1L, "ana@correo.cl")
        val error = repository.actualizarDatos(1L, "Nuevo Nombre", "ana@correo.cl", "Incorrecta1", "")
        assertEquals("La contraseña actual no es correcta", error)
        assertEquals(0, api.llamadas)
    }

    @Test fun actualizarConConexionCambiaApiYRoom() = runBlocking {
        api.usuarios.add(usuario(1L, "ana@correo.cl"))
        dao.usuarios[1L] = usuario(1L, "ana@correo.cl")

        val error = repository.actualizarDatos(1L, "Nuevo Nombre", "ana@correo.cl", "Clave1234", "")

        assertNull(error)
        assertEquals("Nuevo Nombre", api.usuarios.first().nombreUsuario)
        assertEquals("Nuevo Nombre", dao.usuarios[1L]!!.nombreUsuario)
    }

    @Test fun actualizarSinConexionCambiaSoloRoom() = runBlocking {
        api.usuarios.add(usuario(1L, "ana@correo.cl"))
        dao.usuarios[1L] = usuario(1L, "ana@correo.cl")
        api.sinConexion = true

        val error = repository.actualizarDatos(1L, "Nuevo Nombre", "ana@correo.cl", "Clave1234", "")

        assertNull(error)
        assertEquals("Nuevo Nombre", dao.usuarios[1L]!!.nombreUsuario)
        assertEquals("Ana Perez", api.usuarios.first().nombreUsuario)   // Neon no cambió
    }

    @Test fun actualizarCorreoYaUsadoPorOtraCuentaEnLaApi() = runBlocking {
        dao.usuarios[1L] = usuario(1L, "ana@correo.cl")
        api.codigoError = 409
        val error = repository.actualizarDatos(1L, "Ana Perez", "otra@correo.cl", "Clave1234", "")
        assertEquals("Ese correo ya está en uso por otra cuenta", error)
        assertEquals("ana@correo.cl", dao.usuarios[1L]!!.correo)         // Room no cambió
    }

    @Test fun usuarioLocalActualizaSinLlamarALaApi() = runBlocking {
        val idLocal = IdsLocales.nuevo()
        dao.usuarios[idLocal] = usuario(idLocal, "ana@correo.cl")
        val error = repository.actualizarDatos(idLocal, "Nuevo Nombre", "ana@correo.cl", "Clave1234", "")
        assertNull(error)
        assertEquals(0, api.llamadas)
        assertEquals("Nuevo Nombre", dao.usuarios[idLocal]!!.nombreUsuario)
    }
}