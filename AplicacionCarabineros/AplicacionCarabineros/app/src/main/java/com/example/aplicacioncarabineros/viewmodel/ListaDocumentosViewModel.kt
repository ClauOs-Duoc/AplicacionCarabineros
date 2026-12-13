package com.example.aplicacioncarabineros.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aplicacioncarabineros.data.DocumentoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Junta los documentos del usuario (de la base de datos) con el filtro elegido.
 * Si se carga o elimina un documento, o cambia el filtro, la lista se actualiza sola.
 */
class ListaDocumentosViewModel(
    usuarioId: Long,
    repository: DocumentoRepository
) : ViewModel() {

    private val filtro = MutableStateFlow(ListaDocumentosUiState.FILTRO_TODOS)

    val uiState: StateFlow<ListaDocumentosUiState> = combine(
        repository.listar(usuarioId),
        filtro
    ) { lista, filtroActual ->
        ListaDocumentosUiState(cargando = false, documentos = lista, filtro = filtroActual)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ListaDocumentosUiState()
    )

    fun cambiarFiltro(valor: String) {
        filtro.value = valor
    }

    class Factory(
        private val usuarioId: Long,
        private val repository: DocumentoRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ListaDocumentosViewModel::class.java)) {
                return ListaDocumentosViewModel(usuarioId, repository) as T
            }
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}