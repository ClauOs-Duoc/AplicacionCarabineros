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

/** Carga los datos actuales del usuario, valida los cambios y los guarda. */
class EditarUsuarioViewModel(
    private val usuarioId: Long,
    private val repository: UsuarioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditarUsuarioUiState())
    val uiState: StateFlow<EditarUsuarioUiState> = _uiState.asStateFlow()

    init {
        cargarDatos()
    }

    // Se ejecuta una sola vez al crear el ViewModel (el giro de pantalla no lo repite)
    private fun cargarDatos() {
        viewModelScope.launch {
            try {
                repository.buscarPorId(usuarioId)?.let { usuario ->
                    _uiState.update {
                        it.copy(nombreUsuario = usuario.nombreUsuario, correo = usuario.correo)
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorGeneral = "No se pudieron cargar los datos: ${e.message}") }
            }
            _uiState.update { it.copy(datosCargados = true) }
        }
    }

    fun cambiarNombre(valor: String) {
        _uiState.update { it.copy(nombreUsuario = valor) }
    }

    fun cambiarCorreo(valor: String) {
        _uiState.update { it.copy(correo = valor, errorGeneral = null) }
    }

    fun cambiarNuevaContrasena(valor: String) {
        _uiState.update { it.copy(nuevaContrasena = valor) }
    }

    fun cambiarRepetirContrasena(valor: String) {
        _uiState.update { it.copy(repetirContrasena = valor) }
    }

    fun cambiarContrasenaActual(valor: String) {
        _uiState.update { it.copy(contrasenaActual = valor, errorGeneral = null) }
    }

    fun guardar() {
        val estado = _uiState.value
        if (estado.guardando) return

        _uiState.update { it.copy(intentoEnviar = true) }

        val repetirOk = estado.nuevaContrasena.isEmpty() ||
                Validaciones.validarRepetirContrasena(estado.nuevaContrasena, estado.repetirContrasena) == null
        val valido = Validaciones.validarNombreUsuario(estado.nombreUsuario) == null &&
                Validaciones.validarCorreo(estado.correo) == null &&
                Validaciones.validarNuevaContrasena(estado.nuevaContrasena) == null &&
                repetirOk &&
                Validaciones.validarContrasenaLogin(estado.contrasenaActual) == null
        if (!valido) return

        _uiState.update { it.copy(guardando = true, errorGeneral = null) }

        viewModelScope.launch {
            try {
                // Devuelve null si salió bien, o el mensaje de error
                val error = repository.actualizarDatos(
                    usuarioId,
                    estado.nombreUsuario,
                    estado.correo,
                    estado.contrasenaActual,
                    estado.nuevaContrasena
                )
                _uiState.update {
                    if (error == null) it.copy(guardando = false, guardadoExitoso = true)
                    else it.copy(guardando = false, errorGeneral = error)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(guardando = false, errorGeneral = "No se pudo guardar: ${e.message}")
                }
            }
        }
    }

    class Factory(
        private val usuarioId: Long,
        private val repository: UsuarioRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(EditarUsuarioViewModel::class.java)) {
                return EditarUsuarioViewModel(usuarioId, repository) as T
            }
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}