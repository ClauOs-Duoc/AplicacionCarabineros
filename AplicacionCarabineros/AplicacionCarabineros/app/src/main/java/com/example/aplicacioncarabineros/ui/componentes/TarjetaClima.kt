package com.example.aplicacioncarabineros.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.aplicacioncarabineros.model.DiaPronostico
import com.example.aplicacioncarabineros.util.CodigoClima
import com.example.aplicacioncarabineros.viewmodel.ClimaUiState
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Tarjeta del clima (API externa Open-Meteo) para la pantalla de Inicio.
 * Muestra 3 estados: cargando, error (con botón reintentar) o el clima.
 */
@Composable
fun TarjetaClima(estado: ClimaUiState, onReintentar: () -> Unit) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            when {
                estado.cargando -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("Obteniendo el clima…")
                }

                estado.error != null || estado.clima == null -> Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        estado.error ?: "Clima no disponible",
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.error
                    )
                    IconButton(onClick = onReintentar) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Reintentar")
                    }
                }

                else -> {
                    val clima = requireNotNull(estado.clima) // aquí siempre hay clima (ver condición anterior)
                    // Lugar + botón actualizar
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.LocationOn, contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)
                        )
                        Text(
                            clima.lugar,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onReintentar, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Actualizar clima")
                        }
                    }
                    // Clima actual
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            CodigoClima.emoji(clima.codigo, clima.esDeDia),
                            style = MaterialTheme.typography.displaySmall
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                "${clima.temperatura.roundToInt()}°C · ${CodigoClima.descripcion(clima.codigo)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            val detalles = listOfNotNull(
                                clima.sensacionTermica?.let { "Sensación ${it.roundToInt()}°" },
                                clima.humedad?.let { "Humedad $it%" },
                                clima.viento?.let { "Viento ${it.roundToInt()} km/h" }
                            )
                            Text(detalles.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        CodigoClima.recomendacion(clima.codigo, clima.temperatura),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    // Pronóstico de los próximos días
                    if (clima.pronostico.size > 1) {
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            clima.pronostico.drop(1).take(3).forEach { dia -> DiaClima(dia) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiaClima(dia: DiaPronostico) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(nombreDia(dia.fecha), style = MaterialTheme.typography.labelMedium)
        Text(CodigoClima.emoji(dia.codigo))
        Text(
            "${dia.maxima.roundToInt()}° / ${dia.minima.roundToInt()}°",
            style = MaterialTheme.typography.bodySmall
        )
        dia.probabilidadLluvia?.let {
            Text("💧 $it%", style = MaterialTheme.typography.labelSmall)
        }
    }
}

/** "2026-12-01" -> "mar" (día de la semana abreviado en español) */
private fun nombreDia(fecha: String): String = try {
    LocalDate.parse(fecha).dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("es-CL"))
} catch (e: Exception) {
    fecha
}
