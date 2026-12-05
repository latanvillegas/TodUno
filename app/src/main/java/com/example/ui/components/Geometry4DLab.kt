package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.domain.Geometry4D
import java.util.Locale
import kotlin.math.PI
import kotlin.math.min

@Composable
internal fun Geometry4DLab() {
    var planeIndex by rememberSaveable { mutableStateOf(2) }
    var angle by rememberSaveable { mutableStateOf(25f) }
    var slice by rememberSaveable { mutableStateOf(0f) }
    val planes = Geometry4D.Plane.values()
    val plane = planes[planeIndex]
    val points = remember(plane, angle) {
        Geometry4D.vertices.map { Geometry4D.project(Geometry4D.rotate(it, plane, angle * PI / 180.0)) }
    }
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val radius = Geometry4D.sphereSliceRadius(slice.toDouble())
    CosmicReferenceCard(Modifier.fillMaxWidth().testTag("geometry4d_lab")) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Laboratorio de geometría 4D", style = MaterialTheme.typography.titleLarge)
            Text("Teseracto · 16 vértices · 32 aristas · 8 celdas cúbicas",
                style = MaterialTheme.typography.bodyMedium)
            Text("Plano de rotación", style = MaterialTheme.typography.titleSmall)
            ReferenceTabs(planes.map { it.name }, planeIndex, "geometry4d_plane") { planeIndex = it }
            Canvas(Modifier.fillMaxWidth().height(260.dp).testTag("geometry4d_canvas")
                .semantics { contentDescription = "Proyección bidimensional de un teseracto rotado en el plano " + plane.name }) {
                val scale = min(size.width, size.height) / 8.8f
                val projected = points.map { Offset(center.x + it.x.toFloat()*scale, center.y - it.y.toFloat()*scale) }
                Geometry4D.edges.forEach { edge ->
                    drawLine(if (edge.axis == 3) tertiary else primary,
                        projected[edge.a], projected[edge.b], strokeWidth = 2.dp.toPx())
                }
                projected.forEach { drawCircle(primary, radius = 3.dp.toPx(), center = it) }
            }
            Text("Aristas W en color de acento; proyección 4D → 3D → 2D.",
                style = MaterialTheme.typography.bodySmall)
            Text("Ángulo: %.0f°".format(Locale.US, angle))
            Slider(value = angle, onValueChange = { angle = it }, valueRange = 0f..360f,
                modifier = Modifier.fillMaxWidth().testTag("geometry4d_angle")
                    .semantics { contentDescription = "Ángulo de rotación en grados" })
            TextButton(onClick = { angle = 0f; planeIndex = 2; slice = 0f }) { Text("Restablecer") }
            Text("Esfera estándar S⁴", style = MaterialTheme.typography.titleMedium)
            Text("x² + y² + z² + w² + v² = 1")
            Text("Corte en v = %+.2f · radio = %.4f".format(Locale.US, slice, radius),
                modifier = Modifier.testTag("geometry4d_slice_result"))
            Slider(value = slice, onValueChange = { slice = it }, valueRange = -1f..1f,
                modifier = Modifier.fillMaxWidth().testTag("geometry4d_slice")
                    .semantics { contentDescription = "Quinta coordenada de la esfera estándar" })
            Text(if (radius == 0.0) "El corte es un punto." else "El corte es una esfera S³ de radio √(1 − v²).")
            Text("Modelo educativo de geometría estándar. No detecta estructuras suaves exóticas ni implementa homología de Khovanov.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
