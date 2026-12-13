package com.example.aplicacioncarabineros.viewmodel

import com.example.aplicacioncarabineros.model.Usuario
import com.example.aplicacioncarabineros.util.Validaciones

/** Todo lo que necesita la pantalla de registro. */
data class RegistroUiState(
    val nombreUsuario: String = "",
    val correo: String = "",
    val contrasena: String = "",
    val repetirContrasena: String = "",
    // "Docente" o "Instructor" (solo una etiqueta, ambos tienen los mismos permisos)
    val rol: String = Usuario.ROL_DOCENTE,
    val intentoEnviar: Boolean = false,
    val guardando: Boolean = false,
    // Error que viene del repositorio: ese correo ya tiene cuenta
    val errorCorreoRepetido: String? = null,
    val errorGeneral: String? = null,
    // true cuando la cuenta se creó: la pantalla pasa al inicio de sesión
    val registroExitoso: Boolean = false
) {
    val errorNombre: String?
        get() = if (intentoEnviar) Validaciones.validarNombreUsuario(nombreUsuario) else null

    val errorCorreo: String?
        get() = if (intentoEnviar) Validaciones.validarCorreo(correo) ?: errorCorreoRepetido
        else errorCorreoRepetido

    val errorContrasena: String?
        get() = if (intentoEnviar) Validaciones.validarContrasena(contrasena) else null

    val errorRepetir: String?
        get() = if (intentoEnviar) Validaciones.validarRepetirContrasena(contrasena, repetirContrasena) else null
}