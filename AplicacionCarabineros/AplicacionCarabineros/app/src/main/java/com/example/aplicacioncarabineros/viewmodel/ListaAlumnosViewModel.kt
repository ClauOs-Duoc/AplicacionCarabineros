package com.example.aplicacioncarabineros.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aplicacioncarabineros.data.AlumnoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Convierte el flujo de alumnos de la base de datos en un estado para la pantalla.
 * Al abrirse, pide los datos a la API para dejar Room al día (si hay conexión).
 */
class ListaAlumnosViewModel(repository: AlumnoRepository) : ViewModel() {

    val uiState: StateFlow<ListaAlumnosUiState> = repository.obtenerAlumnos()
        .map { lista -> ListaAlumnosUiState(cargando = false, alumnos = lista) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ListaAlumnosUiState()
        )

    init {
        // Si hay conexión, Room se actualiza y la lista se refresca sola
        viewModelScope.launch { repository.refrescar() }
    }

    class Factory(private val repository: AlumnoRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ListaAlumnosViewModel::class.java)) {
                return ListaAlumnosViewModel(repository) as T
            }
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}