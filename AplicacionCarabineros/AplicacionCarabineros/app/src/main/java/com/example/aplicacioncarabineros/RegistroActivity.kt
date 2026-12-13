package com.example.aplicacioncarabineros

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.aplicacioncarabineros.data.AppDatabase
import com.example.aplicacioncarabineros.data.UsuarioRepository
import com.example.aplicacioncarabineros.model.Usuario
import com.example.aplicacioncarabineros.ui.componentes.CampoTexto
import com.example.aplicacioncarabineros.ui.componentes.Navegacion
import com.example.aplicacioncarabineros.ui.theme.AplicacionCarabinerosTheme
import com.example.aplicacioncarabineros.util.Validaciones
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aplicacioncarabineros.viewmodel.RegistroUiState
import com.example.aplicacioncarabineros.viewmodel.RegistroViewModel

class RegistroActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = UsuarioRepository(AppDatabase.getInstance(this).usuarioDao())

        val viewModel = ViewModelProvider(
            this,
            RegistroViewModel.Factory(repository)
        )[RegistroViewModel::class.java]

        setContent {
            AplicacionCarabinerosTheme {
                val estado by viewModel.uiState.collectAsStateWithLifecycle()
                PantallaRegistro(
                    estado = estado,
                    onNombreChange = { viewModel.cambiarNombre(it) },
                    onCorreoChange = { viewModel.cambiarCorreo(it) },
                    onContrasenaChange = { viewModel.cambiarContrasena(it) },
                    onRepetirChange = { viewModel.cambiarRepetirContrasena(it) },
                    onRolChange = { viewModel.cambiarRol(it) },
                    onRegistrar = { viewModel.registrar() }
                )
            }
        }
    }
}

@Composable
fun PantallaRegistro(
    estado: RegistroUiState,
    onNombreChange: (String) -> Unit,
    onCorreoChange: (String) -> Unit,
    onContrasenaChange: (String) -> Unit,
    onRepetirChange: (String) -> Unit,
    onRolChange: (String) -> Unit,
    onRegistrar: () -> Unit
) {
    val context = LocalContext.current

    // Cuando la cuenta se crea: avisa y abre el inicio de sesión con el correo ya escrito
    LaunchedEffect(estado.registroExitoso) {
        if (estado.registroExitoso) {
            Toast.makeText(context, "Cuenta creada correctamente", Toast.LENGTH_SHORT).show()
            Navegacion.abrir(context, InicioSesionActivity::class.java) {
                putExtra("correo", estado.correo.trim().lowercase())
            }
            (context as? Activity)?.finish()
        }
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 40.dp, vertical = 30.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.escudo_carabineros),
                contentDescription = "Escudo de Carabineros",
                modifier = Modifier.size(90.dp)
            )
            Text("Registro", style = MaterialTheme.typography.headlineMedium)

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
            CampoTexto(
                valor = estado.contrasena,
                onCambio = onContrasenaChange,
                etiqueta = "Contraseña",
                icono = Icons.Filled.Lock,
                error = estado.errorContrasena,
                esPassword = true,
                tipoTeclado = KeyboardType.Password
            )
            IndicadorSeguridadContrasena(estado.contrasena)
            CampoTexto(
                valor = estado.repetirContrasena,
                onCambio = onRepetirChange,
                etiqueta = "Repetir contraseña",
                icono = Icons.Filled.LockReset,
                error = estado.errorRepetir,
                esPassword = true,
                tipoTeclado = KeyboardType.Password,
                accionTeclado = ImeAction.Done
            )

            // ROL: Instructor (carabinero) o Docente (carabinero o civil). Solo es una etiqueta.
            Text("Rol en la escuela", style = MaterialTheme.typography.labelLarge, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Usuario.ROLES.forEach { rol ->
                    FilterChip(
                        selected = estado.rol == rol,
                        onClick = { onRolChange(rol) },
                        label = { Text(rol) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Error general (por ejemplo, si falla la base de datos)
            if (estado.errorGeneral != null) {
                Text(
                    text = estado.errorGeneral,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = onRegistrar,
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
                    Text("Registrarse")
                }
            }
            OutlinedButton(
                onClick = { (context as? Activity)?.finish() }, // vuelve a la bienvenida sin hacer nada
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cancelar")
            }
        }
    }
}

/** Barra que muestra qué tan segura es la contraseña (se usa en Registro y en Editar datos) */
@Composable
fun IndicadorSeguridadContrasena(contrasena: String) {
    val puntos = listOf(
        contrasena.length >= 8,
        contrasena.any { it.isUpperCase() },
        contrasena.any { it.isDigit() },
        contrasena.any { !it.isLetterOrDigit() }
    ).count { it }

    val progreso by animateFloatAsState(targetValue = puntos / 4f, label = "seguridadContrasena")

    val (texto, color) = when (puntos) {
        0, 1 -> "Débil" to MaterialTheme.colorScheme.error
        2, 3 -> "Media" to Color(0xFFF9A825)
        else -> "Fuerte" to Color(0xFF2E7D32)
    }

    AnimatedVisibility(visible = contrasena.isNotEmpty()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            LinearProgressIndicator(
                progress = { progreso },
                color = color,
                modifier = Modifier.fillMaxWidth()
            )
            Text("Seguridad: $texto", style = MaterialTheme.typography.bodySmall, color = color)
        }
    }
}
