package com.example.aplicacioncarabineros.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aplicacioncarabineros.data.AlumnoRepository
import com.example.aplicacioncarabineros.util.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Valida el formulario y pide al repositorio guardar el alumno. */
class AgregarAlumnoViewModel(private val repository: AlumnoRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AgregarAlumnoUiState())
    val uiState: StateFlow<AgregarAlumnoUiState> = _uiState.asStateFlow()

    fun cambiarNombre(valor: String) {
        _uiState.update { it.copy(nombreCompleto = valor, errorGeneral = null) }
    }

    fun cambiarRut(valor: String) {
        // Al cambiar el RUT se borra el aviso de "RUT repetido"
        _uiState.update { it.copy(rut = valor, errorRutRepetido = null, errorGeneral = null) }
    }

    fun cambiarTelefono(valor: String) {
        _uiState.update { it.copy(telefono = valor, errorGeneral = null) }
    }

    fun cambiarCorreo(valor: String) {
        _uiState.update { it.copy(correo = valor, errorGeneral = null) }
    }

    fun agregar() {
        val estado = _uiState.value
        if (estado.guardando) return

        _uiState.update { it.copy(intentoEnviar = true) }

        val valido = Validaciones.validarNombreCompleto(estado.nombreCompleto) == null &&
                Validaciones.validarRut(estado.rut) == null &&
                Validaciones.validarTelefono(estado.telefono) == null &&
                Validaciones.validarCorreo(estado.correo) == null
        if (!valido) return

        _uiState.update { it.copy(guardando = true, errorGeneral = null) }

        viewModelScope.launch {
            try {
                val agregado = repository.agregarAlumno(
                    estado.nombreCompleto, estado.rut, estado.telefono, estado.correo
                )
                _uiState.update {
                    if (agregado) {
                        it.copy(guardando = false, alumnoAgregado = true)
                    } else {
                        it.copy(guardando = false, errorRutRepetido = "Ya existe un alumno con este RUT")
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(guardando = false, errorGeneral = "No se pudo guardar el alumno: ${e.message}")
                }
            }
        }
    }

    class Factory(private val repository: AlumnoRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AgregarAlumnoViewModel::class.java)) {
                return AgregarAlumnoViewModel(repository) as T
            }
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}