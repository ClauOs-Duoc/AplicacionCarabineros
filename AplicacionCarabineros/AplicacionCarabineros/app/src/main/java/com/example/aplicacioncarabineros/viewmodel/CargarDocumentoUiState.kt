package com.example.aplicacioncarabineros.viewmodel

import android.net.Uri
import com.example.aplicacioncarabineros.util.ArchivoUtils
import com.example.aplicacioncarabineros.util.Validaciones

/** Todo lo que necesita la pantalla de cargar un documento. */
data class CargarDocumentoUiState(
    val uriSeleccionada: Uri? = null,
    // Nombre, tamaño y tipo del archivo elegido (null = aún no elige)
    val infoArchivo: ArchivoUtils.InfoArchivo? = null,
    val titulo: String = "",
    val intentoEnviar: Boolean = false,
    val guardando: Boolean = false,
    val errorGeneral: String? = null,
    // true cuando el documento se guardó: la pantalla avisa y se cierra
    val documentoGuardado: Boolean = false
) {
    // El error de tipo/tamaño se muestra apenas se elige; el de "falta archivo" al enviar
    val errorArchivo: String?
        get() = if (infoArchivo != null || intentoEnviar) ArchivoUtils.validarArchivo(infoArchivo) else null

    val errorTitulo: String?
        get() = if (intentoEnviar) Validaciones.validarTitulo(titulo) else null
}