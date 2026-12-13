package com.example.aplicacioncarabineros.viewmodel

import com.example.aplicacioncarabineros.model.Documento

/** Datos que muestra la lista de documentos, incluido el filtro elegido. */
data class ListaDocumentosUiState(
    val cargando: Boolean = true,
    val documentos: List<Documento> = emptyList(),
    val filtro: String = FILTRO_TODOS
) {
    // Los documentos que se muestran según el chip elegido
    val filtrados: List<Documento>
        get() = when (filtro) {
            Documento.TIPO_PDF -> documentos.filter { it.tipo == Documento.TIPO_PDF }
            Documento.TIPO_WORD -> documentos.filter { it.tipo == Documento.TIPO_WORD }
            else -> documentos
        }

    companion object {
        const val FILTRO_TODOS = "TODOS"
    }
}