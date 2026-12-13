package com.example.aplicacioncarabineros.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aplicacioncarabineros.data.GrupoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Convierte el flujo de grupos de la base de datos en un estado para la pantalla.
 * Al abrirse, pide los datos a la API para dejar Room al día (si hay conexión).
 */
class ListaGruposViewModel(repository: GrupoRepository) : ViewModel() {

    val uiState: StateFlow<ListaGruposUiState> = repository.obtenerGrupos()
        .map { lista -> ListaGruposUiState(cargando = false, grupos = lista) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ListaGruposUiState()
        )

    init {
        viewModelScope.launch { repository.refrescar() }
    }

    class Factory(private val repository: GrupoRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ListaGruposViewModel::class.java)) {
                return ListaGruposViewModel(repository) as T
            }
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}