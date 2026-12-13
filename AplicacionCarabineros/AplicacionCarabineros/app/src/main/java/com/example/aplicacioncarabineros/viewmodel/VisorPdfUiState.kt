package com.example.aplicacioncarabineros.viewmodel

import com.example.aplicacioncarabineros.LectorPdf

/** Estado del visor: el lector del PDF abierto, o el error si no se pudo abrir. */
data class VisorPdfUiState(
    val lector: LectorPdf? = null,
    val error: String? = null
)