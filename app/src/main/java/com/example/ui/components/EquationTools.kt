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
    var a by rememberSaveable { mutableStateOf("1") }
    var b by rememberSaveable { mutableStateOf("0") }
    var c by rememberSaveable { mutableStateOf("0") }
    val values = listOf(a, b, c).map(ReferenceTools::parseNumber)
    CosmicReferenceCard(Modifier.fillMaxWidth().testTag("equation_solver")) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("ax² + bx + c = 0", style = MaterialTheme.typography.titleLarge)
            Text("Para una ecuación lineal, establece a = 0. Soluciones reales en doble precisión.")
            listOf(Triple("a", a, { v: String -> a = v }), Triple("b", b, { v: String -> b = v }),
                Triple("c", c, { v: String -> c = v })).forEach { (label, value, setter) ->
                OutlinedTextField(value, { if (it.length <= 64) setter(it) }, singleLine = true,
                    label = { Text(label) }, modifier = Modifier.fillMaxWidth().testTag("equation_" + label),
                    isError = value.isNotBlank() && ReferenceTools.parseNumber(value) == null)
            }
            val x = values[0]; val y = values[1]; val z = values[2]
            val result = if (x != null && y != null && z != null) EquationSolver.quadratic(x, y, z) else null
            SelectionContainer {
                Text(when (result) {
                    is EquationSolver.Result.Roots -> result.values.mapIndexed { index, root ->
                        "x" + (index + 1) + " = " + ScientificCalculatorEngine.formatNumber(root)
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
