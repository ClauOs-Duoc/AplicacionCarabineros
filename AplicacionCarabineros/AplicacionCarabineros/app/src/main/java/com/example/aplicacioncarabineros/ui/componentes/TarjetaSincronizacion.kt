package com.example.aplicacioncarabineros.ui.componentes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.aplicacioncarabineros.viewmodel.SincronizacionUiState

/** Estado de la sincronización con la nube: pendientes, sincronizando o al día */
@Composable
fun TarjetaSincronizacion(estado: SincronizacionUiState, onSincronizar: () -> Unit) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            when {
                estado.sincronizando -> CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                estado.totalPendientes > 0 -> Icon(
                    if (estado.sinConexion) Icons.Filled.CloudOff else Icons.Filled.CloudUpload,
                    contentDescription = null, tint = MaterialTheme.colorScheme.tertiary
                )
                else -> Icon(Icons.Filled.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        estado.sincronizando -> "Sincronizando con la nube…"
                        estado.totalPendientes > 0 -> "${estado.totalPendientes} cambios guardados en el teléfono"
                        else -> "Todo sincronizado con la nube"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
                val detalle = estado.mensaje ?: if (estado.totalPendientes > 0) {
                    "Se subirán automáticamente cuando haya señal"
                } else null
                if (detalle != null) {
                    Text(detalle, style = MaterialTheme.typography.bodySmall)
                }
            }
            TextButton(onClick = onSincronizar, enabled = !estado.sincronizando) { Text("Sincronizar") }
        }
    }
}

/** Aviso amarillo de "sin señal" que se muestra arriba en las pantallas de rúbricas */
@Composable
fun AvisoSinConexion(texto: String) {
    androidx.compose.material3.Card(
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        ),
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
            Spacer(Modifier.width(8.dp))
            Text(
                texto,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
    }
}
