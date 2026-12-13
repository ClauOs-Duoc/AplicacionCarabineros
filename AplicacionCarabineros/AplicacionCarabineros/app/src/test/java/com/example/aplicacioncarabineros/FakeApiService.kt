package com.example.aplicacioncarabineros

import com.example.aplicacioncarabineros.data.remote.ApiService
import com.example.aplicacioncarabineros.data.remote.CrearEvaluacionRequest
import com.example.aplicacioncarabineros.data.remote.CrearGrupoRequest
import com.example.aplicacioncarabineros.data.remote.CrearRubricaRequest
import com.example.aplicacioncarabineros.data.remote.DocumentoRemoto
import com.example.aplicacioncarabineros.data.remote.LoginRequest
import com.example.aplicacioncarabineros.model.Alumno
import com.example.aplicacioncarabineros.model.Criterio
import com.example.aplicacioncarabineros.model.DetalleEvaluacion
import com.example.aplicacioncarabineros.model.Evaluacion
import com.example.aplicacioncarabineros.model.EvaluacionConDetalle
import com.example.aplicacioncarabineros.model.Rubrica
import com.example.aplicacioncarabineros.model.RubricaConCriterios
import com.example.aplicacioncarabineros.util.Calificaciones
import com.example.aplicacioncarabineros.util.NivelLogro
import com.example.aplicacioncarabineros.model.Grupo
import com.example.aplicacioncarabineros.model.GrupoConIntegrantes
import com.example.aplicacioncarabineros.model.Usuario
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/** Crea el error que Retrofit lanza cuando la API responde con un código como 409 o 404. */
fun errorHttp(codigo: Int): HttpException =
    HttpException(Response.error<Any>(codigo, "".toResponseBody()))

/** Solo se usa en test/. Imita a la API de Spring Boot con listas en memoria. */
class FakeApiService : ApiService {

    // ---- Cómo se comporta el "servidor" en cada prueba ----
    var sinConexion = false        // true = lanza IOException, como si no hubiera internet
    var codigoError: Int? = null   // por ejemplo 409, 404 o 500: la API responde con ese error

    // ---- Los datos que "tiene" el servidor ----
    val usuarios = mutableListOf<Usuario>()
    val alumnos = mutableListOf<Alumno>()
    val grupos = mutableListOf<GrupoConIntegrantes>()
    val documentosEliminados = mutableListOf<Long>()
    val rubricas = mutableListOf<RubricaConCriterios>()
    val evaluaciones = mutableListOf<EvaluacionConDetalle>()
    var ultimaEvaluacionEnviada: CrearEvaluacionRequest? = null

    // Cuántas veces se llamó a la API (sirve para comprobar que NO se llamó)
    var llamadas = 0
    private var siguienteId = 1L

    private fun simularRed() {
        llamadas++
        if (sinConexion) throw IOException("Sin conexión (simulado)")
        codigoError?.let { throw errorHttp(it) }
    }

    override suspend fun registrarUsuario(usuario: Usuario): Usuario {
        simularRed()
        val creado = usuario.copy(id = siguienteId++)
        usuarios.add(creado)
        return creado
    }

    override suspend fun iniciarSesion(datos: LoginRequest): Usuario {
        simularRed()
        return usuarios.firstOrNull {
            it.correo == datos.correo && it.contrasenaHash == datos.contrasenaHash
        } ?: throw errorHttp(401)
    }

    override suspend fun actualizarUsuario(id: Long, datos: Usuario): Usuario {
        simularRed()
        val indice = usuarios.indexOfFirst { it.id == id }
        if (indice < 0) throw errorHttp(404)
        val actualizado = datos.copy(id = id)
        usuarios[indice] = actualizado
        return actualizado
    }

    override suspend fun listarAlumnos(): List<Alumno> {
        simularRed()
        return alumnos.toList()
    }

    override suspend fun agregarAlumno(alumno: Alumno): Alumno {
        simularRed()
        val creado = alumno.copy(id = siguienteId++)
        alumnos.add(creado)
        return creado
    }

    override suspend fun listarGrupos(): List<GrupoConIntegrantes> {
        simularRed()
        return grupos.toList()
    }

    override suspend fun crearGrupo(datos: CrearGrupoRequest): GrupoConIntegrantes {
        simularRed()
        val numero = (grupos.maxOfOrNull { it.grupo.numero } ?: 0) + 1
        val grupo = Grupo(id = siguienteId++, numero = numero)
        val integrantes = alumnos
            .filter { it.id in datos.idsAlumnos }
            .map { it.copy(grupoId = grupo.id) }
        val creado = GrupoConIntegrantes(grupo, integrantes)
        grupos.add(creado)
        return creado
    }

    // La subida de archivos necesita el Context de Android, así que no se prueba en test/
    override suspend fun subirDocumento(
        usuarioId: RequestBody,
        titulo: RequestBody,
        archivo: MultipartBody.Part
    ): DocumentoRemoto = throw UnsupportedOperationException("No se prueba en test/")

    override suspend fun eliminarDocumento(id: Long) {
        simularRed()
        documentosEliminados.add(id)
    }

    // ---- RÚBRICAS (imita a RubricaController y EvaluacionController) ----

    override suspend fun listarRubricas(): List<RubricaConCriterios> {
        simularRed()
        return rubricas.toList()
    }

    override suspend fun buscarRubrica(id: Long): RubricaConCriterios {
        simularRed()
        return rubricas.firstOrNull { it.rubrica.id == id } ?: throw errorHttp(404)
    }

    override suspend fun crearRubrica(datos: CrearRubricaRequest): RubricaConCriterios {
        simularRed()
        if (datos.nombre.isBlank() || datos.criterios.isEmpty()) throw errorHttp(400)
        val rubrica = Rubrica(siguienteId++, datos.nombre, datos.descripcion, datos.creadorId, "Docente prueba", 0L)
        val criterios = datos.criterios.mapIndexed { i, c ->
            Criterio(siguienteId++, rubrica.id, c.nombre, c.puntajeMaximo, i + 1)
        }
        val creada = RubricaConCriterios(rubrica, criterios)
        rubricas.add(creada)
        return creada
    }

    override suspend fun eliminarRubrica(id: Long) {
        simularRed()
        if (rubricas.none { it.rubrica.id == id }) throw errorHttp(404)
        if (evaluaciones.any { it.evaluacion.rubricaId == id }) throw errorHttp(409)
        rubricas.removeAll { it.rubrica.id == id }
    }

    override suspend fun evaluar(datos: CrearEvaluacionRequest): List<EvaluacionConDetalle> {
        simularRed()
        ultimaEvaluacionEnviada = datos
        val rubrica = rubricas.firstOrNull { it.rubrica.id == datos.rubricaId } ?: throw errorHttp(404)
        val niveles = datos.respuestas.associate { it.criterioId to NivelLogro.desde(it.nivel) }
        if (rubrica.criterios.any { niveles[it.id] == null }) throw errorHttp(400)

        val detalles = rubrica.criterios.map { c ->
            DetalleEvaluacion(0, 0, c.id, c.nombre, niveles.getValue(c.id)!!.name,
                Calificaciones.puntaje(c.puntajeMaximo, niveles.getValue(c.id)!!), c.puntajeMaximo)
        }
        val obtenido = detalles.sumOf { it.puntaje }
        val maximo = rubrica.puntajeTotal
        val evaluados = if (datos.grupoId != null) {
            alumnos.filter { it.grupoId == datos.grupoId }
        } else {
            alumnos.filter { it.id == datos.alumnoId }
        }
        if (evaluados.isEmpty()) throw errorHttp(404)
        val creadas = evaluados.map { alumno ->
            EvaluacionConDetalle(
                Evaluacion(siguienteId++, rubrica.rubrica.id, alumno.id, alumno.nombreCompleto, null,
                    datos.evaluadorId, "Docente prueba", "Docente", obtenido, maximo,
                    Calificaciones.nota(obtenido, maximo), datos.comentario, 0L),
                detalles
            )
        }
        evaluaciones.addAll(creadas)
        return creadas
    }

    override suspend fun evaluacionesDeRubrica(rubricaId: Long): List<EvaluacionConDetalle> {
        simularRed()
        return evaluaciones.filter { it.evaluacion.rubricaId == rubricaId }
    }

    override suspend fun evaluacionesDeAlumno(alumnoId: Long): List<EvaluacionConDetalle> {
        simularRed()
        return evaluaciones.filter { it.evaluacion.alumnoId == alumnoId }
    }
}
