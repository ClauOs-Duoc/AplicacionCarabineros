package com.example.aplicacioncarabineros.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aplicacioncarabineros.data.GrupoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Maneja la selección de 3 alumnos sin grupo y la creación del grupo. */
class AgregarGrupoViewModel(private val repository: GrupoRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AgregarGrupoUiState())
    val uiState: StateFlow<AgregarGrupoUiState> = _uiState.asStateFlow()

    init {
        observarAlumnosSinGrupo()
        // Si hay conexión, Room se actualiza desde la API y los selectores se refrescan solos
        viewModelScope.launch { repository.refrescar() }
    }

    // Escucha la base de datos: si cambia la lista de alumnos sin grupo, el estado se actualiza solo
    private fun observarAlumnosSinGrupo() {
        viewModelScope.launch {
            try {
                repository.obtenerAlumnosSinGrupo().collect { lista ->
                    _uiState.update { it.copy(alumnosSinGrupo = lista, cargando = false) }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(cargando = false, errorGeneral = "No se pudieron cargar los alumnos: ${e.message}")
                }
            }
        }
    }

    /** posicion: 1, 2 o 3 (el selector en el que se eligió el alumno) */
    fun seleccionar(posicion: Int, alumnoId: Long) {
        _uiState.update {
            when (posicion) {
                1 -> it.copy(id1 = alumnoId, errorGeneral = null)
                2 -> it.copy(id2 = alumnoId, errorGeneral = null)
                else -> it.copy(id3 = alumnoId, errorGeneral = null)
            }
        }
    }

    fun crearGrupo() {
        val estado = _uiState.value
        if (estado.guardando) return

        val a1 = estado.alumno1
        val a2 = estado.alumno2
        val a3 = estado.alumno3
        if (a1 == null || a2 == null || a3 == null) {
            _uiState.update { it.copy(errorGeneral = "Debes elegir los 3 alumnos") }
            return
        }

        _uiState.update { it.copy(guardando = true, errorGeneral = null) }

        viewModelScope.launch {
            try {
                val numero = repository.agregarGrupo(listOf(a1, a2, a3))
                _uiState.update { it.copy(guardando = false, numeroGrupoCreado = numero) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(guardando = false, errorGeneral = "No se pudo crear el grupo: ${e.message}")
                }
            }
        }
    }

    class Factory(private val repository: GrupoRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AgregarGrupoViewModel::class.java)) {
                return AgregarGrupoViewModel(repository) as T
            }
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}