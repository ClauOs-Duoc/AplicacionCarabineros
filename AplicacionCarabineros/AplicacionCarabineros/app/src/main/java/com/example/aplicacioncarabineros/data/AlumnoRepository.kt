package com.example.aplicacioncarabineros.data

import com.example.aplicacioncarabineros.data.remote.ApiClient
import com.example.aplicacioncarabineros.data.remote.ApiService
import com.example.aplicacioncarabineros.data.remote.codigoHttp
import com.example.aplicacioncarabineros.data.remote.esFalloDeConexion
import com.example.aplicacioncarabineros.data.remote.servidorNoDisponible
import com.example.aplicacioncarabineros.model.Alumno
import com.example.aplicacioncarabineros.model.AlumnoConGrupo
import com.example.aplicacioncarabineros.util.Validaciones
import kotlinx.coroutines.flow.Flow

/**
 * Repositorio de alumnos.
 * Con conexión: guarda en la API (Neon) y deja una copia en Room (SQLite).
 * Sin conexión: usa solo Room.
 * grupoDao solo lo necesita la lista de alumnos, para poder actualizarse desde la API.
 */
class AlumnoRepository(
    private val dao: AlumnoDAO,
    private val grupoDao: GrupoDAO? = null,
    private val api: ApiService = ApiClient.servicio
) {

    // Flow: la lista se actualiza sola cuando cambia Room
    fun obtenerAlumnos(): Flow<List<AlumnoConGrupo>> = dao.listarConGrupo()

    fun contar(): Flow<Int> = dao.contar()

    suspend fun buscarPorId(id: Long): AlumnoConGrupo? = dao.buscarConGrupo(id)

    /** Actualiza Room con lo que hay en la API. Devuelve false si no hay conexión. */
    suspend fun refrescar(): Boolean {
        val grupos = grupoDao ?: return false
        return refrescarAlumnosYGrupos(api, dao, grupos)
    }

    /** Devuelve false si ya existe un alumno con ese RUT */
    suspend fun agregarAlumno(nombreCompleto: String, rut: String, telefono: String, correo: String): Boolean {
        val rutFormateado = Validaciones.formatearRut(rut)
        if (dao.buscarPorRut(rutFormateado) != null) return false

        val nuevo = Alumno(
            nombreCompleto = nombreCompleto.trim(),
            rut = rutFormateado,
            telefono = telefono.trim(),
            correo = correo.trim().lowercase()
        )

        try {
            // CON CONEXIÓN: se guarda en la API (Neon) y se copia a Room con el mismo id
            val creado = api.agregarAlumno(nuevo)
            dao.eliminarOtrosConRut(creado.rut, creado.id)
            dao.guardar(creado)
            return true
        } catch (e: Exception) {
            when {
                e.codigoHttp() == 409 -> return false   // ese RUT ya existe en Neon
                !e.servidorNoDisponible() -> throw e
            }
        }

        // SIN CONEXIÓN: se guarda solo en Room, con un id local
        dao.insertar(nuevo.copy(id = IdsLocales.nuevo()))
        return true
    }
}