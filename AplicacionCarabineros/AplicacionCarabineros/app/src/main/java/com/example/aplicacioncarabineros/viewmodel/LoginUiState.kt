package com.example.aplicacioncarabineros.viewmodel

import com.example.aplicacioncarabineros.model.Usuario
import com.example.aplicacioncarabineros.util.Validaciones

/** Todo lo que necesita la pantalla de inicio de sesión. */
data class LoginUiState(
    val correo: String = "",
    val contrasena: String = "",
    val intentoEnviar: Boolean = false,
    val cargando: Boolean = false,
    val errorGeneral: String? = null,
    // Cuando es distinto de null, el login fue exitoso y la pantalla debe continuar
    val usuarioLogueado: Usuario? = null
) {
    // Los errores de cada campo solo se muestran después del primer intento de enviar
    val errorCorreo: String?
        get() = if (intentoEnviar) Validaciones.validarCorreo(correo) else null

    val errorContrasena: String?
        get() = if (intentoEnviar) Validaciones.validarContrasenaLogin(contrasena) else null
}