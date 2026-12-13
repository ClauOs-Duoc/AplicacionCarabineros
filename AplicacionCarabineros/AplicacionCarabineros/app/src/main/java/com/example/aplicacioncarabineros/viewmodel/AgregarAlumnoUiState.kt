package com.example.aplicacioncarabineros.viewmodel

import com.example.aplicacioncarabineros.util.Validaciones

/** Todo lo que necesita el formulario de agregar alumno. */
data class AgregarAlumnoUiState(
    val nombreCompleto: String = "",
    val rut: String = "",
    val telefono: String = "",
    val correo: String = "",
    val intentoEnviar: Boolean = false,
    val guardando: Boolean = false,
    // Error que viene del repositorio: ya existe un alumno con ese RUT
    val errorRutRepetido: String? = null,
    val errorGeneral: String? = null,
    // true cuando el alumno se guardó: la pantalla avisa y se cierra
    val alumnoAgregado: Boolean = false
) {
    val errorNombre: String?
        get() = if (intentoEnviar) Validaciones.validarNombreCompleto(nombreCompleto) else null

    val errorRut: String?
        get() = if (intentoEnviar) Validaciones.validarRut(rut) ?: errorRutRepetido
        else errorRutRepetido

    val errorTelefono: String?
        get() = if (intentoEnviar) Validaciones.validarTelefono(telefono) else null

    val errorCorreo: String?
        get() = if (intentoEnviar) Validaciones.validarCorreo(correo) else null
}