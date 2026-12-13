package com.example.aplicacioncarabineros.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aplicacioncarabineros.data.UsuarioRepository
import com.example.aplicacioncarabineros.util.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Valida el formulario de registro y pide al repositorio crear la cuenta. */
class RegistroViewModel(private val repository: UsuarioRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(RegistroUiState())
    val uiState: StateFlow<RegistroUiState> = _uiState.asStateFlow()

    fun cambiarNombre(valor: String) {
        _uiState.update { it.copy(nombreUsuario = valor, errorGeneral = null) }
    }

    fun cambiarCorreo(valor: String) {
        // Al cambiar el correo se borra el aviso de "correo repetido"
        _uiState.update { it.copy(correo = valor, errorCorreoRepetido = null, errorGeneral = null) }
    }

    fun cambiarContrasena(valor: String) {
        _uiState.update { it.copy(contrasena = valor, errorGeneral = null) }
    }

    fun cambiarRepetirContrasena(valor: String) {
        _uiState.update { it.copy(repetirContrasena = valor, errorGeneral = null) }
    }

    fun cambiarRol(valor: String) {
        _uiState.update { it.copy(rol = valor) }
    }

    fun registrar() {
        val estado = _uiState.value
        if (estado.guardando) return

        _uiState.update { it.copy(intentoEnviar = true) }

        val valido = Validaciones.validarNombreUsuario(estado.nombreUsuario) == null &&
                Validaciones.validarCorreo(estado.correo) == null &&
                Validaciones.validarContrasena(estado.contrasena) == null &&
                Validaciones.validarRepetirContrasena(estado.contrasena, estado.repetirContrasena) == null
        if (!valido) return

        _uiState.update { it.copy(guardando = true, errorGeneral = null) }

        viewModelScope.launch {
            try {
                val creado = repository.registrarUsuario(
                    estado.nombreUsuario, estado.correo, estado.contrasena, estado.rol
                )
                _uiState.update {
                    if (creado) {
                        it.copy(guardando = false, registroExitoso = true)
                    } else {
                        it.copy(
                            guardando = false,
                            errorCorreoRepetido = "Ya existe una cuenta con este correo"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(guardando = false, errorGeneral = "No se pudo crear la cuenta: ${e.message}")
                }
            }
        }
    }

    class Factory(private val repository: UsuarioRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(RegistroViewModel::class.java)) {
                return RegistroViewModel(repository) as T
            }
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}