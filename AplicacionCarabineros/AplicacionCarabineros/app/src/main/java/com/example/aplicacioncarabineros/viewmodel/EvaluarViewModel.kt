package com.example.aplicacioncarabineros.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aplicacioncarabineros.data.AlumnoRepository
import com.example.aplicacioncarabineros.data.GrupoRepository
import com.example.aplicacioncarabineros.data.IdsLocales
import com.example.aplicacioncarabineros.data.ResultadoEvaluacion
import com.example.aplicacioncarabineros.data.RubricaRepository
import com.example.aplicacioncarabineros.data.remote.mensajeParaUsuario
import com.example.aplicacioncarabineros.model.Alumno
import com.example.aplicacioncarabineros.model.GrupoConIntegrantes
import com.example.aplicacioncarabineros.model.RubricaConCriterios
import com.example.aplicacioncarabineros.util.Calificaciones
import com.example.aplicacioncarabineros.util.NivelLogro
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EvaluarUiState(
    val cargando: Boolean = true,
    val errorCarga: String? = null,
    val rubrica: RubricaConCriterios? = null,
    // Alumnos y grupos que existen en el servidor (los creados sin conexión no se pueden evaluar)
    val alumnos: List<Alumno> = emptyList(),
    val grupos: List<GrupoConIntegrantes> = emptyList(),
    // false = evaluar a un alumno ; true = evaluar a un grupo completo
    val modoGrupo: Boolean = false,
    val alumnoId: Long? = null,
    val grupoId: Long? = null,
    // Nivel elegido en cada criterio (clave = id del criterio)
    val niveles: Map<Long, NivelLogro> = emptyMap(),
    val comentario: String = "",
    val intentoEnviar: Boolean = false,
    val guardando: Boolean = false,
    val errorGeneral: String? = null,
    // Cuando no es null, la evaluación se guardó (o quedó en cola sin señal): se muestra el resultado
    val resultado: ResultadoEvaluacion? = null,
    val sinConexion: Boolean = false
) {
    val alumnoSeleccionado: Alumno? get() = alumnos.find { it.id == alumnoId }
    val grupoSeleccionado: GrupoConIntegrantes? get() = grupos.find { it.grupo.id == grupoId }

    val puntajeMaximo: Int get() = rubrica?.puntajeTotal ?: 0

    // Puntaje y nota "en vivo" mientras se eligen los niveles
    val puntajeObtenido: Double
        get() = rubrica?.criterios.orEmpty().sumOf { c ->
            niveles[c.id]?.let { Calificaciones.puntaje(c.puntajeMaximo, it) } ?: 0.0
        }

    val notaEstimada: Double get() = Calificaciones.nota(puntajeObtenido, puntajeMaximo)

    val criteriosSinNivel: Int get() = rubrica?.criterios.orEmpty().count { it.id !in niveles }

    val errorDestino: String?
        get() = when {
            !intentoEnviar -> null
            modoGrupo && grupoSeleccionado == null -> "Elige el grupo a evaluar"
            !modoGrupo && alumnoSeleccionado == null -> "Elige el alumno a evaluar"
            else -> null
        }

    val errorNiveles: String?
        get() = if (intentoEnviar && criteriosSinNivel > 0) {
            "Falta elegir el nivel en $criteriosSinNivel criterio(s)"
        } else null
}

/**
 * EVALUAR con una rúbrica.
 * - Los alumnos y grupos se leen de Room (se actualizan solos con Flow).
 * - La rúbrica y el guardado van a la API: el servidor calcula la nota oficial.
 */
class EvaluarViewModel(
    private val rubricaRepository: RubricaRepository,
    private val alumnoRepository: AlumnoRepository,
    private val grupoRepository: GrupoRepository,
    private val rubricaId: Long,
    private val evaluadorId: Long
) : ViewModel() {

    private val _uiState = MutableStateFlow(EvaluarUiState())
    val uiState: StateFlow<EvaluarUiState> = _uiState.asStateFlow()

    init {
        // Alumnos (Room): solo los que existen en Neon
        viewModelScope.launch {
            try {
                alumnoRepository.obtenerAlumnos().collect { lista ->
                    _uiState.update { estado ->
                        estado.copy(alumnos = lista.map { it.alumno }.filter { !IdsLocales.esLocal(it.id) })
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // si falla Room, simplemente no hay alumnos para elegir
            }
        }
        // Grupos (Room): solo los que existen en Neon y tienen integrantes
        viewModelScope.launch {
            try {
                grupoRepository.obtenerGrupos().collect { lista ->
                    _uiState.update { estado ->
                        estado.copy(grupos = lista.filter {
                            !IdsLocales.esLocal(it.grupo.id) && it.integrantes.isNotEmpty()
                        })
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // si falla Room, simplemente no hay grupos para elegir
            }
        }
        // Actualiza Room con lo último de la API (si no hay conexión, se queda con lo que tenía)
        viewModelScope.launch { grupoRepository.refrescar() }
        cargarRubrica()
    }

    fun cargarRubrica() {
        _uiState.update { it.copy(cargando = true, errorCarga = null) }
        viewModelScope.launch {
            try {
                val lectura = rubricaRepository.buscar(rubricaId)
                _uiState.update { it.copy(cargando = false, rubrica = lectura.datos, sinConexion = lectura.sinConexion) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(cargando = false, errorCarga = e.mensajeParaUsuario()) }
            }
        }
    }

    fun cambiarModo(grupo: Boolean) = _uiState.update { it.copy(modoGrupo = grupo, errorGeneral = null) }

    fun elegirAlumno(id: Long) = _uiState.update { it.copy(alumnoId = id, errorGeneral = null) }

    fun elegirGrupo(id: Long) = _uiState.update { it.copy(grupoId = id, errorGeneral = null) }

    fun elegirNivel(criterioId: Long, nivel: NivelLogro) =
        _uiState.update { it.copy(niveles = it.niveles + (criterioId to nivel), errorGeneral = null) }

    fun cambiarComentario(valor: String) = _uiState.update { it.copy(comentario = valor.take(500)) }

    fun guardar() {
        val estado = _uiState.value
        val rubrica = estado.rubrica ?: return
        if (estado.guardando) return
        _uiState.update { it.copy(intentoEnviar = true) }

        val alumnoId = if (estado.modoGrupo) null else estado.alumnoSeleccionado?.id
        val grupoId = if (estado.modoGrupo) estado.grupoSeleccionado?.grupo?.id else null
        if ((alumnoId == null && grupoId == null) || estado.criteriosSinNivel > 0) return

        _uiState.update { it.copy(guardando = true, errorGeneral = null) }
        viewModelScope.launch {
            try {
                val resultado = rubricaRepository.evaluar(
                    rubrica = rubrica,
                    alumnoId = alumnoId,
                    grupoId = grupoId,
                    evaluadorId = evaluadorId,
                    comentario = estado.comentario,
                    niveles = estado.niveles,
                    cantidadAlumnos = estado.grupoSeleccionado?.integrantes?.size ?: 1
                )
                _uiState.update { it.copy(guardando = false, resultado = resultado) }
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
        private val rubricaRepository: RubricaRepository,
        private val alumnoRepository: AlumnoRepository,
        private val grupoRepository: GrupoRepository,
        private val rubricaId: Long,
        private val evaluadorId: Long
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(EvaluarViewModel::class.java)) {
                return EvaluarViewModel(
                    rubricaRepository, alumnoRepository, grupoRepository, rubricaId, evaluadorId
                ) as T
            }
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}
