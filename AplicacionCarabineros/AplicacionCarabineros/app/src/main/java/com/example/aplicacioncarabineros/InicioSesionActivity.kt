package com.example.aplicacioncarabineros

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.aplicacioncarabineros.data.AppDatabase
import com.example.aplicacioncarabineros.data.SesionManager
import com.example.aplicacioncarabineros.data.UsuarioRepository
import com.example.aplicacioncarabineros.ui.componentes.CampoTexto
import com.example.aplicacioncarabineros.ui.componentes.Navegacion
import com.example.aplicacioncarabineros.ui.theme.AplicacionCarabinerosTheme
import com.example.aplicacioncarabineros.util.Validaciones
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aplicacioncarabineros.viewmodel.LoginUiState
import com.example.aplicacioncarabineros.viewmodel.LoginViewModel

/** INICIAR SESIÓN */
class InicioSesionActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = UsuarioRepository(AppDatabase.getInstance(this).usuarioDao())
        val sesion = SesionManager(this)
        // Si viene desde el registro, llega el correo para no escribirlo de nuevo
        val correoInicial = intent.getStringExtra("correo") ?: ""

        // Crea u obtiene el ViewModel (sobrevive al giro de pantalla)
        val viewModel = ViewModelProvider(
            this,
            LoginViewModel.Factory(repository, correoInicial)
        )[LoginViewModel::class.java]

        setContent {
            AplicacionCarabinerosTheme {
                // Observa el estado: la pantalla se redibuja sola cuando cambia
                val estado by viewModel.uiState.collectAsStateWithLifecycle()
                PantallaInicioSesion(
                    estado = estado,
                    sesion = sesion,
                    onCorreoChange = { viewModel.cambiarCorreo(it) },
                    onContrasenaChange = { viewModel.cambiarContrasena(it) },
                    onIniciarSesion = { viewModel.iniciarSesion() }
                )
            }
        }
    }
}

@Composable
fun PantallaInicioSesion(
    estado: LoginUiState,
    sesion: SesionManager,
    onCorreoChange: (String) -> Unit,
    onContrasenaChange: (String) -> Unit,
    onIniciarSesion: () -> Unit
) {
    val context = LocalContext.current

    // Cuando el ViewModel informa un login exitoso: guarda la sesión y entra a la app
    LaunchedEffect(estado.usuarioLogueado) {
        estado.usuarioLogueado?.let { usuario ->
            sesion.iniciarSesion(usuario.id, usuario.nombreUsuario)
            Toast.makeText(context, "Inicio de sesión exitoso", Toast.LENGTH_SHORT).show()
            Navegacion.irAPrincipalLimpiando(context)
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
            Text("Iniciar sesión", style = MaterialTheme.typography.headlineMedium)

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
                tipoTeclado = KeyboardType.Password,
                accionTeclado = ImeAction.Done
            )

            // ANIMACIÓN: el mensaje de error aparece/desaparece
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
                        Icon(
                            Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(estado.errorGeneral ?: "", color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }

            Button(
                onClick = onIniciarSesion,
                enabled = !estado.cargando,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (estado.cargando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Iniciar sesión")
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
