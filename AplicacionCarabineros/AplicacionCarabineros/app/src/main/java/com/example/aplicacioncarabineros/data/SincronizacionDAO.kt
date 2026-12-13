package com.example.aplicacioncarabineros.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.example.aplicacioncarabineros.model.Alumno
import com.example.aplicacioncarabineros.model.Documento
import com.example.aplicacioncarabineros.model.Grupo
import com.example.aplicacioncarabineros.model.Usuario
import kotlinx.coroutines.flow.Flow

/**
 * Consultas para SINCRONIZAR: buscar lo que se creó sin conexión (id local)
 * y reemplazar su id local por el id que entrega la API (Neon) al subirlo.
 */
@Dao
abstract class SincronizacionDAO {

    // ---- Lo que falta por subir (id local = id >= IdsLocales.MINIMO) ----
    @Query("SELECT * FROM usuarios WHERE id = :id LIMIT 1")
    abstract suspend fun usuario(id: Long): Usuario?

    @Query("SELECT * FROM alumnos WHERE id >= :minimo")
    abstract suspend fun alumnosLocales(minimo: Long): List<Alumno>

    @Query("SELECT * FROM grupos WHERE id >= :minimo")
    abstract suspend fun gruposLocales(minimo: Long): List<Grupo>

    @Query("SELECT id FROM alumnos WHERE grupoId = :grupoId")
    abstract suspend fun idsAlumnosDeGrupo(grupoId: Long): List<Long>

    @Query("SELECT * FROM documentos WHERE id >= :minimo")
    abstract suspend fun documentosLocales(minimo: Long): List<Documento>

    /** Total de registros pendientes de subir (se actualiza solo en la pantalla con Flow) */
    @Query(
        "SELECT (SELECT COUNT(*) FROM usuarios WHERE id >= :minimo) + " +
            "(SELECT COUNT(*) FROM alumnos WHERE id >= :minimo) + " +
            "(SELECT COUNT(*) FROM grupos WHERE id >= :minimo) + " +
            "(SELECT COUNT(*) FROM documentos WHERE id >= :minimo)"
    )
    abstract fun contarPendientes(minimo: Long): Flow<Int>

    // ---- Operaciones básicas ----
    @Upsert
    abstract suspend fun guardarUsuario(usuario: Usuario)

    @Query("UPDATE usuarios SET correo = correo || '#sync' WHERE id = :id")
    abstract suspend fun liberarCorreo(id: Long)

    @Query("UPDATE documentos SET usuarioId = :nuevo WHERE usuarioId = :viejo")
    abstract suspend fun moverDocumentos(viejo: Long, nuevo: Long)

    @Query("DELETE FROM usuarios WHERE id = :id")
    abstract suspend fun eliminarUsuario(id: Long)

    @Query("DELETE FROM alumnos WHERE id = :id")
    abstract suspend fun eliminarAlumno(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun guardarAlumno(alumno: Alumno)

    @Query("DELETE FROM grupos WHERE id = :id")
    abstract suspend fun eliminarGrupo(id: Long)

    @Query("DELETE FROM documentos WHERE id = :id")
    abstract suspend fun eliminarDocumento(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun guardarDocumento(documento: Documento)

    // ---- Cambiar id local -> id del servidor (todo o nada con @Transaction) ----

    /**
     * USUARIO: el correo es único y los documentos apuntan al usuario (clave foránea),
     * así que el orden importa:
     * 1. se "libera" el correo del registro local  2. se guarda el del servidor
     * 3. se mueven sus documentos al id nuevo       4. se borra el registro local
     */
    @Transaction
    open suspend fun migrarUsuario(idLocal: Long, remoto: Usuario) {
        liberarCorreo(idLocal)
        guardarUsuario(remoto)
        moverDocumentos(idLocal, remoto.id)
        eliminarUsuario(idLocal)
    }

    /** ALUMNO: nadie apunta al alumno, basta con borrar el local y guardar el del servidor */
    @Transaction
    open suspend fun migrarAlumno(idLocal: Long, remoto: Alumno) {
        eliminarAlumno(idLocal)
        guardarAlumno(remoto)
    }

    /** DOCUMENTO: igual que el alumno */
    @Transaction
    open suspend fun migrarDocumento(idLocal: Long, remoto: Documento) {
        eliminarDocumento(idLocal)
        guardarDocumento(remoto)
    }
}
