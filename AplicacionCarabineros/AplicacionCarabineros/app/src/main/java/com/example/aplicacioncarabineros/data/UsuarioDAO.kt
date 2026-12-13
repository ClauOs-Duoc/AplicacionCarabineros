package com.example.aplicacioncarabineros.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.aplicacioncarabineros.model.Usuario
import kotlinx.coroutines.flow.Flow
import androidx.room.Upsert

/** Consultas SQL de la tabla usuarios */
@Dao
interface UsuarioDAO {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(usuario: Usuario): Long

    // Actualiza una fila existente (se usa en "Editar datos de usuario")
    @Update
    suspend fun actualizar(usuario: Usuario)

    // Guarda la copia de un usuario que viene de la API (lo crea o lo actualiza, sin borrar nada)
    @Upsert
    suspend fun guardar(usuario: Usuario)

    // Evita choques con un usuario creado sin conexión que tenga el mismo correo
    @Query("DELETE FROM usuarios WHERE correo = :correo AND id != :id")
    suspend fun eliminarOtrosConCorreo(correo: String, id: Long)

    @Query("SELECT * FROM usuarios WHERE correo = :correo LIMIT 1")
    suspend fun buscarPorCorreo(correo: String): Usuario?

    @Query("SELECT * FROM usuarios WHERE id = :id LIMIT 1")
    suspend fun buscarPorId(id: Long): Usuario?

    // Flow: el perfil se actualiza solo después de editar los datos
    @Query("SELECT * FROM usuarios WHERE id = :id LIMIT 1")
    fun observarPorId(id: Long): Flow<Usuario?>
}
