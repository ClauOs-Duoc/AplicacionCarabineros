package com.example.aplicacioncarabineros.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aplicacioncarabineros.data.AlumnoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Busca un alumno por su id al abrir la pantalla. */
class DetalleAlumnoViewModel(
    private val alumnoId: Long,
    private val repository: AlumnoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DetalleAlumnoUiState())
    val uiState: StateFlow<DetalleAlumnoUiState> = _uiState.asStateFlow()

    init {
        cargar()
    }

    private fun cargar() {
        viewModelScope.launch {
            try {
                val datos = repository.buscarPorId(alumnoId)
                _uiState.update { it.copy(cargando = false, alumno = datos) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(cargando = false, error = "No se pudo cargar el alumno: ${e.message}")
                }
            }
        }
    }

    class Factory(
        private val alumnoId: Long,
        private val repository: AlumnoRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(DetalleAlumnoViewModel::class.java)) {
                return DetalleAlumnoViewModel(alumnoId, repository) as T
            }
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}