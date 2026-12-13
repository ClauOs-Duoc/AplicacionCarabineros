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

/** Valida los datos, pide al repositorio iniciar sesión y actualiza el estado. */
class LoginViewModel(
    private val repository: UsuarioRepository,
    correoInicial: String = ""
) : ViewModel() {

    // Estado interno (modificable) y estado público (solo lectura) que observa la pantalla
    private val _uiState = MutableStateFlow(LoginUiState(correo = correoInicial))
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun cambiarCorreo(valor: String) {
        _uiState.update { it.copy(correo = valor, errorGeneral = null) }
    }

    fun cambiarContrasena(valor: String) {
        _uiState.update { it.copy(contrasena = valor, errorGeneral = null) }
    }

    fun iniciarSesion() {
        val estado = _uiState.value
        if (estado.cargando) return

        // A partir de ahora se muestran los errores de validación de los campos
        _uiState.update { it.copy(intentoEnviar = true) }

        val valido = Validaciones.validarCorreo(estado.correo) == null &&
                Validaciones.validarContrasenaLogin(estado.contrasena) == null
        if (!valido) return

        _uiState.update { it.copy(cargando = true, errorGeneral = null) }

        viewModelScope.launch {
            try {
                val usuario = repository.iniciarSesion(estado.correo, estado.contrasena)
                _uiState.update {
                    if (usuario != null) {
                        it.copy(cargando = false, usuarioLogueado = usuario)
                    } else {
                        it.copy(cargando = false, errorGeneral = "Correo o contraseña incorrectos")
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(cargando = false, errorGeneral = "No se pudo iniciar sesión: ${e.message}")
                }
            }
        }
    }

    // Permite crear el ViewModel entregándole el repositorio (igual que en el ejemplo del profesor)
    class Factory(
        private val repository: UsuarioRepository,
        private val correoInicial: String = ""
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(LoginViewModel::class.java)) {
                return LoginViewModel(repository, correoInicial) as T
            }
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}