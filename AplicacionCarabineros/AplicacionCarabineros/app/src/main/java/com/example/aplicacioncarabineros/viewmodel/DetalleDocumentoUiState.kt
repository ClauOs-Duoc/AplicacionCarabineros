package com.example.aplicacioncarabineros.viewmodel

import com.example.aplicacioncarabineros.model.Documento

/** Datos que muestra la pantalla de detalle de un documento. */
data class DetalleDocumentoUiState(
    val cargando: Boolean = true,
    // null y cargando = false: no existe, fue eliminado o no es del usuario conectado
    val documento: Documento? = null,
    val mostrarConfirmacion: Boolean = false,
    val eliminando: Boolean = false,
    // true cuando se eliminó: la pantalla avisa y se cierra
    val documentoEliminado: Boolean = false,
    val errorCarga: String? = null,
    val errorEliminar: String? = null
)