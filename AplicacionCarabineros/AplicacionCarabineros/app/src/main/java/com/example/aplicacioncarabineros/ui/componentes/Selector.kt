package com.example.aplicacioncarabineros.ui.componentes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

/**
 * Selector desplegable genérico (sirve para alumnos, grupos o cualquier lista).
 * <T> = el tipo de dato; "texto" indica cómo mostrar cada opción.
 * Es la misma idea del SelectorAlumno de Agregar grupo, pero reutilizable.
 */
@Composable
fun <T> Selector(
    etiqueta: String,
    seleccionado: T?,
    opciones: List<T>,
    texto: (T) -> String,
    onSeleccion: (T) -> Unit,
    error: String? = null,
    textoVacio: String = "No hay opciones disponibles"
) {
    var expandido by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { expandido = !expandido }, modifier = Modifier.fillMaxWidth()) {
                Text(seleccionado?.let(texto) ?: etiqueta, modifier = Modifier.weight(1f))
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
                if (opciones.isEmpty()) {
                    DropdownMenuItem(text = { Text(textoVacio) }, onClick = { expandido = false })
                }
                opciones.forEach { opcion ->
                    DropdownMenuItem(
                        text = { Text(texto(opcion)) },
                        onClick = {
                            onSeleccion(opcion)
                            expandido = false
                        }
                    )
                }
            }
        }
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}
