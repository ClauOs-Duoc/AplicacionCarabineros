package com.example.aplicacioncarabineros.data

import com.example.aplicacioncarabineros.data.remote.ApiService
import kotlinx.coroutines.CancellationException

/**
 * Copia a Room (SQLite) lo que hay en la API (Neon): primero los grupos y luego los alumnos,
 * porque cada alumno depende de su grupo (clave foránea).
 * Devuelve true si se pudo actualizar, o false si no hay conexión (en ese caso la pantalla
 * sigue mostrando lo que ya hay en Room).
 */
suspend fun refrescarAlumnosYGrupos(
    api: ApiService,
    alumnoDao: AlumnoDAO,
    grupoDao: GrupoDAO
): Boolean {
    return try {
        val grupos = api.listarGrupos()
        val alumnos = api.listarAlumnos()

        grupos.forEach { conIntegrantes ->
            val grupo = conIntegrantes.grupo
            grupoDao.eliminarOtrosConNumero(grupo.numero, grupo.id)
            grupoDao.guardar(grupo)
        }

        alumnos.forEach { remoto ->
            // Si en el dispositivo el alumno está en un grupo creado sin conexión, se respeta
            val grupoLocal = alumnoDao.buscarConGrupo(remoto.id)
                ?.alumno?.grupoId
                ?.takeIf { IdsLocales.esLocal(it) }
            val alumno = if (remoto.grupoId == null && grupoLocal != null) {
                remoto.copy(grupoId = grupoLocal)
            } else {
                remoto
            }
            alumnoDao.eliminarOtrosConRut(alumno.rut, alumno.id)
            alumnoDao.guardar(alumno)
        }
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }
}