package com.example.aplicacioncarabineros

import android.app.Activity
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.aplicacioncarabineros.data.AppDatabase
import com.example.aplicacioncarabineros.data.DocumentoRepository
import com.example.aplicacioncarabineros.model.Documento
import com.example.aplicacioncarabineros.ui.componentes.BarraSuperior
import com.example.aplicacioncarabineros.ui.componentes.IconoTipoDocumento
import com.example.aplicacioncarabineros.ui.componentes.CampoTexto
import com.example.aplicacioncarabineros.ui.componentes.obtenerUsuarioOSalir
import com.example.aplicacioncarabineros.ui.theme.AplicacionCarabinerosTheme
import com.example.aplicacioncarabineros.util.ArchivoUtils
import com.example.aplicacioncarabineros.util.Formato
import com.example.aplicacioncarabineros.util.Validaciones
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aplicacioncarabineros.viewmodel.CargarDocumentoUiState
import com.example.aplicacioncarabineros.viewmodel.CargarDocumentoViewModel

/** CARGAR DOCUMENTOS (PDF o Word) */
class CargarDocumentoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val usuarioId = obtenerUsuarioOSalir() ?: return
        val repo = DocumentoRepository(AppDatabase.getInstance(this).documentoDao())

        val viewModel = ViewModelProvider(
            this,
            CargarDocumentoViewModel.Factory(applicationContext, usuarioId, repo)
        )[CargarDocumentoViewModel::class.java]

        setContent {
            AplicacionCarabinerosTheme {
                val estado by viewModel.uiState.collectAsStateWithLifecycle()
                PantallaCargarDocumento(
                    estado = estado,
                    onArchivoSeleccionado = { viewModel.seleccionarArchivo(it) },
                    onTituloChange = { viewModel.cambiarTitulo(it) },
                    onGuardar = { viewModel.guardar() }
                )
            }
        }
    }
}

@Composable
fun PantallaCargarDocumento(
    estado: CargarDocumentoUiState,
    onArchivoSeleccionado: (Uri) -> Unit,
    onTituloChange: (String) -> Unit,
    onGuardar: () -> Unit
) {
    val context = LocalContext.current

    // Cuando el documento se guardó: avisa y vuelve a la lista
    LaunchedEffect(estado.documentoGuardado) {
        if (estado.documentoGuardado) {
            Toast.makeText(context, "Documento cargado correctamente", Toast.LENGTH_SHORT).show()
            (context as? Activity)?.finish()
        }
    }

    // RECURSO NATIVO: abre el selector de archivos de Android filtrando PDF y Word
    val selectorArchivos = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onArchivoSeleccionado(uri)
    }

    val errorArchivo = estado.errorArchivo

    Scaffold(
        topBar = { BarraSuperior(titulo = "Cargar documento", mostrarVolver = true) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("1. Selecciona el archivo", style = MaterialTheme.typography.titleMedium)

            OutlinedCard(
                onClick = { selectorArchivos.launch(ArchivoUtils.TIPOS_PERMITIDOS) },
                modifier = Modifier.fillMaxWidth()
            ) {
                // ANIMACIÓN: cambia con transición entre "sin archivo" y "archivo elegido"
                AnimatedContent(targetState = estado.infoArchivo, label = "zonaArchivo") { archivo ->
                    if (archivo == null) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp)
                        ) {
                            Icon(
                                Icons.Filled.CloudUpload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Toca aquí para elegir un PDF o Word",
                                style = MaterialTheme.typography.titleSmall,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                "Formatos: .pdf, .doc, .docx · Máximo 10 MB",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            IconoTipoDocumento(esPdf = archivo.tipo == Documento.TIPO_PDF)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    archivo.nombre,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${Formato.tamano(archivo.tamanoBytes)} · Toca para cambiar",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = errorArchivo != null) {
                Text(
                    errorArchivo ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Text("2. Escribe un título", style = MaterialTheme.typography.titleMedium)

            CampoTexto(
                valor = estado.titulo,
                onCambio = onTituloChange,
                etiqueta = "Título del documento",
                icono = Icons.Filled.Title,
                error = estado.errorTitulo
            )

            // Error general (por ejemplo, si falla al copiar el archivo)
            if (estado.errorGeneral != null) {
                Text(
                    text = estado.errorGeneral,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = onGuardar,
                enabled = !estado.guardando,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (estado.guardando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(Icons.Filled.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Guardar documento")
                }
            }
        }
    }
}
