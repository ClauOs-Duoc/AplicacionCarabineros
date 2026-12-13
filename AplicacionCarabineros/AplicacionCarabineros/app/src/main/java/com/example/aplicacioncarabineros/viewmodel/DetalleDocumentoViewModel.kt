package com.example.aplicacioncarabineros.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aplicacioncarabineros.data.DocumentoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Carga un documento del usuario conectado y maneja su eliminación. */
class DetalleDocumentoViewModel(
    private val documentoId: Long,
    private val usuarioId: Long,
    private val repository: DocumentoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DetalleDocumentoUiState())
    val uiState: StateFlow<DetalleDocumentoUiState> = _uiState.asStateFlow()

    init {
        cargar()
    }

    private fun cargar() {
        viewModelScope.launch {
            try {
                val encontrado = repository.buscarPorId(documentoId)
                // Seguridad: solo se muestra si pertenece al usuario conectado
                val propio = if (encontrado?.usuarioId == usuarioId) encontrado else null
                _uiState.update { it.copy(cargando = false, documento = propio) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(cargando = false, errorCarga = "No se pudo cargar el documento: ${e.message}")
                }
            }
        }
    }

    fun pedirConfirmacion() {
        _uiState.update { it.copy(mostrarConfirmacion = true) }
    }

    fun cancelarConfirmacion() {
        _uiState.update { it.copy(mostrarConfirmacion = false) }
    }

    fun eliminar() {
        val estado = _uiState.value
        val documento = estado.documento ?: return
        if (estado.eliminando) return

        _uiState.update { it.copy(mostrarConfirmacion = false, eliminando = true) }

        viewModelScope.launch {
            try {
                repository.eliminar(documento)
                _uiState.update { it.copy(eliminando = false, documentoEliminado = true) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(eliminando = false, errorEliminar = "No se pudo eliminar: ${e.message}")
                }
            }
        }
    }

    // La pantalla avisa que ya mostró el error, para que no se repita
    fun errorMostrado() {
        _uiState.update { it.copy(errorEliminar = null) }
    }

    class Factory(
        private val documentoId: Long,
        private val usuarioId: Long,
        private val repository: DocumentoRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(DetalleDocumentoViewModel::class.java)) {
                return DetalleDocumentoViewModel(documentoId, usuarioId, repository) as T
            }
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}