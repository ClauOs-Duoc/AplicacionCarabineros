package com.example.aplicacioncarabineros.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aplicacioncarabineros.data.ClimaRepository
import com.example.aplicacioncarabineros.model.Clima
import com.example.aplicacioncarabineros.model.Ubicacion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Lo que muestra la tarjeta de clima */
data class ClimaUiState(
    val cargando: Boolean = true,
    val clima: Clima? = null,
    val error: String? = null
)

/**
 * ViewModel del CLIMA (flujo MVVM, igual que el resto de la app):
 * 1. La pantalla llama a cargar()
 * 2. Se obtiene la ubicación (GPS o por defecto) y se consulta Open-Meteo
 * 3. Se actualiza uiState -> Compose detecta el cambio y redibuja la tarjeta
 *
 * obtenerUbicacion es una función que se recibe por parámetro:
 * en la app usa el GPS; en las pruebas se reemplaza por una ubicación fija.
 */
class ClimaViewModel(
    private val repository: ClimaRepository,
    private val obtenerUbicacion: suspend () -> Ubicacion
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClimaUiState())
    val uiState: StateFlow<ClimaUiState> = _uiState.asStateFlow()

    fun cargar() {
        _uiState.value = _uiState.value.copy(cargando = true, error = null)
        viewModelScope.launch {
            _uiState.value = try {
                val ubicacion = obtenerUbicacion()
                ClimaUiState(cargando = false, clima = repository.obtenerClima(ubicacion))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Sin internet o Open-Meteo caído: se avisa, pero el resto de la app sigue funcionando
                ClimaUiState(cargando = false, error = "No se pudo obtener el clima. Revisa tu conexión.")
            }
        }
    }

    class Factory(
        private val repository: ClimaRepository,
        private val obtenerUbicacion: suspend () -> Ubicacion
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ClimaViewModel::class.java)) {
                return ClimaViewModel(repository, obtenerUbicacion) as T
            }
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}
