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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.aplicacioncarabineros.data.AlumnoRepository
import com.example.aplicacioncarabineros.data.AppDatabase
import com.example.aplicacioncarabineros.ui.componentes.BarraSuperior
import com.example.aplicacioncarabineros.ui.componentes.CampoTexto
import com.example.aplicacioncarabineros.ui.componentes.obtenerUsuarioOSalir
import com.example.aplicacioncarabineros.ui.theme.AplicacionCarabinerosTheme
import com.example.aplicacioncarabineros.util.Validaciones
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aplicacioncarabineros.viewmodel.AgregarAlumnoUiState
import com.example.aplicacioncarabineros.viewmodel.AgregarAlumnoViewModel

/** AGREGAR ALUMNO (mismos campos y botones del proyecto original) */
class AgregarAlumnoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        obtenerUsuarioOSalir() ?: return
        val repository = AlumnoRepository(AppDatabase.getInstance(this).alumnoDao())

        val viewModel = ViewModelProvider(
            this,
            AgregarAlumnoViewModel.Factory(repository)
        )[AgregarAlumnoViewModel::class.java]

        setContent {
            AplicacionCarabinerosTheme {
                val estado by viewModel.uiState.collectAsStateWithLifecycle()
                PantallaAgregarAlumno(
                    estado = estado,
                    onNombreChange = { viewModel.cambiarNombre(it) },
                    onRutChange = { viewModel.cambiarRut(it) },
                    onTelefonoChange = { viewModel.cambiarTelefono(it) },
                    onCorreoChange = { viewModel.cambiarCorreo(it) },
                    onAceptar = { viewModel.agregar() }
                )
            }
        }
    }
}

@Composable
fun PantallaAgregarAlumno(
    estado: AgregarAlumnoUiState,
    onNombreChange: (String) -> Unit,
    onRutChange: (String) -> Unit,
    onTelefonoChange: (String) -> Unit,
    onCorreoChange: (String) -> Unit,
    onAceptar: () -> Unit
) {
    val context = LocalContext.current

    // Cuando el alumno se guardó: avisa y vuelve a la lista
    LaunchedEffect(estado.alumnoAgregado) {
        if (estado.alumnoAgregado) {
            Toast.makeText(context, "Alumno agregado correctamente", Toast.LENGTH_SHORT).show()
            (context as? Activity)?.finish()
        }
    }

    Scaffold(
        topBar = { BarraSuperior(titulo = "Agregar alumno", mostrarVolver = true, mostrarMenu = false) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .padding(20.dp)
        ) {
            // campos del formulario (ocupan el espacio disponible)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CampoTexto(
                    valor = estado.nombreCompleto,
                    onCambio = onNombreChange,
                    etiqueta = "Nombre completo",
                    icono = Icons.Filled.Person,
                    error = estado.errorNombre
                )
                CampoTexto(
                    valor = estado.rut,
                    onCambio = onRutChange,
                    etiqueta = "RUT (ej: 12.345.678-5)",
                    icono = Icons.Filled.Badge,
                    error = estado.errorRut
                )
                CampoTexto(
                    valor = estado.telefono,
                    onCambio = onTelefonoChange,
                    etiqueta = "Teléfono de contacto",
                    icono = Icons.Filled.Phone,
                    error = estado.errorTelefono,
                    tipoTeclado = KeyboardType.Phone
                )
                CampoTexto(
                    valor = estado.correo,
                    onCambio = onCorreoChange,
                    etiqueta = "Correo electrónico",
                    icono = Icons.Filled.Email,
                    error = estado.errorCorreo,
                    tipoTeclado = KeyboardType.Email,
                    accionTeclado = ImeAction.Done
                )
                // Error general (por ejemplo, si falla la base de datos)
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