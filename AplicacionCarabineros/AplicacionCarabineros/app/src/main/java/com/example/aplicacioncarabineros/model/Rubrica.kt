package com.example.aplicacioncarabineros.model

/*
 * RÚBRICAS Y EVALUACIONES.
 * Estas clases NO son tablas de Room: las rúbricas viven solo en la API (Neon),
 * porque son compartidas entre todos los docentes e instructores.
 * Tienen los mismos nombres de campos que las entidades de Spring Boot (Gson las convierte).
 */

/** Una rúbrica (ej. "Formación física - Unidad 1") */
data class Rubrica(
    val id: Long,
    val nombre: String,
    val descripcion: String,
    val creadorId: Long,
    val creadorNombre: String,
    val fechaCreacion: Long
)

/** Una fila de la rúbrica con su puntaje máximo (ej. "Presentación personal", 10 pts) */
data class Criterio(
    val id: Long,
    val rubricaId: Long,
    val nombre: String,
    val puntajeMaximo: Int,
    val orden: Int
)

/** Lo que responde GET /api/rubricas: la rúbrica con sus criterios */
data class RubricaConCriterios(
    val rubrica: Rubrica,
    val criterios: List<Criterio>
) {
    // Propiedad calculada (no viene en el JSON): suma de los puntajes de los criterios
    val puntajeTotal: Int get() = criterios.sumOf { it.puntajeMaximo }
}

/** La nota de UN alumno con UNA rúbrica */
data class Evaluacion(
    val id: Long,
    val rubricaId: Long,
    val alumnoId: Long,
    val alumnoNombre: String,
    val grupoNumero: Int?,          // null = evaluación individual
    val evaluadorId: Long,
    val evaluadorNombre: String,
    val evaluadorRol: String,       // "Docente" o "Instructor"
    val puntajeObtenido: Double,
    val puntajeMaximo: Int,
    val nota: Double,
    val comentario: String,
    val fecha: Long
)

/** El nivel que obtuvo el alumno en un criterio */
data class DetalleEvaluacion(
    val id: Long,
    val evaluacionId: Long,
    val criterioId: Long,
    val criterioNombre: String,
    val nivel: String,              // LOGRADO, MEDIANAMENTE_LOGRADO, POR_LOGRAR o NO_LOGRADO
    val puntaje: Double,
    val puntajeMaximo: Int
)

data class EvaluacionConDetalle(
    val evaluacion: Evaluacion,
    val detalles: List<DetalleEvaluacion>
)
