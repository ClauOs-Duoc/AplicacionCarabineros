package com.example.aplicacioncarabineros.data

import com.example.aplicacioncarabineros.data.remote.ApiClient
import com.example.aplicacioncarabineros.data.remote.ApiService
import com.example.aplicacioncarabineros.data.remote.CrearGrupoRequest
import com.example.aplicacioncarabineros.data.remote.LoginRequest
import com.example.aplicacioncarabineros.data.remote.codigoHttp
import com.example.aplicacioncarabineros.data.remote.servidorNoDisponible
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

/** Resultado de sincronizar, para mostrarlo en Inicio */
data class ResultadoSincronizacion(
    val usuarioId: Long,          // puede cambiar si el usuario se creó sin conexión
    val subidos: Int,
    val sinConexion: Boolean,
    val mensaje: String
)

/**
 * SINCRONIZACIÓN: sube a la API (Neon) todo lo que se guardó SIN SEÑAL y después descarga lo último.
 *
 * Orden (cada paso depende del anterior):
 *   1. Usuario      -> los documentos y evaluaciones necesitan su id del servidor
 *   2. Alumnos      -> los grupos necesitan los ids de sus alumnos
 *   3. Grupos
 *   4. Documentos   -> se sube el archivo completo
 *   5. Evaluaciones -> la cola de rúbricas evaluadas sin señal
 *   6. Descargar    -> Room queda igual que Neon
 *
 * Si se pierde la señal a mitad de camino, se detiene: lo que falta queda pendiente para la próxima vez.
 */
class SincronizacionRepository(
    private val dao: SincronizacionDAO,
    private val alumnoDao: AlumnoDAO,
    private val grupoDao: GrupoDAO,
    private val rubricas: RubricaRepository,
    private val api: ApiService = ApiClient.servicio
) {

    /** Cantidad de registros guardados solo en el teléfono (se actualiza solo) */
    fun pendientesLocales(): Flow<Int> = dao.contarPendientes(IdsLocales.MINIMO)

    fun evaluacionesPendientes(): Int = rubricas.pendientes()

    /** Señal interna para cortar la sincronización cuando no hay servidor */
    private class SinServidor : Exception()

    suspend fun sincronizar(usuarioIdActual: Long): ResultadoSincronizacion {
        var usuarioId = usuarioIdActual
        var subidos = 0
        return try {
            // 0. ¿Hay servidor? (si no, no se toca nada)
            red { api.listarGrupos() }

            // 1. USUARIO creado sin conexión
            if (IdsLocales.esLocal(usuarioId)) {
                usuarioId = subirUsuario(usuarioId)
                subidos++
            }

            // 2. ALUMNOS creados sin conexión
            for (alumno in dao.alumnosLocales(IdsLocales.MINIMO)) {
                val remoto = try {
                    red { api.agregarAlumno(alumno.copy(id = 0, grupoId = null)) }
                } catch (e: SinServidor) {
                    throw e
                } catch (e: Exception) {
                    if (e.codigoHttp() != 409) throw e
                    // 409: ese RUT ya estaba en Neon (lo agregó otro docente) -> se usa ese
                    red { api.listarAlumnos() }.firstOrNull { it.rut == alumno.rut } ?: continue
                }
                // se conserva el grupo local; al descargar (paso 6) queda el grupo del servidor
                dao.migrarAlumno(alumno.id, remoto.copy(grupoId = alumno.grupoId))
                subidos++
            }

            // 3. GRUPOS creados sin conexión (solo si TODOS sus alumnos ya están en Neon)
            for (grupo in dao.gruposLocales(IdsLocales.MINIMO)) {
                val ids = dao.idsAlumnosDeGrupo(grupo.id)
                if (ids.isEmpty()) {
                    dao.eliminarGrupo(grupo.id)
                    continue
                }
                if (ids.any { IdsLocales.esLocal(it) }) continue // falta subir algún alumno
                try {
                    val creado = red { api.crearGrupo(CrearGrupoRequest(ids)) }
                    grupoDao.guardarDesdeServidor(creado.grupo, ids)
                    if (creado.grupo.id != grupo.id) dao.eliminarGrupo(grupo.id)
                    subidos++
                } catch (e: SinServidor) {
                    throw e
                } catch (e: Exception) {
                    // 409: otro docente ya agrupó a esos alumnos en Neon -> manda el servidor
                    if (e.codigoHttp() == 409) dao.eliminarGrupo(grupo.id) else throw e
                }
            }

            // 4. DOCUMENTOS cargados sin conexión (de usuarios que ya están en Neon)
            for (documento in dao.documentosLocales(IdsLocales.MINIMO)) {
                if (IdsLocales.esLocal(documento.usuarioId)) continue
                val archivo = File(documento.rutaArchivo)
                if (!archivo.exists()) continue
                val remoto = red {
                    api.subirDocumento(
                        usuarioId = documento.usuarioId.toString().toRequestBody(TEXTO),
                        titulo = documento.titulo.toRequestBody(TEXTO),
                        archivo = MultipartBody.Part.createFormData(
                            "archivo",
                            nombreConExtension(documento.nombreOriginal, documento.tipo),
                            archivo.asRequestBody(documento.mimeType.toMediaType())
                        )
                    )
                }
                dao.migrarDocumento(documento.id, documento.copy(id = remoto.id, fechaCarga = remoto.fechaCarga))
                subidos++
            }

            // 5. EVALUACIONES hechas sin señal
            val (enviadas, descartadas) = rubricas.enviarPendientes()
            subidos += enviadas

            // 6. DESCARGAR lo último del servidor
            refrescarAlumnosYGrupos(api, alumnoDao, grupoDao)
            runCatching { rubricas.listar() }

            val quedan = rubricas.pendientes()
            ResultadoSincronizacion(
                usuarioId = usuarioId,
                subidos = subidos,
                sinConexion = false,
                mensaje = when {
                    quedan > 0 -> "Se perdió la conexión: quedan $quedan evaluaciones por enviar"
                    descartadas > 0 -> "Sincronizado ($subidos subidos, $descartadas evaluaciones descartadas)"
                    subidos > 0 -> "Sincronizado: $subidos cambios subidos a la nube"
                    else -> "Todo sincronizado"
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: SinServidor) {
            ResultadoSincronizacion(usuarioId, subidos, sinConexion = true,
                mensaje = "Sin conexión: los cambios quedan guardados en el teléfono")
        } catch (e: IllegalStateException) {
            ResultadoSincronizacion(usuarioId, subidos, sinConexion = false, mensaje = e.message ?: "No se pudo sincronizar")
        } catch (e: Exception) {
            ResultadoSincronizacion(usuarioId, subidos, sinConexion = false,
                mensaje = "No se pudo sincronizar: ${e.message ?: "error del servidor"}")
        }
    }

    /** Sube el usuario creado sin conexión (o lo encuentra si ya existía) y cambia su id en Room */
    private suspend fun subirUsuario(idLocal: Long): Long {
        val local = dao.usuario(idLocal) ?: return idLocal
        val remoto = try {
            red { api.registrarUsuario(local.copy(id = 0)) }
        } catch (e: SinServidor) {
            throw e
        } catch (e: Exception) {
            if (e.codigoHttp() != 409) throw e
            // 409: ese correo ya existe en Neon -> se entra con la misma contraseña
            try {
                red { api.iniciarSesion(LoginRequest(local.correo, local.contrasenaHash)) }
            } catch (e2: SinServidor) {
                throw e2
            } catch (e2: Exception) {
                throw IllegalStateException(
                    "El correo ${local.correo} ya existe en el servidor con otra contraseña. " +
                        "Inicia sesión con esa cuenta."
                )
            }
        }
        dao.migrarUsuario(idLocal, remoto)
        return remoto.id
    }

    /** Ejecuta una llamada a la API; si no hay servidor, corta la sincronización */
    private suspend fun <T> red(llamada: suspend () -> T): T = try {
        llamada()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (e.servidorNoDisponible()) throw SinServidor() else throw e
    }

    private fun nombreConExtension(nombre: String, tipo: String): String {
        val extension = nombre.substringAfterLast('.', "").lowercase()
        return when {
            extension.isNotEmpty() -> nombre
            tipo == "PDF" -> "$nombre.pdf"
            else -> "$nombre.docx"
        }
    }

    companion object {
        private val TEXTO = "text/plain; charset=utf-8".toMediaType()
    }
}
