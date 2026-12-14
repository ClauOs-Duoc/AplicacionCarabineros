package com.example.aplicacioncarabineros.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aplicacioncarabineros.data.DocumentoRepository
import com.example.aplicacioncarabineros.util.ArchivoUtils
import com.example.aplicacioncarabineros.util.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Guarda el archivo elegido, valida el formulario y pide al repositorio cargar el documento. */
class CargarDocumentoViewModel(
    context: Context,
    private val usuarioId: Long,
    private val repository: DocumentoRepository
) : ViewModel() {

    // Se usa el contexto de la APLICACIÓN (no el de la pantalla) para no filtrar memoria
    private val appContext = context.applicationContext

    private val _uiState = MutableStateFlow(CargarDocumentoUiState())
    val uiState: StateFlow<CargarDocumentoUiState> = _uiState.asStateFlow()

    /** Se llama cuando el usuario elige un archivo en el selector de Android. */
    fun seleccionarArchivo(uri: Uri) {
        val info = ArchivoUtils.obtenerInfo(appContext, uri)
        _uiState.update {
            it.copy(
                uriSeleccionada = uri,
                infoArchivo = info,
                // Si el título está vacío, se sugiere el nombre del archivo sin extensión
                titulo = if (it.titulo.isBlank()) info.nombre.substringBeforeLast('.') else it.titulo,
                errorGeneral = null
            )
        }
    }

    fun cambiarTitulo(valor: String) {
        _uiState.update { it.copy(titulo = valor, errorGeneral = null) }
    }

    fun guardar() {
        val estado = _uiState.value
        if (estado.guardando) return

        _uiState.update { it.copy(intentoEnviar = true) }

        val uri = estado.uriSeleccionada ?: return   // sin archivo elegido no se guarda
        val valido = ArchivoUtils.validarArchivo(estado.infoArchivo) == null &&
                Validaciones.validarTitulo(estado.titulo) == null
        if (!valido) return

        _uiState.update { it.copy(guardando = true, errorGeneral = null) }

        viewModelScope.launch {
            try {
                repository.guardar(appContext, uri, estado.titulo, usuarioId)
                _uiState.update { it.copy(guardando = false, documentoGuardado = true) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(guardando = false, errorGeneral = "Error al cargar: ${e.message}")
                }
            }
        }
    }

    class Factory(
        private val context: Context,
        private val usuarioId: Long,
        private val repository: DocumentoRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CargarDocumentoViewModel::class.java)) {
                return CargarDocumentoViewModel(context, usuarioId, repository) as T
            }
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}