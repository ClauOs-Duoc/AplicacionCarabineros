package com.example.aplicacioncarabineros

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aplicacioncarabineros.data.AlmacenRubricasPrefs
import com.example.aplicacioncarabineros.data.RubricaRepository
import com.example.aplicacioncarabineros.ui.componentes.BarraSuperior
import com.example.aplicacioncarabineros.ui.componentes.CampoTexto
import com.example.aplicacioncarabineros.ui.componentes.obtenerUsuarioOSalir
import com.example.aplicacioncarabineros.ui.theme.AplicacionCarabinerosTheme
import com.example.aplicacioncarabineros.viewmodel.CrearRubricaUiState
import com.example.aplicacioncarabineros.viewmodel.CrearRubricaViewModel

/** FORMULARIO: crear una rúbrica con sus criterios (se guarda en la API) */
class CrearRubricaActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val usuarioId = obtenerUsuarioOSalir() ?: return

        val viewModel = ViewModelProvider(
            this,
            CrearRubricaViewModel.Factory(RubricaRepository(almacen = AlmacenRubricasPrefs(this)), usuarioId)
        )[CrearRubricaViewModel::class.java]

        setContent {
            AplicacionCarabinerosTheme {
                val estado by viewModel.uiState.collectAsStateWithLifecycle()
                PantallaCrearRubrica(
                    estado = estado,
                    onNombre = viewModel::cambiarNombre,
                    onDescripcion = viewModel::cambiarDescripcion,
                    onNombreCriterio = viewModel::cambiarNombreCriterio,
                    onPuntajeCriterio = viewModel::cambiarPuntajeCriterio,
                    onAgregarCriterio = viewModel::agregarCriterio,
                    onQuitarCriterio = viewModel::quitarCriterio,
                    onGuardar = viewModel::guardar
                )
            }
        }
    }
}

@Composable
fun PantallaCrearRubrica(
    estado: CrearRubricaUiState,
    onNombre: (String) -> Unit,
    onDescripcion: (String) -> Unit,
    onNombreCriterio: (Int, String) -> Unit,
    onPuntajeCriterio: (Int, String) -> Unit,
    onAgregarCriterio: () -> Unit,
    onQuitarCriterio: (Int) -> Unit,
    onGuardar: () -> Unit
) {
    val context = LocalContext.current

    LaunchedEffect(estado.creada) {
        if (estado.creada) {
            Toast.makeText(context, "Rúbrica creada", Toast.LENGTH_SHORT).show()
            (context as? Activity)?.finish() // vuelve a la lista, que se recarga sola
        }
    }

    Scaffold(
        topBar = { BarraSuperior("Nueva rúbrica", mostrarVolver = true, mostrarMenu = false) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CampoTexto(
                valor = estado.nombre,
                onCambio = onNombre,
                etiqueta = "Nombre de la rúbrica",
                icono = Icons.Filled.Quiz,
                error = estado.errorNombre
            )
            OutlinedTextField(
                value = estado.descripcion,
                onValueChange = onDescripcion,
                label = { Text("Descripción (opcional)") },
                supportingText = { Text("${estado.descripcion.length}/500") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Criterios", style = MaterialTheme.typography.titleMedium)
            Text(
                "Cada criterio se evalúa con 4 niveles: Logrado (100%), Medianamente logrado (60%), " +
                    "Por lograr (30%) y No logrado (0%).",
                style = MaterialTheme.typography.bodySmall
            )

            // Lista dinámica: un renglón por criterio
            estado.criterios.forEachIndexed { i, criterio ->
                Row(verticalAlignment = Alignment.Top) {
                    CampoTexto(
                        valor = criterio.nombre,
                        onCambio = { onNombreCriterio(i, it) },
                        etiqueta = "Criterio ${i + 1}",
                        icono = Icons.Filled.Edit,
                        error = estado.errorNombreCriterio(i),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    CampoTexto(
                        valor = criterio.puntaje,
                        onCambio = { onPuntajeCriterio(i, it) },
                        etiqueta = "Pts",
                        icono = Icons.Filled.Star,
                        error = estado.errorPuntaje(i),
                        tipoTeclado = KeyboardType.Number,
                        modifier = Modifier.width(120.dp)
                    )
                    if (estado.criterios.size > 1) {
                        IconButton(onClick = { onQuitarCriterio(i) }, modifier = Modifier.padding(top = 4.dp)) {
                            Icon(Icons.Filled.Delete, contentDescription = "Quitar criterio ${i + 1}")
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onAgregarCriterio,
                enabled = estado.puedeAgregarCriterio,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Agregar criterio")
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Puntaje total: ${estado.puntajeTotal} pts  ·  4,0 con ${(estado.puntajeTotal * 0.6).toInt()} pts (60%)",
                    modifier = Modifier.padding(12.dp)
                )
            }

            if (estado.errorGeneral != null) {
                Text(
                    estado.errorGeneral,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = onGuardar,
                enabled = !estado.guardando,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (estado.guardando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Guardar rúbrica")
                }
            }
        }
    }
}
