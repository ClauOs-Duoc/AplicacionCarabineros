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
import androidx.compose.material.icons.filled.CloudOff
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
import com.example.aplicacioncarabineros.ui.componentes.BarraInferior
import com.example.aplicacioncarabineros.ui.componentes.AvisoSinConexion
import com.example.aplicacioncarabineros.ui.componentes.BarraSuperior
import com.example.aplicacioncarabineros.ui.componentes.Navegacion
import com.example.aplicacioncarabineros.ui.componentes.TarjetaRubrica
import com.example.aplicacioncarabineros.ui.componentes.obtenerUsuarioOSalir
import com.example.aplicacioncarabineros.ui.theme.AplicacionCarabinerosTheme
import com.example.aplicacioncarabineros.viewmodel.ListaRubricasUiState
import com.example.aplicacioncarabineros.viewmodel.ListaRubricasViewModel

/** LISTA DE RÚBRICAS (compartidas por todos los docentes e instructores; vienen de la API) */
class ListaRubricasActivity : ComponentActivity() {

    private lateinit var viewModel: ListaRubricasViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        obtenerUsuarioOSalir() ?: return

        viewModel = ViewModelProvider(
            this,
            ListaRubricasViewModel.Factory(RubricaRepository(almacen = AlmacenRubricasPrefs(this)))
        )[ListaRubricasViewModel::class.java]

        setContent {
            AplicacionCarabinerosTheme {
                val estado by viewModel.uiState.collectAsStateWithLifecycle()
                PantallaListaRubricas(estado, onReintentar = { viewModel.cargar() })
            }
        }
    }

    // Cada vez que la pantalla vuelve a verse (por ejemplo, después de crear una rúbrica) se recarga
    override fun onResume() {
        super.onResume()
        if (::viewModel.isInitialized) viewModel.cargar()
    }
}

@Composable
fun PantallaListaRubricas(estado: ListaRubricasUiState, onReintentar: () -> Unit) {
    val context = LocalContext.current

    Scaffold(
        topBar = { BarraSuperior("Rúbricas") },
        bottomBar = { BarraInferior("Rúbricas") }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp)
        ) {
            if (estado.sinConexion) {
                AvisoSinConexion("Sin señal: mostrando la última copia guardada en el teléfono")
            }
            val modo = when {
                estado.cargando -> "cargando"
                estado.error != null && estado.rubricas.isEmpty() -> "error"
                estado.rubricas.isEmpty() -> "vacio"
                else -> "lista"
            }
            Crossfade(targetState = modo, label = "estadoRubricas", modifier = Modifier.weight(1f)) { e ->
                when (e) {
                    "cargando" -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    "error" -> Column(
                        Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Filled.CloudOff, contentDescription = null,
                            tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(64.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(estado.error ?: "", textAlign = TextAlign.Center)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = onReintentar) { Text("Reintentar") }
                    }
                    "vacio" -> MensajeVacio(
                        "Aún no hay rúbricas",
                        "Toca \"Crear rúbrica\" para agregar la primera"
                    )
                    else -> LazyColumn(Modifier.fillMaxSize()) {
                        items(estado.rubricas, key = { it.rubrica.id }) { item ->
                            TarjetaRubrica(
                                item = item,
                                onClick = {
                                    Navegacion.abrir(context, DetalleRubricaActivity::class.java) {
                                        putExtra("rubricaId", item.rubrica.id)
                                    }
                                },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
            Button(
                onClick = { Navegacion.abrir(context, CrearRubricaActivity::class.java) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Crear rúbrica")
            }
        }
    }
}
