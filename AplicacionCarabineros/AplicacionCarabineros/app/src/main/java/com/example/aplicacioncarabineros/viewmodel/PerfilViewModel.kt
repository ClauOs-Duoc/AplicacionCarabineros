package com.example.aplicacioncarabineros.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aplicacioncarabineros.data.DocumentoRepository
import com.example.aplicacioncarabineros.data.UsuarioRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class PerfilViewModel(
    usuarioId: Long,
    usuarioRepository: UsuarioRepository,
    documentoRepository: DocumentoRepository
) : ViewModel() {

    val uiState: StateFlow<PerfilUiState> = combine(
        usuarioRepository.observar(usuarioId),
        documentoRepository.contar(usuarioId)
    ) { usuario, total ->
        PerfilUiState(usuario = usuario, totalDocumentos = total)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PerfilUiState()
    )

    class Factory(
        private val usuarioId: Long,
        private val usuarioRepository: UsuarioRepository,
        private val documentoRepository: DocumentoRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(PerfilViewModel::class.java)) {
                return PerfilViewModel(usuarioId, usuarioRepository, documentoRepository) as T
            }
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}