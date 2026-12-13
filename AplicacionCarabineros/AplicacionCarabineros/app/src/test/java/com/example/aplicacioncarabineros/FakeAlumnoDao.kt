package com.example.aplicacioncarabineros

import com.example.aplicacioncarabineros.data.AlumnoDAO
import com.example.aplicacioncarabineros.model.Alumno
import com.example.aplicacioncarabineros.model.AlumnoConGrupo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Solo se usa en test/. Reemplaza a Room con un mapa en memoria. */
class FakeAlumnoDao : AlumnoDAO {
    val alumnos = mutableMapOf<Long, Alumno>()
    // Número de cada grupo, para imitar el LEFT JOIN de la consulta real
    val numerosDeGrupo = mutableMapOf<Long, Int>()
    private var siguienteId = 1L

    override suspend fun insertar(alumno: Alumno): Long {
        // Igual que Room: el RUT es único
        if (alumnos.values.any { it.rut == alumno.rut }) {
            throw IllegalStateException("RUT repetido")
        }
        val id = if (alumno.id == 0L) siguienteId++ else alumno.id
        alumnos[id] = alumno.copy(id = id)
        return id
    }

    override fun listarConGrupo(): Flow<List<AlumnoConGrupo>> =
        flowOf(
            alumnos.values
                .sortedBy { it.nombreCompleto }
                .map { AlumnoConGrupo(it, it.grupoId?.let { g -> numerosDeGrupo[g] }) }
        )

    override suspend fun buscarConGrupo(id: Long): AlumnoConGrupo? =
        alumnos[id]?.let { AlumnoConGrupo(it, it.grupoId?.let { g -> numerosDeGrupo[g] }) }

    override suspend fun buscarPorRut(rut: String): Alumno? =
        alumnos.values.firstOrNull { it.rut == rut }

    override fun listarSinGrupo(): Flow<List<Alumno>> =
        flowOf(alumnos.values.filter { it.grupoId == null }.sortedBy { it.nombreCompleto })

    override fun contar(): Flow<Int> = flowOf(alumnos.size)

    override suspend fun guardar(alumno: Alumno) {
        alumnos[alumno.id] = alumno
    }

    override suspend fun eliminarOtrosConRut(rut: String, id: Long) {
        alumnos.values.removeAll { it.rut == rut && it.id != id }
    }
}