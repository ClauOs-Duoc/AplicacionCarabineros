package com.example.aplicacioncarabineros.viewmodel

import com.example.aplicacioncarabineros.model.Usuario

/** Datos que muestra la pantalla de perfil. */
data class PerfilUiState(
    val usuario: Usuario? = null,   // null mientras carga
    val totalDocumentos: Int = 0
)