package com.example.aplicacioncarabineros.viewmodel

import com.example.aplicacioncarabineros.model.Alumno

/** Todo lo que necesita la pantalla de crear un grupo. */
data class AgregarGrupoUiState(
    // Alumnos que todavía no tienen grupo (vienen de la base de datos)
    val alumnosSinGrupo: List<Alumno> = emptyList(),
    val cargando: Boolean = true,
    // Ids de los 3 alumnos elegidos (null = aún no elegido)
    val id1: Long? = null,
    val id2: Long? = null,
    val id3: Long? = null,
    val guardando: Boolean = false,
    val errorGeneral: String? = null,
    // Cuando es distinto de null, el grupo se creó y esta es su número
    val numeroGrupoCreado: Int? = null
) {
    val alumno1: Alumno? get() = alumnosSinGrupo.find { it.id == id1 }
    val alumno2: Alumno? get() = alumnosSinGrupo.find { it.id == id2 }
    val alumno3: Alumno? get() = alumnosSinGrupo.find { it.id == id3 }

    private val seleccionados: List<Alumno>
        get() = listOfNotNull(alumno1, alumno2, alumno3)

    // Avisa que no hay suficientes alumnos (solo cuando ya terminó de cargar)
    val faltanAlumnos: Boolean
        get() = !cargando && alumnosSinGrupo.size < 3

    // Opciones de cada selector: los alumnos sin grupo que no estén elegidos en otro selector
    fun opcionesPara(actual: Alumno?): List<Alumno> =
        alumnosSinGrupo.filter { alumno -> alumno == actual || alumno !in seleccionados }
}