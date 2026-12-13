package com.example.aplicacioncarabineros.data

import com.example.aplicacioncarabineros.data.remote.ApiClient
import com.example.aplicacioncarabineros.data.remote.ApiService
import com.example.aplicacioncarabineros.data.remote.CrearGrupoRequest
import com.example.aplicacioncarabineros.data.remote.codigoHttp
import com.example.aplicacioncarabineros.data.remote.esFalloDeConexion
import com.example.aplicacioncarabineros.model.Alumno
import com.example.aplicacioncarabineros.model.GrupoConIntegrantes
import kotlinx.coroutines.flow.Flow

/**
 * Repositorio de grupos.
 * Con conexión: crea el grupo en la API (Neon) y deja una copia en Room (SQLite).
 * Sin conexión: lo crea solo en Room.
 */
class GrupoRepository(
    private val grupoDao: GrupoDAO,
    private val alumnoDao: AlumnoDAO,
    private val api: ApiService = ApiClient.servicio
) {

    fun obtenerGrupos(): Flow<List<GrupoConIntegrantes>> = grupoDao.listarConIntegrantes()

    // alumnos que no están en ningún grupo
    fun obtenerAlumnosSinGrupo(): Flow<List<Alumno>> = alumnoDao.listarSinGrupo()

    fun contar(): Flow<Int> = grupoDao.contar()

    /** Actualiza Room con lo que hay en la API. Devuelve false si no hay conexión. */
    suspend fun refrescar(): Boolean = refrescarAlumnosYGrupos(api, alumnoDao, grupoDao)

    /** Crea el grupo con los alumnos elegidos y devuelve su número */
    suspend fun agregarGrupo(integrantes: List<Alumno>): Int {
        val ids = integrantes.map { it.id }

        // Solo se puede crear en la API si TODOS los alumnos existen en Neon
        if (ids.none { IdsLocales.esLocal(it) }) {
            try {
                val creado = api.crearGrupo(CrearGrupoRequest(ids))
                grupoDao.guardarDesdeServidor(creado.grupo, ids)
                return creado.grupo.numero
            } catch (e: Exception) {
                when {
                    e.codigoHttp() == 409 -> {
                        // Room estaba desactualizado: algún alumno ya tiene grupo en Neon
                        refrescar()
                        throw IllegalStateException("Alguno de los alumnos ya pertenece a otro grupo")
                    }
                    e.codigoHttp() == 404 || e.esFalloDeConexion() -> {
                        // la API no está disponible: el grupo se crea solo en el dispositivo
                    }
                    else -> throw e
                }
            }
        }

        // SIN CONEXIÓN (o con alumnos creados sin conexión): se crea solo en Room
        return grupoDao.crearGrupoLocal(IdsLocales.nuevo(), ids)
    }
}