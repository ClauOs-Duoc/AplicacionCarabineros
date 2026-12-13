package com.example.aplicacioncarabineros.viewmodel

import com.example.aplicacioncarabineros.model.AlumnoConGrupo

/** Datos que muestra la pantalla de detalle de un alumno. */
data class DetalleAlumnoUiState(
    val cargando: Boolean = true,
    val alumno: AlumnoConGrupo? = null,   // null y cargando = false: no se encontró
    val error: String? = null
)