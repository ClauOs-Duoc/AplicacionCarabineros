package com.example.aplicacioncarabineros.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aplicacioncarabineros.data.RubricaRepository
import com.example.aplicacioncarabineros.data.remote.mensajeParaUsuario
import com.example.aplicacioncarabineros.model.RubricaConCriterios
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ListaRubricasUiState(
    val cargando: Boolean = true,
    val rubricas: List<RubricaConCriterios> = emptyList(),
    val error: String? = null,
    val sinConexion: Boolean = false // true = se muestra la copia guardada en el teléfono
)

/** Lista de rúbricas: se pide a la API cada vez que la pantalla aparece (onResume). */
class ListaRubricasViewModel(private val repository: RubricaRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(ListaRubricasUiState())
    val uiState: StateFlow<ListaRubricasUiState> = _uiState.asStateFlow()

    fun cargar() {
        _uiState.update { it.copy(cargando = it.rubricas.isEmpty(), error = null) }
        viewModelScope.launch {
            try {
                val lectura = repository.listar()
                _uiState.update {
                    it.copy(cargando = false, rubricas = lectura.datos, sinConexion = lectura.sinConexion)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(cargando = false, error = e.mensajeParaUsuario()) }
            }
        }
    }

    class Factory(private val repository: RubricaRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ListaRubricasViewModel::class.java)) {
                return ListaRubricasViewModel(repository) as T
            }
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}
