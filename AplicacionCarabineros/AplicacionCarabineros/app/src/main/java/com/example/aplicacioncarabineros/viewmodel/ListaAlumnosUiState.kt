package com.example.aplicacioncarabineros.viewmodel

import com.example.aplicacioncarabineros.model.AlumnoConGrupo

/** Datos que muestra la lista de alumnos. */
data class ListaAlumnosUiState(
    val cargando: Boolean = true,
    val alumnos: List<AlumnoConGrupo> = emptyList()
)