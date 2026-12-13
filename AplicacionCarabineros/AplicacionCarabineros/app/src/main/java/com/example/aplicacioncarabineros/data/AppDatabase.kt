package com.example.aplicacioncarabineros.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.aplicacioncarabineros.model.Alumno
import com.example.aplicacioncarabineros.model.Documento
import com.example.aplicacioncarabineros.model.Grupo
import com.example.aplicacioncarabineros.model.Usuario

/**
 * Base de datos SQLite local (Room). REEMPLAZA a BaseDatosSimulada:
 * los datos ya no se pierden al cerrar la app.
 * Se crea UNA sola vez (Singleton) y todas las pantallas la comparten.
 */
@Database(
    entities = [Usuario::class, Grupo::class, Alumno::class, Documento::class],
    version = 2, // v2: se agregó la columna rol en usuarios
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun usuarioDao(): UsuarioDAO
    abstract fun alumnoDao(): AlumnoDAO
    abstract fun grupoDao(): GrupoDAO
    abstract fun documentoDao(): DocumentoDAO
    abstract fun sincronizacionDao(): SincronizacionDAO

    companion object {
        @Volatile
        private var instancia: AppDatabase? = null

        /** Versión 1 -> 2: los usuarios existentes quedan con rol "Docente" */
        val MIGRACION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE usuarios ADD COLUMN rol TEXT NOT NULL DEFAULT 'Docente'")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "aplicacion_carabineros.db"
                )
                    // MIGRACIÓN 1 -> 2: agrega la columna rol SIN borrar los datos del teléfono
                    .addMigrations(MIGRACION_1_2)
                    // Respaldo: si faltara una migración, Room recrea las tablas
                    // (los datos se vuelven a copiar desde la API al iniciar sesión)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build().also { instancia = it }
            }
        }
    }
}
