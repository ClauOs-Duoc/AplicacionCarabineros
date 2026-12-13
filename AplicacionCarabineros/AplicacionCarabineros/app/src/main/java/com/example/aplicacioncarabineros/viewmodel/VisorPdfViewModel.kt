package com.example.aplicacioncarabineros.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.aplicacioncarabineros.LectorPdf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Abre el PDF una sola vez y lo mantiene abierto aunque se gire la pantalla.
 * Cuando la pantalla se cierra de verdad, libera el archivo (onCleared).
 */
class VisorPdfViewModel(ruta: String) : ViewModel() {

    private val _uiState = MutableStateFlow(abrir(ruta))
    val uiState: StateFlow<VisorPdfUiState> = _uiState.asStateFlow()

    // null si el archivo no existe o está dañado
    private fun abrir(ruta: String): VisorPdfUiState =
        try {
            VisorPdfUiState(lector = LectorPdf(File(ruta)))
        } catch (e: Exception) {
            VisorPdfUiState(error = "No se pudo abrir el PDF. El archivo puede estar dañado.")
        }

    override fun onCleared() {
        _uiState.value.lector?.cerrar()
        super.onCleared()
    }

    class Factory(private val ruta: String) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(VisorPdfViewModel::class.java)) {
                return VisorPdfViewModel(ruta) as T
            }
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}