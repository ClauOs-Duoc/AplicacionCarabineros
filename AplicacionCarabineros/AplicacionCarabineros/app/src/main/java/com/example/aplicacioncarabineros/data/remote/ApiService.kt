package com.example.aplicacioncarabineros.data.remote

import com.example.aplicacioncarabineros.model.Alumno
import com.example.aplicacioncarabineros.model.EvaluacionConDetalle
import com.example.aplicacioncarabineros.model.RubricaConCriterios
import com.example.aplicacioncarabineros.model.GrupoConIntegrantes
import com.example.aplicacioncarabineros.model.Usuario
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path

// ---- Datos que viajan entre la app y la API (mismos nombres que en Spring Boot) ----

/** Lo que se envía para iniciar sesión */
data class LoginRequest(
    val correo: String,
    val contrasenaHash: String
)

/** Lo que se envía para crear un grupo: los ids de los alumnos */
data class CrearGrupoRequest(
    val idsAlumnos: List<Long>
)

/** Lo que responde la API al subir un documento (sin el archivo) */
data class DocumentoRemoto(
    val id: Long,
    val usuarioId: Long,
    val titulo: String,
    val nombreOriginal: String,
    val tipo: String,
    val mimeType: String,
    val tamanoBytes: Long,
    val fechaCarga: Long
)

/** Un criterio nuevo (al crear una rúbrica) */
data class CriterioRequest(
    val nombre: String,
    val puntajeMaximo: Int
)

/** Lo que se envía para crear una rúbrica */
data class CrearRubricaRequest(
    val nombre: String,
    val descripcion: String,
    val creadorId: Long,
    val criterios: List<CriterioRequest>
)

/** El nivel elegido en un criterio (LOGRADO, MEDIANAMENTE_LOGRADO, POR_LOGRAR, NO_LOGRADO) */
data class RespuestaCriterio(
    val criterioId: Long,
    val nivel: String
)

/** Lo que se envía para evaluar: alumnoId (individual) O grupoId (grupal) */
data class CrearEvaluacionRequest(
    val rubricaId: Long,
    val alumnoId: Long?,
    val grupoId: Long?,
    val evaluadorId: Long,
    val comentario: String,
    val respuestas: List<RespuestaCriterio>
)

// ---- Peticiones HTTP a la API de Spring Boot ----
interface ApiService {

    // USUARIOS
    @POST("api/usuarios")
    suspend fun registrarUsuario(@Body usuario: Usuario): Usuario

    @POST("api/usuarios/login")
    suspend fun iniciarSesion(@Body datos: LoginRequest): Usuario

    @PUT("api/usuarios/{id}")
    suspend fun actualizarUsuario(@Path("id") id: Long, @Body datos: Usuario): Usuario

    // ALUMNOS
    @GET("api/alumnos")
    suspend fun listarAlumnos(): List<Alumno>

    @POST("api/alumnos")
    suspend fun agregarAlumno(@Body alumno: Alumno): Alumno

    // GRUPOS
    @GET("api/grupos")
    suspend fun listarGrupos(): List<GrupoConIntegrantes>

    @POST("api/grupos")
    suspend fun crearGrupo(@Body datos: CrearGrupoRequest): GrupoConIntegrantes

    // DOCUMENTOS: el archivo completo viaja como multipart (formulario con archivo)
    @Multipart
    @POST("api/documentos")
    suspend fun subirDocumento(
        @Part("usuarioId") usuarioId: RequestBody,
        @Part("titulo") titulo: RequestBody,
        @Part archivo: MultipartBody.Part
    ): DocumentoRemoto

    @DELETE("api/documentos/{id}")
    suspend fun eliminarDocumento(@Path("id") id: Long)

    // RÚBRICAS (solo en la API: son compartidas entre todos los docentes e instructores)
    @GET("api/rubricas")
    suspend fun listarRubricas(): List<RubricaConCriterios>

    @GET("api/rubricas/{id}")
    suspend fun buscarRubrica(@Path("id") id: Long): RubricaConCriterios

    @POST("api/rubricas")
    suspend fun crearRubrica(@Body datos: CrearRubricaRequest): RubricaConCriterios

    @DELETE("api/rubricas/{id}")
    suspend fun eliminarRubrica(@Path("id") id: Long)

    // EVALUACIONES
    @POST("api/evaluaciones")
    suspend fun evaluar(@Body datos: CrearEvaluacionRequest): List<EvaluacionConDetalle>

    @GET("api/evaluaciones/rubrica/{rubricaId}")
    suspend fun evaluacionesDeRubrica(@Path("rubricaId") rubricaId: Long): List<EvaluacionConDetalle>

    @GET("api/evaluaciones/alumno/{alumnoId}")
    suspend fun evaluacionesDeAlumno(@Path("alumnoId") alumnoId: Long): List<EvaluacionConDetalle>
}
