package com.example.aplicacioncarabineros.viewmodel

import com.example.aplicacioncarabineros.util.Validaciones

/** Todo lo que necesita la pantalla de editar datos de usuario. */
data class EditarUsuarioUiState(
    val nombreUsuario: String = "",
    val correo: String = "",
    val nuevaContrasena: String = "",
    val repetirContrasena: String = "",
    val contrasenaActual: String = "",
    // false mientras se cargan los datos actuales del usuario
    val datosCargados: Boolean = false,
    val intentoEnviar: Boolean = false,
    val guardando: Boolean = false,
    val errorGeneral: String? = null,
    // true cuando se guardó: la pantalla actualiza la sesión y se cierra
    val guardadoExitoso: Boolean = false
) {
    val errorNombre: String?
        get() = if (intentoEnviar) Validaciones.validarNombreUsuario(nombreUsuario) else null

    val errorCorreo: String?
        get() = if (intentoEnviar) Validaciones.validarCorreo(correo) else null

    val errorNueva: String?
        get() = if (intentoEnviar) Validaciones.validarNuevaContrasena(nuevaContrasena) else null

    // "Repetir" solo se valida si se escribió una contraseña nueva
    val errorRepetir: String?
        get() = if (intentoEnviar && nuevaContrasena.isNotEmpty())
            Validaciones.validarRepetirContrasena(nuevaContrasena, repetirContrasena) else null

    val errorActual: String?
        get() = if (intentoEnviar) Validaciones.validarContrasenaLogin(contrasenaActual) else null
}