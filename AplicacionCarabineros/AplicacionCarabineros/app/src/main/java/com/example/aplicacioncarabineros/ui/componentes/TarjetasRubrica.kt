package com.example.aplicacioncarabineros.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.aplicacioncarabineros.model.EvaluacionConDetalle
import com.example.aplicacioncarabineros.model.RubricaConCriterios
import com.example.aplicacioncarabineros.util.Calificaciones
import com.example.aplicacioncarabineros.util.Formato
import com.example.aplicacioncarabineros.util.NivelLogro

/** Tarjeta de una rúbrica en la lista */
@Composable
fun TarjetaRubrica(item: RubricaConCriterios, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(onClick = onClick, modifier = modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                Icon(Icons.Filled.Quiz, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.rubrica.nombre, style = MaterialTheme.typography.titleMedium)
                if (item.rubrica.descripcion.isNotBlank()) {
                    Text(
                        item.rubrica.descripcion,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    "${item.criterios.size} criterios · ${item.puntajeTotal} pts · por ${item.rubrica.creadorNombre}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Ver rúbrica")
        }
    }
}

/** Círculo con la nota: verde (primario) si aprueba, rojo si no */
@Composable
fun CirculoNota(nota: Double, tamano: Int = 52) {
    val aprobado = Calificaciones.aprobado(nota)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(tamano.dp)
            .clip(CircleShape)
            .background(
                if (aprobado) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.errorContainer
            )
    ) {
        Text(
            Calificaciones.formatoNota(nota),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (aprobado) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onErrorContainer
        )
    }
}

/** Tarjeta de una evaluación: alumno, nota y, al tocarla, el detalle por criterio */
@Composable
fun TarjetaEvaluacion(item: EvaluacionConDetalle, modifier: Modifier = Modifier) {
    var expandida by rememberSaveable(item.evaluacion.id) { mutableStateOf(false) }
    val e = item.evaluacion

    Card(onClick = { expandida = !expandida }, modifier = modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(e.alumnoNombre, style = MaterialTheme.typography.titleSmall)
                    if (e.grupoNumero != null) {
                        Text("Evaluación grupal · Grupo ${e.grupoNumero}", style = MaterialTheme.typography.labelSmall)
                    }
                    Text(
                        "Evaluado por: ${e.evaluadorRol} ${e.evaluadorNombre}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "${Calificaciones.formatoPuntaje(e.puntajeObtenido)} / ${e.puntajeMaximo} pts · ${Formato.fecha(e.fecha)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                CirculoNota(e.nota)
            }
            AnimatedVisibility(visible = expandida) {
                Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HorizontalDivider()
                    item.detalles.forEach { d ->
                        val nivel = NivelLogro.desde(d.nivel)?.etiqueta ?: d.nivel
                        Row {
                            Text(d.criterioNombre, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Text(
                                "$nivel (${Calificaciones.formatoPuntaje(d.puntaje)}/${d.puntajeMaximo})",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    if (e.comentario.isNotBlank()) {
                        Text("Comentario: ${e.comentario}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
