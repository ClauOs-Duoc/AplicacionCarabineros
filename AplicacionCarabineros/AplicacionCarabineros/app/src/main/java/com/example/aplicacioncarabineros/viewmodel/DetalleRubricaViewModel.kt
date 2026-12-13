package com.example.aplicacioncarabineros.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aplicacioncarabineros.data.RubricaRepository
import com.example.aplicacioncarabineros.data.remote.codigoHttp
import com.example.aplicacioncarabineros.data.remote.mensajeParaUsuario
import com.example.aplicacioncarabineros.model.EvaluacionConDetalle
import com.example.aplicacioncarabineros.model.RubricaConCriterios
import com.example.aplicacioncarabineros.util.Calificaciones
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetalleRubricaUiState(
    val cargando: Boolean = true,
    val rubrica: RubricaConCriterios? = null,
    val evaluaciones: List<EvaluacionConDetalle> = emptyList(),
    val error: String? = null,
    val eliminando: Boolean = false,
    val eliminada: Boolean = false,
    val mensaje: String? = null, // avisos breves (ej. no se puede eliminar)
    val sinConexion: Boolean = false,
    val evaluacionesPendientes: Int = 0 // evaluadas sin señal, aún no enviadas
) {
    /** Promedio de notas (null si nadie ha sido evaluado) */
    val promedio: Double?
        get() = if (evaluaciones.isEmpty()) null
        else evaluaciones.map { it.evaluacion.nota }.average()

    val aprobados: Int
        get() = evaluaciones.count { Calificaciones.aprobado(it.evaluacion.nota) }
}

/** Detalle de una rúbrica: sus criterios y los resultados (notas) de quienes fueron evaluados. */
class DetalleRubricaViewModel(
    private val repository: RubricaRepository,
    private val rubricaId: Long
) : ViewModel() {

    private val _uiState = MutableStateFlow(DetalleRubricaUiState())
    val uiState: StateFlow<DetalleRubricaUiState> = _uiState.asStateFlow()

    fun cargar() {
        _uiState.update { it.copy(cargando = it.rubrica == null, error = null) }
        viewModelScope.launch {
            try {
                // Las dos peticiones se hacen al mismo tiempo (async) para que cargue más rápido.
                // coroutineScope hace que, si una falla, el error llegue al catch (y la app no se cierre).
                val (rubrica, evaluaciones) = coroutineScope {
                    val rubrica = async { repository.buscar(rubricaId) }
                    val evaluaciones = async { repository.resultados(rubricaId) }
                    rubrica.await() to evaluaciones.await()
                }
                _uiState.update {
                    it.copy(
                        cargando = false,
                        rubrica = rubrica.datos,
                        evaluaciones = evaluaciones.datos,
                        sinConexion = rubrica.sinConexion || evaluaciones.sinConexion,
                        evaluacionesPendientes = repository.pendientes(rubricaId)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(cargando = false, error = e.mensajeParaUsuario()) }
            }
        }
    }

    fun eliminar() {
        if (_uiState.value.eliminando) return
        _uiState.update { it.copy(eliminando = true, mensaje = null) }
        viewModelScope.launch {
            try {
                repository.eliminar(rubricaId)
                _uiState.update { it.copy(eliminando = false, eliminada = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val mensaje = if (e.codigoHttp() == 409) {
                    "No se puede eliminar: la rúbrica ya tiene evaluaciones registradas."
                } else {
                    e.mensajeParaUsuario()
                }
                _uiState.update { it.copy(eliminando = false, mensaje = mensaje) }
            }
        }
    }

    fun mensajeMostrado() = _uiState.update { it.copy(mensaje = null) }

    class Factory(
        private val repository: RubricaRepository,
        private val rubricaId: Long
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(DetalleRubricaViewModel::class.java)) {
                return DetalleRubricaViewModel(repository, rubricaId) as T
            }
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}
