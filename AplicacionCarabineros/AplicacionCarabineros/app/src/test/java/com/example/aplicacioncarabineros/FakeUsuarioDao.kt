package com.example.aplicacioncarabineros

import com.example.aplicacioncarabineros.data.UsuarioDAO
import com.example.aplicacioncarabineros.model.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Solo se usa en test/, nunca en la aplicación. Reemplaza a Room con un mapa en memoria. */
class FakeUsuarioDao : UsuarioDAO {
    val usuarios = mutableMapOf<Long, Usuario>()
    private var siguienteId = 1L

    override suspend fun insertar(usuario: Usuario): Long {
        // Igual que Room: el correo es único
        if (usuarios.values.any { it.correo == usuario.correo }) {
            throw IllegalStateException("Correo repetido")
        }
        val id = if (usuario.id == 0L) siguienteId++ else usuario.id
        usuarios[id] = usuario.copy(id = id)
        return id
    }

    override suspend fun actualizar(usuario: Usuario) {
        usuarios[usuario.id] = usuario
    }

    override suspend fun buscarPorCorreo(correo: String): Usuario? =
        usuarios.values.firstOrNull { it.correo == correo }

    override suspend fun buscarPorId(id: Long): Usuario? = usuarios[id]

    override fun observarPorId(id: Long): Flow<Usuario?> = flowOf(usuarios[id])

    override suspend fun guardar(usuario: Usuario) {
        usuarios[usuario.id] = usuario
    }

    override suspend fun eliminarOtrosConCorreo(correo: String, id: Long) {
        usuarios.values.removeAll { it.correo == correo && it.id != id }
    }
}