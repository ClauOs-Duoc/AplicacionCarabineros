package com.example.aplicacioncarabineros.viewmodel

import com.example.aplicacioncarabineros.model.GrupoConIntegrantes

/** Datos que muestra la lista de grupos. */
data class ListaGruposUiState(
    val cargando: Boolean = true,
    val grupos: List<GrupoConIntegrantes> = emptyList()
)