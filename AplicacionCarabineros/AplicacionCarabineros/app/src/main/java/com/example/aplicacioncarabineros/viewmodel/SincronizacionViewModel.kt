package com.example.aplicacioncarabineros.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aplicacioncarabineros.data.SincronizacionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SincronizacionUiState(
    val sincronizando: Boolean = false,
    val pendientesLocales: Int = 0,       // usuarios, alumnos, grupos y documentos solo en el teléfono
    val evaluacionesPendientes: Int = 0,  // evaluaciones hechas sin señal
    val sinConexion: Boolean = false,
    val mensaje: String? = null,
    // Si el usuario se creó sin conexión, al subirlo recibe un id nuevo: la pantalla actualiza la sesión
    val usuarioIdNuevo: Long? = null
) {
    val totalPendientes: Int get() = pendientesLocales + evaluacionesPendientes
}

/**
 * Sincronización (Inicio). Se ejecuta sola al abrir la app y cada vez que vuelve la señal,
 * y también con el botón "Sincronizar".
 */
class SincronizacionViewModel(
    private val repository: SincronizacionRepository,
    private var usuarioId: Long
) : ViewModel() {

    private val _uiState = MutableStateFlow(SincronizacionUiState())
    val uiState: StateFlow<SincronizacionUiState> = _uiState.asStateFlow()

    init {
        // El contador de pendientes se actualiza solo (Flow de Room)
        viewModelScope.launch {
            repository.pendientesLocales().collect { cantidad ->
                _uiState.update {
                    it.copy(pendientesLocales = cantidad, evaluacionesPendientes = repository.evaluacionesPendientes())
                }
            }
        }
    }

    fun sincronizar() {
        if (_uiState.value.sincronizando) return // evita dos sincronizaciones a la vez
        _uiState.update { it.copy(sincronizando = true, mensaje = null) }
        viewModelScope.launch {
            try {
                val resultado = repository.sincronizar(usuarioId)
                val cambioUsuario = resultado.usuarioId != usuarioId
                usuarioId = resultado.usuarioId
                _uiState.update {
                    it.copy(
                        sincronizando = false,
                        sinConexion = resultado.sinConexion,
                        mensaje = resultado.mensaje,
                        evaluacionesPendientes = repository.evaluacionesPendientes(),
                        usuarioIdNuevo = if (cambioUsuario) resultado.usuarioId else null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(sincronizando = false, mensaje = "No se pudo sincronizar") }
            }
        }
    }

    /** La pantalla ya aplicó el id nuevo del usuario (evita recargar dos veces) */
    fun usuarioActualizado() = _uiState.update { it.copy(usuarioIdNuevo = null) }

    class Factory(
        private val repository: SincronizacionRepository,
        private val usuarioId: Long
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(SincronizacionViewModel::class.java)) {
                return SincronizacionViewModel(repository, usuarioId) as T
            }
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}
