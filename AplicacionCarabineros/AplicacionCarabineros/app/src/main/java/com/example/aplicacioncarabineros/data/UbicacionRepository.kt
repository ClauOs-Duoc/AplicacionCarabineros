package com.example.aplicacioncarabineros.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import com.example.aplicacioncarabineros.model.Ubicacion
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Obtiene la UBICACIÓN del teléfono con el GPS (función nativa de Android).
 * Usa LocationManager, que viene incluido en Android (no necesita librerías extra).
 *
 * Si el usuario no dio permiso, el GPS está apagado o tarda demasiado,
 * devuelve la ubicación por defecto (Escuela de Carabineros, Santiago).
 * Así la tarjeta de clima SIEMPRE muestra algo.
 */
class UbicacionRepository(context: Context) {

    private val appContext = context.applicationContext
    private val locationManager =
        appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    fun tienePermiso(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    suspend fun obtenerUbicacion(): Ubicacion {
        if (!tienePermiso()) return Ubicacion.POR_DEFECTO

        // Máximo 8 segundos esperando al GPS; si no responde, se usa la ubicación por defecto
        val location = withTimeoutOrNull(8_000) { pedirUbicacionActual() }
            ?: ultimaUbicacionConocida()
            ?: return Ubicacion.POR_DEFECTO

        val nombre = withTimeoutOrNull(4_000) { nombreDelLugar(location) } ?: "Tu ubicación"
        return Ubicacion(location.latitude, location.longitude, nombre, esGps = true)
    }

    /** Elige el mejor proveedor encendido: fused (Android 12+), red o GPS */
    private fun proveedorDisponible(): String? = listOf(
        LocationManager.FUSED_PROVIDER,
        LocationManager.NETWORK_PROVIDER,
        LocationManager.GPS_PROVIDER
    ).firstOrNull { proveedor ->
        try {
            locationManager.isProviderEnabled(proveedor)
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    /** Pide UNA ubicación nueva y espera la respuesta (convierte el callback en suspend) */
    private suspend fun pedirUbicacionActual(): Location? {
        val proveedor = proveedorDisponible() ?: return null
        return suspendCancellableCoroutine { continuacion ->
            val cancelar = CancellationSignal()
            continuacion.invokeOnCancellation { cancelar.cancel() }
            try {
                locationManager.getCurrentLocation(
                    proveedor,
                    cancelar,
                    ContextCompat.getMainExecutor(appContext)
                ) { location -> if (continuacion.isActive) continuacion.resume(location) }
            } catch (e: SecurityException) {
                continuacion.resume(null) // se quitó el permiso
            }
        }
    }

    private fun ultimaUbicacionConocida(): Location? = try {
        locationManager.getProviders(true)
            .mapNotNull { locationManager.getLastKnownLocation(it) }
            .maxByOrNull { it.time }
    } catch (e: SecurityException) {
        null
    }

    /** Convierte coordenadas en el nombre de la comuna o ciudad (ej: "Providencia") */
    private suspend fun nombreDelLugar(location: Location): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(appContext, Locale.forLanguageTag("es-CL"))
        return suspendCancellableCoroutine { continuacion ->
            geocoder.getFromLocation(location.latitude, location.longitude, 1,
                object : Geocoder.GeocodeListener {
                    override fun onGeocode(direcciones: MutableList<android.location.Address>) {
                        val dir = direcciones.firstOrNull()
                        val nombre = dir?.locality ?: dir?.subAdminArea ?: dir?.adminArea
                        if (continuacion.isActive) continuacion.resume(nombre)
                    }

                    override fun onError(mensaje: String?) {
                        if (continuacion.isActive) continuacion.resume(null)
                    }
                })
        }
    }
}
