package com.example.aplicacioncarabineros.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aplicacioncarabineros.data.RubricaRepository
import com.example.aplicacioncarabineros.data.remote.mensajeParaUsuario
import com.example.aplicacioncarabineros.util.ValidacionesRubrica
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Un criterio mientras se escribe en el formulario (el puntaje es texto hasta validarlo) */
data class CriterioFormulario(
    val nombre: String = "",
    val puntaje: String = ""
)

data class CrearRubricaUiState(
    val nombre: String = "",
    val descripcion: String = "",
    val criterios: List<CriterioFormulario> = listOf(CriterioFormulario()),
    val intentoEnviar: Boolean = false,
    val guardando: Boolean = false,
    val errorGeneral: String? = null,
    val creada: Boolean = false
) {
    // Los errores solo se muestran después de presionar "Guardar" (igual que en Registro)
    val errorNombre: String?
        get() = if (intentoEnviar) ValidacionesRubrica.validarNombre(nombre) else null

    fun errorNombreCriterio(i: Int): String? =
        if (intentoEnviar) ValidacionesRubrica.validarNombreCriterio(criterios[i].nombre) else null

    fun errorPuntaje(i: Int): String? =
        if (intentoEnviar) ValidacionesRubrica.validarPuntaje(criterios[i].puntaje) else null

    val puntajeTotal: Int
        get() = criterios.sumOf { it.puntaje.toIntOrNull() ?: 0 }

    val puedeAgregarCriterio: Boolean
        get() = criterios.size < ValidacionesRubrica.MAX_CRITERIOS

    val esValido: Boolean
        get() = ValidacionesRubrica.validarNombre(nombre) == null &&
            criterios.all {
                ValidacionesRubrica.validarNombreCriterio(it.nombre) == null &&
                    ValidacionesRubrica.validarPuntaje(it.puntaje) == null
            }
}

/** Formulario de nueva rúbrica: nombre, descripción y una lista dinámica de criterios. */
class CrearRubricaViewModel(
    private val repository: RubricaRepository,
    private val usuarioId: Long
) : ViewModel() {

    private val _uiState = MutableStateFlow(CrearRubricaUiState())
    val uiState: StateFlow<CrearRubricaUiState> = _uiState.asStateFlow()

    fun cambiarNombre(valor: String) = _uiState.update { it.copy(nombre = valor, errorGeneral = null) }

    fun cambiarDescripcion(valor: String) =
        _uiState.update { it.copy(descripcion = valor.take(500), errorGeneral = null) }

    fun cambiarNombreCriterio(indice: Int, valor: String) = actualizarCriterio(indice) { it.copy(nombre = valor) }

    // Solo se aceptan dígitos (máximo 3)
    fun cambiarPuntajeCriterio(indice: Int, valor: String) =
        actualizarCriterio(indice) { it.copy(puntaje = valor.filter { c -> c.isDigit() }.take(3)) }

    fun agregarCriterio() = _uiState.update {
        if (it.puedeAgregarCriterio) it.copy(criterios = it.criterios + CriterioFormulario()) else it
    }

    // Siempre queda al menos un criterio
    fun quitarCriterio(indice: Int) = _uiState.update {
        if (it.criterios.size > 1) it.copy(criterios = it.criterios.filterIndexed { i, _ -> i != indice }) else it
    }

    private fun actualizarCriterio(indice: Int, cambio: (CriterioFormulario) -> CriterioFormulario) =
        _uiState.update { estado ->
            estado.copy(
                criterios = estado.criterios.mapIndexed { i, c -> if (i == indice) cambio(c) else c },
                errorGeneral = null
            )
        }

    fun guardar() {
        val estado = _uiState.value
        if (estado.guardando) return
        _uiState.update { it.copy(intentoEnviar = true) }
        if (!estado.esValido) return

        _uiState.update { it.copy(guardando = true, errorGeneral = null) }
        viewModelScope.launch {
            try {
                repository.crear(
                    nombre = estado.nombre,
                    descripcion = estado.descripcion,
                    creadorId = usuarioId,
                    criterios = estado.criterios.map { it.nombre to it.puntaje.trim().toInt() }
                )
                _uiState.update { it.copy(guardando = false, creada = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                _uiState.update { it.copy(guardando = false, errorGeneral = e.message) }
            } catch (e: Exception) {
                _uiState.update { it.copy(guardando = false, errorGeneral = e.mensajeParaUsuario()) }
            }
        }
    }

    class Factory(
        private val repository: RubricaRepository,
        private val usuarioId: Long
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CrearRubricaViewModel::class.java)) {
                return CrearRubricaViewModel(repository, usuarioId) as T
            }
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}
