package com.example.aplicacioncarabineros.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabla "usuarios" (antes era una lista en BaseDatosSimulada).
 * Se mantienen los campos originales: nombreUsuario, correo y contraseña,
 * pero la contraseña ahora se guarda como hash (nunca el texto real).
 * El correo es único: no puede haber dos cuentas con el mismo correo.
 */
@Entity(
    tableName = "usuarios",
    indices = [Index(value = ["correo"], unique = true)]
)
data class Usuario(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val nombreUsuario: String,
    val correo: String,
    val contrasenaHash: String,
    val fechaRegistro: Long = System.currentTimeMillis(),
    // "Docente" o "Instructor": solo una etiqueta (ambos tienen los mismos permisos).
    // Se muestra en el perfil y en las evaluaciones ("Evaluado por: Instructor ...").
    @ColumnInfo(defaultValue = ROL_DOCENTE)
    val rol: String = ROL_DOCENTE
) {
    companion object {
        const val ROL_DOCENTE = "Docente"
        const val ROL_INSTRUCTOR = "Instructor"
        val ROLES = listOf(ROL_DOCENTE, ROL_INSTRUCTOR)
    }
}
