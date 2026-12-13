package com.example.aplicacioncarabineros

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aplicacioncarabineros.data.AlumnoRepository
import com.example.aplicacioncarabineros.data.AppDatabase
import com.example.aplicacioncarabineros.model.AlumnoConGrupo
import com.example.aplicacioncarabineros.ui.componentes.BarraInferior
import com.example.aplicacioncarabineros.ui.componentes.BarraSuperior
import com.example.aplicacioncarabineros.ui.componentes.Navegacion
import com.example.aplicacioncarabineros.ui.componentes.obtenerUsuarioOSalir
import com.example.aplicacioncarabineros.ui.theme.AplicacionCarabinerosTheme
import kotlinx.coroutines.flow.Flow
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aplicacioncarabineros.viewmodel.ListaAlumnosUiState
import com.example.aplicacioncarabineros.viewmodel.ListaAlumnosViewModel

/** LISTA DE ALUMNOS (diseño original: lista + botón largo "+" abajo) */
class ListaAlumnosActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        obtenerUsuarioOSalir() ?: return
        val db = AppDatabase.getInstance(this)
        val repository = AlumnoRepository(db.alumnoDao(), db.grupoDao())

        val viewModel = ViewModelProvider(
            this,
            ListaAlumnosViewModel.Factory(repository)
        )[ListaAlumnosViewModel::class.java]

        setContent {
            AplicacionCarabinerosTheme {
                val estado by viewModel.uiState.collectAsStateWithLifecycle()
                PantallaListaAlumnos(estado)
            }
        }
    }
}

@Composable
fun PantallaListaAlumnos(estado: ListaAlumnosUiState) {
    val context = LocalContext.current

    Scaffold(
        topBar = { BarraSuperior("Alumnos") },
        bottomBar = { BarraInferior("Alumnos") }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp)
        ) {
            val modo = when {
                estado.cargando -> "cargando"
                estado.alumnos.isEmpty() -> "vacio"
                else -> "lista"
            }
            // ANIMACIÓN: fundido entre cargando / vacío / lista
            Crossfade(targetState = modo, label = "estadoAlumnos", modifier = Modifier.weight(1f)) { e ->
                when (e) {
                    "cargando" -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    "vacio" -> MensajeVacio(
                        "Aún no hay alumnos",
                        "Toca el botón + para agregar el primero"
                    )
                    else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(estado.alumnos, key = { it.alumno.id }) { item ->
                            AlumnoCard(item, Modifier.animateItem())
                        }
                    }
                }
            }
            // botón largo con el símbolo + sobre la barra inferior para agregar un alumno
            Button(
                onClick = { Navegacion.abrir(context, AgregarAlumnoActivity::class.java) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = "Agregar alumno")
                Spacer(Modifier.width(6.dp))
                Text("Agregar alumno")
            }
        }
    }
}

@Composable
fun AlumnoCard(item: AlumnoConGrupo, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val alumno = item.alumno
    Card(
        onClick = {
            // manda el id del alumno a la pantalla de detalle
            Navegacion.abrir(context, DetalleAlumnoActivity::class.java) {
                putExtra("alumnoId", alumno.id)
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(text = alumno.nombreCompleto, fontSize = 20.sp)
                Text("RUT: ${alumno.rut}")
            }
            AssistChip(
                onClick = {},
                label = { Text(item.numeroGrupo?.let { "Grupo $it" } ?: "Sin grupo") }
            )
        }
    }
}

/** Mensaje para listas vacías (se usa en alumnos, grupos y documentos) */
@Composable
fun MensajeVacio(titulo: String, detalle: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Filled.PersonSearch,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(72.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(titulo, style = MaterialTheme.typography.titleMedium)
        Text(detalle, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
