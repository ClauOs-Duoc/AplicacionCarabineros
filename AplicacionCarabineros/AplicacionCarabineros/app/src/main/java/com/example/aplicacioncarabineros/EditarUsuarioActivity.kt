package com.example.aplicacioncarabineros

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.aplicacioncarabineros.data.AppDatabase
import com.example.aplicacioncarabineros.data.SesionManager
import com.example.aplicacioncarabineros.data.UsuarioRepository
import com.example.aplicacioncarabineros.ui.componentes.BarraSuperior
import com.example.aplicacioncarabineros.ui.componentes.CampoTexto
import com.example.aplicacioncarabineros.ui.componentes.obtenerUsuarioOSalir
import com.example.aplicacioncarabineros.ui.theme.AplicacionCarabinerosTheme
import com.example.aplicacioncarabineros.util.Validaciones
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aplicacioncarabineros.viewmodel.EditarUsuarioUiState
import com.example.aplicacioncarabineros.viewmodel.EditarUsuarioViewModel

/** EDITAR DATOS DE USUARIO: nombre, correo y (opcional) contraseña */
class EditarUsuarioActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val usuarioId = obtenerUsuarioOSalir() ?: return
        val repository = UsuarioRepository(AppDatabase.getInstance(this).usuarioDao())
        val sesion = SesionManager(this)

        val viewModel = ViewModelProvider(
            this,
            EditarUsuarioViewModel.Factory(usuarioId, repository)
        )[EditarUsuarioViewModel::class.java]

        setContent {
            AplicacionCarabinerosTheme {
                val estado by viewModel.uiState.collectAsStateWithLifecycle()
                PantallaEditarUsuario(
                    estado = estado,
                    usuarioId = usuarioId,
                    sesion = sesion,
                    onNombreChange = { viewModel.cambiarNombre(it) },
                    onCorreoChange = { viewModel.cambiarCorreo(it) },
                    onNuevaContrasenaChange = { viewModel.cambiarNuevaContrasena(it) },
                    onRepetirChange = { viewModel.cambiarRepetirContrasena(it) },
                    onContrasenaActualChange = { viewModel.cambiarContrasenaActual(it) },
                    onGuardar = { viewModel.guardar() }
                )
            }
        }
    }
}

@Composable
fun PantallaEditarUsuario(
    estado: EditarUsuarioUiState,
    usuarioId: Long,
    sesion: SesionManager,
    onNombreChange: (String) -> Unit,
    onCorreoChange: (String) -> Unit,
    onNuevaContrasenaChange: (String) -> Unit,
    onRepetirChange: (String) -> Unit,
    onContrasenaActualChange: (String) -> Unit,
    onGuardar: () -> Unit
) {
    val context = LocalContext.current

    // Cuando se guardó: actualiza el nombre guardado en la sesión, avisa y cierra la pantalla
    LaunchedEffect(estado.guardadoExitoso) {
        if (estado.guardadoExitoso) {
            sesion.iniciarSesion(usuarioId, estado.nombreUsuario.trim())
            Toast.makeText(context, "Datos actualizados", Toast.LENGTH_SHORT).show()
            (context as? Activity)?.finish()
        }
    }

    Scaffold(
        topBar = { BarraSuperior(titulo = "Editar datos", mostrarVolver = true, mostrarMenu = false) }
    ) { innerPadding ->
        if (!estado.datosCargados) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Datos de la cuenta", style = MaterialTheme.typography.titleMedium)
                CampoTexto(
                    valor = estado.nombreUsuario,
                    onCambio = onNombreChange,
                    etiqueta = "Nombre de usuario",
                    icono = Icons.Filled.Person,
                    error = estado.errorNombre
                )
                CampoTexto(
                    valor = estado.correo,
                    onCambio = onCorreoChange,
                    etiqueta = "Correo electrónico",
                    icono = Icons.Filled.Email,
                    error = estado.errorCorreo,
                    tipoTeclado = KeyboardType.Email
                )

                Text("Cambiar contraseña (opcional)", style = MaterialTheme.typography.titleMedium)
                CampoTexto(
                    valor = estado.nuevaContrasena,
                    onCambio = onNuevaContrasenaChange,
                    etiqueta = "Nueva contraseña",
                    icono = Icons.Filled.Lock,
                    error = estado.errorNueva,
                    esPassword = true,
                    tipoTeclado = KeyboardType.Password
                )
                IndicadorSeguridadContrasena(estado.nuevaContrasena)
                // ANIMACIÓN: "repetir" solo aparece si se escribe una contraseña nueva
                AnimatedVisibility(
                    visible = estado.nuevaContrasena.isNotEmpty(),
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    CampoTexto(
                        valor = estado.repetirContrasena,
                        onCambio = onRepetirChange,
                        etiqueta = "Repetir nueva contraseña",
                        icono = Icons.Filled.LockReset,
                        error = estado.errorRepetir,
                        esPassword = true,
                        tipoTeclado = KeyboardType.Password
                    )
                }

                Text("Confirma con tu contraseña actual", style = MaterialTheme.typography.titleMedium)
                CampoTexto(
                    valor = estado.contrasenaActual,
                    onCambio = onContrasenaActualChange,
                    etiqueta = "Contraseña actual",
                    icono = Icons.Filled.Key,
                    error = estado.errorActual,
                    esPassword = true,
                    tipoTeclado = KeyboardType.Password,
                    accionTeclado = ImeAction.Done
                )

                AnimatedVisibility(
                    visible = estado.errorGeneral != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.ErrorOutline, null, tint = MaterialTheme.colorScheme.onErrorContainer)
                            Spacer(Modifier.width(8.dp))
                            Text(estado.errorGeneral ?: "", color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { (context as? Activity)?.finish() },
                        modifier = Modifier.weight(1f)
                    ) { Text("Cancelar") }

                    Button(
                        onClick = onGuardar,
                        enabled = !estado.guardando,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (estado.guardando) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text("Guardar")
                        }
                    }
                }
            }
        }
    }
}
