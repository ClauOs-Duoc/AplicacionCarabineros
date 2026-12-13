package com.example.aplicacioncarabineros

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aplicacioncarabineros.data.AlumnoRepository
import com.example.aplicacioncarabineros.data.AppDatabase
import com.example.aplicacioncarabineros.data.GrupoRepository
import com.example.aplicacioncarabineros.data.AlmacenRubricasPrefs
import com.example.aplicacioncarabineros.data.RubricaRepository
import com.example.aplicacioncarabineros.ui.componentes.AvisoSinConexion
import com.example.aplicacioncarabineros.ui.componentes.BarraSuperior
import com.example.aplicacioncarabineros.ui.componentes.Selector
import com.example.aplicacioncarabineros.ui.componentes.obtenerUsuarioOSalir
import com.example.aplicacioncarabineros.ui.theme.AplicacionCarabinerosTheme
import com.example.aplicacioncarabineros.util.Calificaciones
import com.example.aplicacioncarabineros.util.NivelLogro
import com.example.aplicacioncarabineros.viewmodel.EvaluarUiState
import com.example.aplicacioncarabineros.viewmodel.EvaluarViewModel

/** EVALUAR: elegir alumno o grupo, marcar un nivel por criterio y guardar (la API calcula la nota) */
class EvaluarActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val usuarioId = obtenerUsuarioOSalir() ?: return
        val rubricaId = intent.getLongExtra("rubricaId", -1L)
        if (rubricaId == -1L) {
            finish()
            return
        }

        val db = AppDatabase.getInstance(this)
        val viewModel = ViewModelProvider(
            this,
            EvaluarViewModel.Factory(
                rubricaRepository = RubricaRepository(almacen = AlmacenRubricasPrefs(this)),
                alumnoRepository = AlumnoRepository(db.alumnoDao(), db.grupoDao()),
                grupoRepository = GrupoRepository(db.grupoDao(), db.alumnoDao()),
                rubricaId = rubricaId,
                evaluadorId = usuarioId
            )
        )[EvaluarViewModel::class.java]

        setContent {
            AplicacionCarabinerosTheme {
                val estado by viewModel.uiState.collectAsStateWithLifecycle()
                PantallaEvaluar(
                    estado = estado,
                    onReintentar = viewModel::cargarRubrica,
                    onModo = viewModel::cambiarModo,
                    onAlumno = viewModel::elegirAlumno,
                    onGrupo = viewModel::elegirGrupo,
                    onNivel = viewModel::elegirNivel,
                    onComentario = viewModel::cambiarComentario,
                    onGuardar = viewModel::guardar
                )
            }
        }
    }
}

@Composable
fun PantallaEvaluar(
    estado: EvaluarUiState,
    onReintentar: () -> Unit,
    onModo: (Boolean) -> Unit,
    onAlumno: (Long) -> Unit,
    onGrupo: (Long) -> Unit,
    onNivel: (Long, NivelLogro) -> Unit,
    onComentario: (String) -> Unit,
    onGuardar: () -> Unit
) {
    val context = LocalContext.current
    val rubrica = estado.rubrica

    Scaffold(
        topBar = { BarraSuperior("Evaluar", mostrarVolver = true, mostrarMenu = false) },
        bottomBar = {
            // Resumen fijo abajo: puntaje y nota se actualizan EN VIVO al elegir niveles
            if (rubrica != null) {
                Surface(tonalElevation = 3.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Nota estimada", style = MaterialTheme.typography.labelMedium)
                            Text(
                                Calificaciones.formatoNota(estado.notaEstimada),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (Calificaciones.aprobado(estado.notaEstimada)) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error
                            )
                            Text(
                                "${Calificaciones.formatoPuntaje(estado.puntajeObtenido)} / ${estado.puntajeMaximo} pts",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Button(onClick = onGuardar, enabled = !estado.guardando) {
                            if (estado.guardando) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text("Guardar evaluación")
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        when {
            estado.cargando -> Box(
                Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            rubrica == null -> Column(
                Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(estado.errorCarga ?: "No se pudo cargar la rúbrica", textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Button(onClick = onReintentar) { Text("Reintentar") }
            }

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(rubrica.rubrica.nombre, style = MaterialTheme.typography.titleLarge)
                if (estado.sinConexion) {
                    AvisoSinConexion("Sin señal: puedes evaluar igual. Se enviará al servidor al sincronizar.")
                }

                // 1. ¿A quién se evalúa?
                Text("¿A quién evalúas?", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !estado.modoGrupo,
                        onClick = { onModo(false) },
                        label = { Text("Un alumno") },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) }
                    )
                    FilterChip(
                        selected = estado.modoGrupo,
                        onClick = { onModo(true) },
                        label = { Text("Grupo completo") },
                        leadingIcon = { Icon(Icons.Filled.Groups, contentDescription = null) }
                    )
                }
                if (estado.modoGrupo) {
                    Selector(
                        etiqueta = "Elegir grupo",
                        seleccionado = estado.grupoSeleccionado,
                        opciones = estado.grupos,
                        texto = { "Grupo ${it.grupo.numero} (${it.integrantes.size} integrantes)" },
                        onSeleccion = { onGrupo(it.grupo.id) },
                        error = estado.errorDestino,
                        textoVacio = "No hay grupos sincronizados con el servidor"
                    )
                    estado.grupoSeleccionado?.let { grupo ->
                        Text(
                            "Cada integrante recibirá la misma nota: " +
                                grupo.integrantes.joinToString(", ") { it.nombreCompleto },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else {
                    Selector(
                        etiqueta = "Elegir alumno",
                        seleccionado = estado.alumnoSeleccionado,
                        opciones = estado.alumnos,
                        texto = { "${it.nombreCompleto} (${it.rut})" },
                        onSeleccion = { onAlumno(it.id) },
                        error = estado.errorDestino,
                        textoVacio = "No hay alumnos sincronizados con el servidor"
                    )
                }

                // 2. Un nivel por criterio
                Text("Criterios", style = MaterialTheme.typography.titleMedium)
                rubrica.criterios.forEachIndexed { i, criterio ->
                    val elegido = estado.niveles[criterio.id]
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${i + 1}. ${criterio.nombre}",
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    if (elegido == null) "${criterio.puntajeMaximo} pts"
                                    else "${Calificaciones.formatoPuntaje(Calificaciones.puntaje(criterio.puntajeMaximo, elegido))}" +
                                        " / ${criterio.puntajeMaximo} pts",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            // Los 4 niveles en 2 filas de 2
                            NivelLogro.entries.chunked(2).forEach { fila ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    fila.forEach { nivel ->
                                        FilterChip(
                                            selected = elegido == nivel,
                                            onClick = { onNivel(criterio.id, nivel) },
                                            label = { Text(nivel.etiqueta, maxLines = 2) },
                                            leadingIcon = if (elegido == nivel) {
                                                { Icon(Icons.Filled.CheckCircle, contentDescription = null) }
                                            } else null,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                estado.errorNiveles?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                // 3. Comentario opcional
                OutlinedTextField(
                    value = estado.comentario,
                    onValueChange = onComentario,
                    label = { Text("Comentario (opcional)") },
                    supportingText = { Text("${estado.comentario.length}/500") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                estado.errorGeneral?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    // Resultado: la nota oficial que calculó la API
    estado.resultado?.let { resultado ->
        AlertDialog(
            onDismissRequest = { (context as? Activity)?.finish() },
            icon = { Icon(Icons.Filled.CheckCircle, contentDescription = null) },
            title = { Text(if (resultado.pendiente) "Guardada sin señal" else "Evaluación guardada") },
            text = {
                Text(
                    "Nota ${Calificaciones.formatoNota(resultado.nota)} " +
                        "(${Calificaciones.formatoPuntaje(resultado.puntajeObtenido)} de ${resultado.puntajeMaximo} pts)\n" +
                        "Alumnos evaluados: ${resultado.alumnosEvaluados}" +
                        if (resultado.pendiente) "\n\nSe enviará al servidor cuando vuelva la señal (Inicio → Sincronizar)." else ""
                )
            },
            confirmButton = {
                Button(onClick = { (context as? Activity)?.finish() }) { Text("Aceptar") }
            }
        )
    }
}
