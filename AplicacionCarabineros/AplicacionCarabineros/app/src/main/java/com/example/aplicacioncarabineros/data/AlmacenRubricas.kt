package com.example.aplicacioncarabineros.data

import android.content.Context
import com.example.aplicacioncarabineros.data.remote.CrearEvaluacionRequest
import com.example.aplicacioncarabineros.model.EvaluacionConDetalle
import com.example.aplicacioncarabineros.model.RubricaConCriterios
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Copia LOCAL de las rúbricas para trabajar SIN SEÑAL:
 * - la última lista de rúbricas y sus resultados (para verlas sin conexión)
 * - la COLA de evaluaciones hechas sin conexión (se envían al sincronizar)
 *
 * Es una interfaz para poder cambiar dónde se guarda:
 * en la app se usa SharedPreferences (AlmacenRubricasPrefs) y en las pruebas, memoria (AlmacenRubricasMemoria).
 */
interface AlmacenRubricas {
    fun guardarRubricas(lista: List<RubricaConCriterios>)
    fun leerRubricas(): List<RubricaConCriterios>
    fun guardarResultados(rubricaId: Long, lista: List<EvaluacionConDetalle>)
    fun leerResultados(rubricaId: Long): List<EvaluacionConDetalle>
    fun leerPendientes(): List<CrearEvaluacionRequest>
    fun guardarPendientes(lista: List<CrearEvaluacionRequest>)
}

/** Guarda la copia en SharedPreferences como texto JSON (con Gson, la misma librería que usa Retrofit) */
class AlmacenRubricasPrefs(context: Context) : AlmacenRubricas {

    private val prefs = context.applicationContext.getSharedPreferences("rubricas_sin_conexion", Context.MODE_PRIVATE)
    private val gson = Gson()

    private val tipoRubricas = object : TypeToken<List<RubricaConCriterios>>() {}.type
    private val tipoResultados = object : TypeToken<List<EvaluacionConDetalle>>() {}.type
    private val tipoPendientes = object : TypeToken<List<CrearEvaluacionRequest>>() {}.type

    override fun guardarRubricas(lista: List<RubricaConCriterios>) =
        prefs.edit().putString("rubricas", gson.toJson(lista)).apply()

    override fun leerRubricas(): List<RubricaConCriterios> = leer("rubricas", tipoRubricas)

    override fun guardarResultados(rubricaId: Long, lista: List<EvaluacionConDetalle>) =
        prefs.edit().putString("resultados_$rubricaId", gson.toJson(lista)).apply()

    override fun leerResultados(rubricaId: Long): List<EvaluacionConDetalle> =
        leer("resultados_$rubricaId", tipoResultados)

    override fun leerPendientes(): List<CrearEvaluacionRequest> = leer("pendientes", tipoPendientes)

    // commit() (y no apply()) para que la cola quede guardada aunque la app se cierre justo después
    override fun guardarPendientes(lista: List<CrearEvaluacionRequest>) {
        prefs.edit().putString("pendientes", gson.toJson(lista)).commit()
    }

    private fun <T> leer(clave: String, tipo: java.lang.reflect.Type): List<T> = try {
        val json = prefs.getString(clave, null) ?: return emptyList()
        gson.fromJson<List<T>>(json, tipo) ?: emptyList()
    } catch (e: Exception) {
        emptyList() // si la copia estuviera dañada, se ignora
    }
}

/** Versión en memoria: se usa en las pruebas unitarias (no necesita Android) */
class AlmacenRubricasMemoria : AlmacenRubricas {
    private var rubricas = emptyList<RubricaConCriterios>()
    private val resultados = mutableMapOf<Long, List<EvaluacionConDetalle>>()
    private var pendientes = emptyList<CrearEvaluacionRequest>()

    override fun guardarRubricas(lista: List<RubricaConCriterios>) { rubricas = lista }
    override fun leerRubricas() = rubricas
    override fun guardarResultados(rubricaId: Long, lista: List<EvaluacionConDetalle>) { resultados[rubricaId] = lista }
    override fun leerResultados(rubricaId: Long) = resultados[rubricaId].orEmpty()
    override fun leerPendientes() = pendientes
    override fun guardarPendientes(lista: List<CrearEvaluacionRequest>) { pendientes = lista }
}
