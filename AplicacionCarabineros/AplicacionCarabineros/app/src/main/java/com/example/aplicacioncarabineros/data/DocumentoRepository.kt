package com.example.aplicacioncarabineros.data

import android.content.Context
import android.net.Uri
import com.example.aplicacioncarabineros.data.remote.ApiClient
import com.example.aplicacioncarabineros.data.remote.ApiService
import com.example.aplicacioncarabineros.data.remote.codigoHttp
import com.example.aplicacioncarabineros.data.remote.esFalloDeConexion
import com.example.aplicacioncarabineros.model.Documento
import com.example.aplicacioncarabineros.util.ArchivoUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

/**
 * Repositorio de documentos.
 * Se encarga de TRES cosas a la vez: el archivo físico en el teléfono, el registro en Room
 * (SQLite) y, si hay conexión, la copia completa del archivo en la API (Neon).
 */
class DocumentoRepository(
    private val dao: DocumentoDAO,
    private val api: ApiService = ApiClient.servicio
) {

    fun listar(usuarioId: Long): Flow<List<Documento>> = dao.listarPorUsuario(usuarioId)

    fun contar(usuarioId: Long): Flow<Int> = dao.contarPorUsuario(usuarioId)

    suspend fun buscarPorId(id: Long): Documento? = dao.buscarPorId(id)

    /**
     * CARGAR: copia el archivo elegido a la memoria interna de la app,
     * lo sube completo a la API (si hay conexión) y guarda sus datos en Room.
     */
    suspend fun guardar(context: Context, uri: Uri, titulo: String, usuarioId: Long) {
        withContext(Dispatchers.IO) { // Trabajo pesado fuera del hilo de la interfaz
            val info = ArchivoUtils.obtenerInfo(context, uri)
            val archivo = ArchivoUtils.copiarAMemoriaInterna(context, uri, info.extension)

            // Por defecto: documento solo del dispositivo, con id local
            var id = IdsLocales.nuevo()
            var fechaCarga = System.currentTimeMillis()

            // Solo se puede subir si el usuario existe en Neon (no fue creado sin conexión)
            if (!IdsLocales.esLocal(usuarioId)) {
                try {
                    // La API deduce el tipo por la extensión, así que se asegura que el nombre la tenga
                    val nombreEnvio = if (info.nombre.substringAfterLast('.', "").lowercase() == info.extension) {
                        info.nombre
                    } else {
                        "${info.nombre}.${info.extension}"
                    }
                    val texto = "text/plain; charset=utf-8".toMediaType()
                    val cuerpoArchivo = archivo.asRequestBody(info.mimeType.toMediaType())
                    val parteArchivo = MultipartBody.Part.createFormData("archivo", nombreEnvio, cuerpoArchivo)

                    // CON CONEXIÓN: el archivo COMPLETO se sube a Neon
                    val remoto = api.subirDocumento(
                        usuarioId = usuarioId.toString().toRequestBody(texto),
                        titulo = titulo.trim().toRequestBody(texto),
                        archivo = parteArchivo
                    )
                    id = remoto.id                 // mismo id en Neon y en Room
                    fechaCarga = remoto.fechaCarga
                } catch (e: Exception) {
                    when {
                        e.codigoHttp() == 404 || e.esFalloDeConexion() -> {
                            // la API no está disponible: queda solo en el dispositivo
                        }
                        else -> {
                            archivo.delete() // no deja un archivo huérfano si falló
                            throw e
                        }
                    }
                }
            }

            dao.insertar(
                Documento(
                    id = id,
                    usuarioId = usuarioId,
                    titulo = titulo.trim(),
                    nombreOriginal = info.nombre,
                    tipo = info.tipo,
                    mimeType = info.mimeType,
                    rutaArchivo = archivo.absolutePath,
                    tamanoBytes = info.tamanoBytes,
                    fechaCarga = fechaCarga
                )
            )
        }
    }

    /** ELIMINAR: borra el documento en la API (si existe allí), el archivo físico y el registro de Room. */
    suspend fun eliminar(documento: Documento) {
        withContext(Dispatchers.IO) {
            if (!IdsLocales.esLocal(documento.id)) {
                try {
                    api.eliminarDocumento(documento.id)
                } catch (e: Exception) {
                    when {
                        e.codigoHttp() == 404 || e.esFalloDeConexion() -> {
                            // ya no existe en la API o no hay conexión: se borra igual en el dispositivo
                        }
                        else -> throw e
                    }
                }
            }
            File(documento.rutaArchivo).delete()
            dao.eliminar(documento)
        }
    }
}