package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.EquationSolver
import com.example.domain.ReferenceTools
import com.example.domain.ScientificCalculatorEngine

@Composable
internal fun EquationTools() {
    var mode by rememberSaveable { mutableStateOf(0) }
    var d by rememberSaveable { mutableStateOf("0") }
    var e by rememberSaveable { mutableStateOf("1") }
    var f by rememberSaveable { mutableStateOf("0") }
    var a by rememberSaveable { mutableStateOf("1") }
    var b by rememberSaveable { mutableStateOf("0") }
    var c by rememberSaveable { mutableStateOf("0") }
    val values = listOf(a, b, c).map(ReferenceTools::parseNumber)
    CosmicReferenceCard(Modifier.fillMaxWidth().testTag("equation_solver")) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ReferenceTabs(listOf("Polinomio", "Sistema 2×2"), mode, "equation_mode") { mode = it }
            Text(if (mode == 0) "ax² + bx + c = 0" else "ax + by = c · dx + ey = f", style = MaterialTheme.typography.titleLarge)
            Text(if (mode == 0) "Para una ecuación lineal, establece a = 0." else "Introduce los seis coeficientes del sistema.")
            val first = listOf(Triple("a", a, { v: String -> a = v }), Triple("b", b, { v: String -> b = v }),
                Triple("c", c, { v: String -> c = v }))
            val fields = if (mode == 0) first else first + listOf(Triple("d", d, { v: String -> d = v }),
                Triple("e", e, { v: String -> e = v }), Triple("f", f, { v: String -> f = v }))
            fields.forEach { (label, value, setter) ->
                OutlinedTextField(value, { if (it.length <= 64) setter(it) }, singleLine = true,
                    label = { Text(label) }, modifier = Modifier.fillMaxWidth().testTag("equation_" + label),
                    isError = value.isNotBlank() && ReferenceTools.parseNumber(value) == null)
            }
            val x = values[0]; val y = values[1]; val z = values[2]
            val u = ReferenceTools.parseNumber(d); val v = ReferenceTools.parseNumber(e); val w = ReferenceTools.parseNumber(f)
            val result = if (x != null && y != null && z != null) {
                if (mode == 0) EquationSolver.quadratic(x, y, z)
                else if (u != null && v != null && w != null) EquationSolver.linearSystem(x, y, z, u, v, w)
                else null
            } else null
            SelectionContainer {
                Text(when (result) {
                    is EquationSolver.Result.Roots -> result.values.mapIndexed { index, root ->
                        (if (mode == 1) listOf("x", "y")[index] else "x" + (index + 1)) + " = " + ScientificCalculatorEngine.formatNumber(root)
                    }.joinToString("\n")
                    EquationSolver.Result.None -> "Sin soluciones reales"
                    EquationSolver.Result.Infinite -> "Infinitas soluciones"
                    EquationSolver.Result.OutsideRange -> "Fuera del rango numérico"
                    null -> "Introduce coeficientes válidos"
                }, style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag("equation_result"))
            }
        }
    }
}
