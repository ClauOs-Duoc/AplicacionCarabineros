package com.example.aplicacioncarabineros

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.aplicacioncarabineros.data.AppDatabase
import com.example.aplicacioncarabineros.data.GrupoRepository
import com.example.aplicacioncarabineros.model.Alumno
import com.example.aplicacioncarabineros.ui.componentes.BarraSuperior
import com.example.aplicacioncarabineros.ui.componentes.obtenerUsuarioOSalir
import com.example.aplicacioncarabineros.ui.theme.AplicacionCarabinerosTheme
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aplicacioncarabineros.viewmodel.AgregarGrupoUiState
import com.example.aplicacioncarabineros.viewmodel.AgregarGrupoViewModel

/** AGREGAR GRUPO: elegir 3 alumnos sin grupo (lógica del proyecto original) */
class AgregarGrupoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        obtenerUsuarioOSalir() ?: return
        val db = AppDatabase.getInstance(this)
        val repository = GrupoRepository(db.grupoDao(), db.alumnoDao())

        val viewModel = ViewModelProvider(
            this,
            AgregarGrupoViewModel.Factory(repository)
        )[AgregarGrupoViewModel::class.java]

        setContent {
            AplicacionCarabinerosTheme {
                val estado by viewModel.uiState.collectAsStateWithLifecycle()
                PantallaAgregarGrupo(
                    estado = estado,
                    onSeleccionar = { posicion, alumnoId -> viewModel.seleccionar(posicion, alumnoId) },
                    onAceptar = { viewModel.crearGrupo() }
                )
            }
        }
    }
}

@Composable
fun PantallaAgregarGrupo(
    estado: AgregarGrupoUiState,
    onSeleccionar: (Int, Long) -> Unit,
    onAceptar: () -> Unit
) {
    val context = LocalContext.current

    // Cuando el grupo se creó: avisa con su número y vuelve a la lista
    LaunchedEffect(estado.numeroGrupoCreado) {
        estado.numeroGrupoCreado?.let { numero ->
            Toast.makeText(context, "Grupo $numero creado correctamente", Toast.LENGTH_SHORT).show()
            (context as? Activity)?.finish()
        }
    }

    Scaffold(
        topBar = { BarraSuperior(titulo = "Agregar grupo", mostrarVolver = true, mostrarMenu = false) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp)
        ) {
            // selectores (ocupan el espacio disponible)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Selecciona 3 alumnos sin grupo", style = MaterialTheme.typography.titleMedium)
                AnimatedVisibility(visible = estado.faltanAlumnos) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                        Text(
                            "No hay suficientes alumnos sin grupo (se necesitan 3). Agrega más alumnos primero.",
                            modifier = Modifier.padding(12.dp),
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
                SelectorAlumno(
                    "Seleccionar alumno 1", estado.alumno1, estado.opcionesPara(estado.alumno1)
                ) { onSeleccionar(1, it.id) }
                SelectorAlumno(
                    "Seleccionar alumno 2", estado.alumno2, estado.opcionesPara(estado.alumno2)
                ) { onSeleccionar(2, it.id) }
                SelectorAlumno(
                    "Seleccionar alumno 3", estado.alumno3, estado.opcionesPara(estado.alumno3)
                ) { onSeleccionar(3, it.id) }

                // Mensaje de error (por ejemplo, si faltan alumnos por elegir)
                if (estado.errorGeneral != null) {
                    Text(
                        text = estado.errorGeneral,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            // botones en la parte inferior
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { (context as? Activity)?.finish() }, // vuelve a la lista sin guardar nada
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancelar")
                }
                Button(
                    onClick = onAceptar,
                    enabled = !estado.guardando,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Aceptar")
                }
            }
        }
    }
}

/** Selector desplegable de alumnos (componente original del proyecto) */
@Composable
fun SelectorAlumno(
    etiqueta: String,
    seleccionado: Alumno?,
    opciones: List<Alumno>,
    onSeleccion: (Alumno) -> Unit
) {
    var expandido by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { expandido = !expandido },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(seleccionado?.nombreCompleto ?: etiqueta, modifier = Modifier.weight(1f))
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(
            expanded = expandido,
            onDismissRequest = { expandido = false }
        ) {
            if (opciones.isEmpty()) {
                DropdownMenuItem(text = { Text("No hay alumnos disponibles") }, onClick = { expandido = false })
            }
            opciones.forEach { alumno ->
                DropdownMenuItem(
                    text = { Text("${alumno.nombreCompleto} (${alumno.rut})") },
                    onClick = {
                        onSeleccion(alumno)
                        expandido = false
                    }
                )
            }
        }
    }
}
