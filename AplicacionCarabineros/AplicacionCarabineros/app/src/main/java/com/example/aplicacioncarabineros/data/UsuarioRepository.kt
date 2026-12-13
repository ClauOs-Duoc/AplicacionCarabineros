package com.example.aplicacioncarabineros.data

import com.example.aplicacioncarabineros.data.remote.ApiClient
import com.example.aplicacioncarabineros.data.remote.ApiService
import com.example.aplicacioncarabineros.data.remote.LoginRequest
import com.example.aplicacioncarabineros.data.remote.codigoHttp
import com.example.aplicacioncarabineros.data.remote.esFalloDeConexion
import com.example.aplicacioncarabineros.data.remote.servidorNoDisponible
import com.example.aplicacioncarabineros.model.Usuario
import com.example.aplicacioncarabineros.util.Seguridad
import kotlinx.coroutines.flow.Flow

/**
 * Repositorio de usuarios.
 * Con conexión: guarda en la API (Neon) y deja una copia en Room (SQLite).
 * Sin conexión: usa solo Room.
 */
class UsuarioRepository(
    private val dao: UsuarioDAO,
    private val api: ApiService = ApiClient.servicio
) {

    /** Devuelve false si el correo ya está registrado */
    suspend fun registrarUsuario(
        nombreUsuario: String,
        correo: String,
        contrasena: String,
        rol: String = Usuario.ROL_DOCENTE
    ): Boolean {
        val correoLimpio = correo.trim().lowercase()
        // Si ya existe en el dispositivo, no se intenta crear
        if (dao.buscarPorCorreo(correoLimpio) != null) return false

        val nuevo = Usuario(
            nombreUsuario = nombreUsuario.trim(),
            correo = correoLimpio,
            contrasenaHash = Seguridad.hash(contrasena),
            rol = rol
        )

        try {
            // CON CONEXIÓN: se guarda en la API (Neon) y se copia a Room con el mismo id
            val creado = api.registrarUsuario(nuevo)
            dao.guardar(creado)
            return true
        } catch (e: Exception) {
            when {
                e.codigoHttp() == 409 -> return false   // el correo ya existe en Neon
                !e.servidorNoDisponible() -> throw e    // otro error: se informa a la pantalla
            }
        }

        // SIN CONEXIÓN: se guarda solo en Room, con un id local
        dao.insertar(nuevo.copy(id = IdsLocales.nuevo()))
        return true
    }

    /** Devuelve el Usuario (o null) para guardar la sesión */
    suspend fun iniciarSesion(correo: String, contrasena: String): Usuario? {
        val correoLimpio = correo.trim().lowercase()
        val hash = Seguridad.hash(contrasena)

        try {
            // CON CONEXIÓN: se valida en la API y se guarda una copia para entrar sin conexión
            val usuario = api.iniciarSesion(LoginRequest(correoLimpio, hash))
            dao.eliminarOtrosConCorreo(usuario.correo, usuario.id)
            dao.guardar(usuario)
            return usuario
        } catch (e: Exception) {
            // 401 = la API no reconoce esas credenciales; el resto de errores de red se cubren abajo
            if (e.codigoHttp() != 401 && !e.servidorNoDisponible()) throw e
        }

        // SIN CONEXIÓN (o usuario creado solo en el dispositivo): se valida contra Room
        val local = dao.buscarPorCorreo(correoLimpio) ?: return null
        return if (local.contrasenaHash == hash) local else null
    }

    suspend fun buscarPorId(id: Long): Usuario? = dao.buscarPorId(id)

    fun observar(id: Long): Flow<Usuario?> = dao.observarPorId(id)

    /**
     * EDITAR DATOS DE USUARIO.
     * Exige la contraseña actual por seguridad.
     * Si nuevaContrasena está vacía, se mantiene la anterior.
     * Devuelve null si todo salió bien, o el mensaje de error.
     */
    suspend fun actualizarDatos(
        usuarioId: Long,
        nombreUsuario: String,
        correo: String,
        contrasenaActual: String,
        nuevaContrasena: String
    ): String? {
        val usuario = dao.buscarPorId(usuarioId) ?: return "No se encontró el usuario"
        if (usuario.contrasenaHash != Seguridad.hash(contrasenaActual)) {
            return "La contraseña actual no es correcta"
        }
        val correoLimpio = correo.trim().lowercase()
        val otro = dao.buscarPorCorreo(correoLimpio)
        if (otro != null && otro.id != usuarioId) return "Ese correo ya está en uso por otra cuenta"

        val actualizado = usuario.copy(
            nombreUsuario = nombreUsuario.trim(),
            correo = correoLimpio,
            contrasenaHash = if (nuevaContrasena.isBlank()) usuario.contrasenaHash
            else Seguridad.hash(nuevaContrasena)
        )

        // CON CONEXIÓN (y usuario que existe en Neon): se actualiza también en la API
        if (!IdsLocales.esLocal(usuarioId)) {
            try {
                val remoto = api.actualizarUsuario(usuarioId, actualizado)
                dao.guardar(remoto)
                return null
            } catch (e: Exception) {
                when {
                    e.codigoHttp() == 409 -> return "Ese correo ya está en uso por otra cuenta"
                    e.codigoHttp() == 404 || e.esFalloDeConexion() -> {
                        // la API no está disponible: se guarda solo en el dispositivo
                    }
                    else -> throw e
                }
            }
        }

        // SIN CONEXIÓN: se actualiza solo en Room
        dao.actualizar(actualizado)
        return null
    }
}