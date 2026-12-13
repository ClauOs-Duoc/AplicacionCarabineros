package com.example.aplicacioncarabineros

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aplicacioncarabineros.data.AlmacenRubricasPrefs
import com.example.aplicacioncarabineros.data.RubricaRepository
import com.example.aplicacioncarabineros.ui.componentes.AvisoSinConexion
import com.example.aplicacioncarabineros.ui.componentes.BarraSuperior
import com.example.aplicacioncarabineros.ui.componentes.Navegacion
import com.example.aplicacioncarabineros.ui.componentes.TarjetaEvaluacion
import com.example.aplicacioncarabineros.ui.componentes.obtenerUsuarioOSalir
import com.example.aplicacioncarabineros.ui.theme.AplicacionCarabinerosTheme
import com.example.aplicacioncarabineros.util.Calificaciones
import com.example.aplicacioncarabineros.util.Formato
import com.example.aplicacioncarabineros.util.NivelLogro
import com.example.aplicacioncarabineros.viewmodel.DetalleRubricaUiState
import com.example.aplicacioncarabineros.viewmodel.DetalleRubricaViewModel

/** DETALLE DE RÚBRICA: criterios, botón Evaluar y resultados (notas) */
class DetalleRubricaActivity : ComponentActivity() {

    private lateinit var viewModel: DetalleRubricaViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        obtenerUsuarioOSalir() ?: return
        val rubricaId = intent.getLongExtra("rubricaId", -1L)
        if (rubricaId == -1L) {
            finish()
            return
        }

        viewModel = ViewModelProvider(
            this,
            DetalleRubricaViewModel.Factory(RubricaRepository(almacen = AlmacenRubricasPrefs(this)), rubricaId)
        )[DetalleRubricaViewModel::class.java]

        setContent {
            AplicacionCarabinerosTheme {
                val estado by viewModel.uiState.collectAsStateWithLifecycle()
                PantallaDetalleRubrica(
                    estado = estado,
                    rubricaId = rubricaId,
                    onReintentar = viewModel::cargar,
                    onEliminar = viewModel::eliminar,
                    onMensajeMostrado = viewModel::mensajeMostrado
                )
            }
        }
    }

    // Al volver de "Evaluar" se recargan los resultados
    override fun onResume() {
        super.onResume()
        if (::viewModel.isInitialized) viewModel.cargar()
    }
}

@Composable
fun PantallaDetalleRubrica(
    estado: DetalleRubricaUiState,
    rubricaId: Long,
    onReintentar: () -> Unit,
    onEliminar: () -> Unit,
    onMensajeMostrado: () -> Unit
) {
    val context = LocalContext.current
    var confirmarEliminar by remember { mutableStateOf(false) }

    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            onMensajeMostrado()
        }
    }
    LaunchedEffect(estado.eliminada) {
        if (estado.eliminada) {
            Toast.makeText(context, "Rúbrica eliminada", Toast.LENGTH_SHORT).show()
            (context as? Activity)?.finish()
        }
    }

    Scaffold(
        topBar = { BarraSuperior("Rúbrica", mostrarVolver = true, mostrarMenu = false) }
    ) { innerPadding ->
        val datos = estado.rubrica
        when {
            estado.cargando -> Box(
                Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            datos == null -> Column(
                Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(estado.error ?: "No se encontró la rúbrica", textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Button(onClick = onReintentar) { Text("Reintentar") }
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Encabezado
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(datos.rubrica.nombre, style = MaterialTheme.typography.headlineSmall)
                            if (datos.rubrica.descripcion.isNotBlank()) {
                                Text(datos.rubrica.descripcion)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Creada por ${datos.rubrica.creadorNombre} · ${Formato.fecha(datos.rubrica.fechaCreacion)}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
                estado.error?.let { error ->
                    item { Text(error, color = MaterialTheme.colorScheme.error) }
                }
                if (estado.sinConexion) {
                    item { AvisoSinConexion("Sin señal: mostrando la última copia guardada") }
                }
                if (estado.evaluacionesPendientes > 0) {
                    item {
                        AvisoSinConexion(
                            "${estado.evaluacionesPendientes} evaluaciones hechas sin señal se enviarán al sincronizar (Inicio)"
                        )
                    }
                }
                // Criterios
                item {
                    Text(
                        "Criterios (${datos.criterios.size}) · total ${datos.puntajeTotal} pts",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                item {
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            datos.criterios.forEachIndexed { i, c ->
                                if (i > 0) HorizontalDivider(Modifier.padding(vertical = 6.dp))
                                Row {
                                    Text("${i + 1}. ${c.nombre}", modifier = Modifier.weight(1f))
                                    Text("${c.puntajeMaximo} pts", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
                item {
                    Text(
                        "Niveles: " + NivelLogro.entries.joinToString(" · ") {
                            "${it.etiqueta} ${(it.porcentaje * 100).toInt()}%"
                        } + ". Nota 1,0 a 7,0 con 60% de exigencia.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                item {
                    Button(
                        onClick = {
                            Navegacion.abrir(context, EvaluarActivity::class.java) {
                                putExtra("rubricaId", rubricaId)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Evaluar con esta rúbrica")
                    }
                }
                // Resultados
                item {
                    Spacer(Modifier.height(8.dp))
                    Text("Resultados", style = MaterialTheme.typography.titleMedium)
                    val promedio = estado.promedio
                    Text(
                        if (promedio == null) "Aún no hay evaluaciones con esta rúbrica"
                        else "${estado.evaluaciones.size} evaluados · promedio ${Calificaciones.formatoNota(promedio)} · " +
                            "${estado.aprobados} aprobados",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                items(estado.evaluaciones, key = { it.evaluacion.id }) { evaluacion ->
                    TarjetaEvaluacion(evaluacion)
                }
                // Eliminar (solo si no tiene evaluaciones; la API responde 409 si las tiene)
                item {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { confirmarEliminar = true },
                        enabled = !estado.eliminando,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Eliminar rúbrica")
                    }
                }
            }
        }
    }

    if (confirmarEliminar) {
        AlertDialog(
            onDismissRequest = { confirmarEliminar = false },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            title = { Text("Eliminar rúbrica") },
            text = { Text("¿Seguro que deseas eliminar esta rúbrica? Solo se puede si aún no tiene evaluaciones.") },
            confirmButton = {
                Button(onClick = {
                    confirmarEliminar = false
                    onEliminar()
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarEliminar = false }) { Text("Cancelar") }
            }
        )
    }
}
