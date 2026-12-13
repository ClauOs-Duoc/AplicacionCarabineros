package com.example.aplicacioncarabineros.data

import com.example.aplicacioncarabineros.data.remote.ApiClient
import com.example.aplicacioncarabineros.data.remote.ApiService
import com.example.aplicacioncarabineros.data.remote.CrearEvaluacionRequest
import com.example.aplicacioncarabineros.data.remote.CrearRubricaRequest
import com.example.aplicacioncarabineros.data.remote.CriterioRequest
import com.example.aplicacioncarabineros.data.remote.RespuestaCriterio
import com.example.aplicacioncarabineros.data.remote.esFalloDeConexion
import com.example.aplicacioncarabineros.data.remote.servidorNoDisponible
import com.example.aplicacioncarabineros.model.EvaluacionConDetalle
import com.example.aplicacioncarabineros.model.RubricaConCriterios
import com.example.aplicacioncarabineros.util.Calificaciones
import com.example.aplicacioncarabineros.util.NivelLogro
import kotlinx.coroutines.CancellationException

/** Datos leídos + si vienen de la copia local porque no había conexión */
data class Lectura<T>(val datos: T, val sinConexion: Boolean = false)

/** Resultado de evaluar: la nota y si quedó PENDIENTE de enviar (se evaluó sin señal) */
data class ResultadoEvaluacion(
    val nota: Double,
    val puntajeObtenido: Double,
    val puntajeMaximo: Int,
    val alumnosEvaluados: Int,
    val pendiente: Boolean
)

/**
 * Repositorio de RÚBRICAS y EVALUACIONES.
 * - La fuente oficial es la API (Neon): las rúbricas son compartidas entre todos los docentes.
 * - SIN SEÑAL: se muestran desde la copia local (AlmacenRubricas) y las evaluaciones
 *   quedan en una COLA que se envía al sincronizar (enviarPendientes).
 * - Crear una rúbrica nueva sí necesita conexión.
 */
class RubricaRepository(
    private val api: ApiService = ApiClient.servicio,
    private val almacen: AlmacenRubricas = AlmacenRubricasMemoria()
) {

    suspend fun listar(): Lectura<List<RubricaConCriterios>> = try {
        val lista = api.listarRubricas()
        almacen.guardarRubricas(lista) // copia para usar sin señal
        Lectura(lista)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (!e.servidorNoDisponible()) throw e
        val copia = almacen.leerRubricas()
        if (copia.isEmpty()) throw e // nunca se descargaron: no hay nada que mostrar
        Lectura(copia, sinConexion = true)
    }

    suspend fun buscar(id: Long): Lectura<RubricaConCriterios> = try {
        Lectura(api.buscarRubrica(id))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (!e.esSinConexion()) throw e
        val copia = almacen.leerRubricas().firstOrNull { it.rubrica.id == id } ?: throw e
        Lectura(copia, sinConexion = true)
    }

    /**
     * Crea la rúbrica (NECESITA CONEXIÓN). criterios = lista de (nombre, puntaje máximo).
     * Lanza IllegalArgumentException si el usuario se creó sin conexión y aún no se sincroniza.
     */
    suspend fun crear(
        nombre: String,
        descripcion: String,
        creadorId: Long,
        criterios: List<Pair<String, Int>>
    ): RubricaConCriterios {
        exigirUsuarioEnServidor(creadorId)
        val creada = api.crearRubrica(
            CrearRubricaRequest(
                nombre = nombre.trim(),
                descripcion = descripcion.trim(),
                creadorId = creadorId,
                criterios = criterios.map { (nombreCriterio, puntaje) ->
                    CriterioRequest(nombreCriterio.trim(), puntaje)
                }
            )
        )
        almacen.guardarRubricas(listOf(creada) + almacen.leerRubricas().filter { it.rubrica.id != creada.rubrica.id })
        return creada
    }

    suspend fun eliminar(id: Long) {
        api.eliminarRubrica(id)
        almacen.guardarRubricas(almacen.leerRubricas().filter { it.rubrica.id != id })
    }

    /**
     * Evalúa a UN alumno (alumnoId) o a un GRUPO (grupoId).
     * CON SEÑAL: la API calcula y guarda la nota oficial.
     * SIN SEÑAL: se calcula la nota con la misma fórmula, se guarda en la cola y se envía al sincronizar.
     * cantidadAlumnos = 1 (alumno) o el número de integrantes del grupo (para mostrarlo).
     */
    suspend fun evaluar(
        rubrica: RubricaConCriterios,
        alumnoId: Long?,
        grupoId: Long?,
        evaluadorId: Long,
        comentario: String,
        niveles: Map<Long, NivelLogro>,
        cantidadAlumnos: Int = 1
    ): ResultadoEvaluacion {
        require((alumnoId == null) != (grupoId == null)) { "Elige un alumno o un grupo" }
        exigirUsuarioEnServidor(evaluadorId)
        val solicitud = CrearEvaluacionRequest(
            rubricaId = rubrica.rubrica.id,
            alumnoId = alumnoId,
            grupoId = grupoId,
            evaluadorId = evaluadorId,
            comentario = comentario.trim(),
            respuestas = niveles.map { (criterioId, nivel) -> RespuestaCriterio(criterioId, nivel.name) }
        )
        return try {
            val guardadas = api.evaluar(solicitud)
            val primera = guardadas.first().evaluacion
            ResultadoEvaluacion(primera.nota, primera.puntajeObtenido, primera.puntajeMaximo, guardadas.size, pendiente = false)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!e.esSinConexion()) throw e
            // SIN SEÑAL: a la cola
            almacen.guardarPendientes(almacen.leerPendientes() + solicitud)
            val obtenido = rubrica.criterios.sumOf { c ->
                niveles[c.id]?.let { Calificaciones.puntaje(c.puntajeMaximo, it) } ?: 0.0
            }
            ResultadoEvaluacion(
                nota = Calificaciones.nota(obtenido, rubrica.puntajeTotal),
                puntajeObtenido = obtenido,
                puntajeMaximo = rubrica.puntajeTotal,
                alumnosEvaluados = cantidadAlumnos,
                pendiente = true
            )
        }
    }

    suspend fun resultados(rubricaId: Long): Lectura<List<EvaluacionConDetalle>> = try {
        val lista = api.evaluacionesDeRubrica(rubricaId)
        almacen.guardarResultados(rubricaId, lista)
        Lectura(lista)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (!e.esSinConexion()) throw e
        Lectura(almacen.leerResultados(rubricaId), sinConexion = true)
    }

    suspend fun evaluacionesDeAlumno(alumnoId: Long): List<EvaluacionConDetalle> =
        api.evaluacionesDeAlumno(alumnoId)

    /** Cuántas evaluaciones hechas sin señal faltan por enviar (en total o de una rúbrica) */
    fun pendientes(rubricaId: Long? = null): Int =
        almacen.leerPendientes().count { rubricaId == null || it.rubricaId == rubricaId }

    /**
     * SINCRONIZAR: envía la cola de evaluaciones hechas sin señal.
     * Se detiene si se vuelve a perder la conexión (lo que falta queda para la próxima vez).
     * Las que el servidor rechaza (rúbrica o alumno ya no existen) se descartan.
     * Devuelve (enviadas, descartadas).
     */
    suspend fun enviarPendientes(): Pair<Int, Int> {
        val cola = almacen.leerPendientes().toMutableList()
        var enviadas = 0
        var descartadas = 0
        while (cola.isNotEmpty()) {
            try {
                api.evaluar(cola.first())
                enviadas++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e.esSinConexion()) break
                descartadas++ // 400 / 404: datos que ya no son válidos en el servidor
            }
            cola.removeAt(0)
            almacen.guardarPendientes(cola) // se guarda en cada paso por si la app se cierra
        }
        return enviadas to descartadas
    }

    // Un usuario creado sin conexión tiene un id local: no existe en Neon y la API respondería 404
    private fun exigirUsuarioEnServidor(usuarioId: Long) {
        require(!IdsLocales.esLocal(usuarioId)) {
            "Tu cuenta aún no está en el servidor. Conéctate a internet y toca \"Sincronizar\" en Inicio."
        }
    }

    // Sin internet o servidor caído (en un id concreto, 404 sí significa "no existe", por eso no se usa aquí)
    private fun Exception.esSinConexion(): Boolean = esFalloDeConexion()
}
