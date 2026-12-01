package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.RadixConverter

@Composable
internal fun ReferenceRadixConverter() {
    var baseIndex by rememberSaveable { mutableStateOf(2) }
    var raw by rememberSaveable { mutableStateOf("0") }
    val bases = RadixConverter.bases
    val labels = listOf("Binario", "Octal", "Decimal", "Hexadecimal")
    val result = RadixConverter.convert(raw, bases[baseIndex])
    val context = LocalContext.current
    CosmicReferenceCard(Modifier.fillMaxWidth().testTag("radix_converter")) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Conversión exacta de enteros", style = MaterialTheme.typography.titleMedium)
            ReferenceTabs(labels, baseIndex, "radix_base") { next ->
                if (next != baseIndex) {
                    raw = result?.get(bases[next])?.takeIf { it.length <= 256 } ?: ""
                    baseIndex = next
                }
            }
            OutlinedTextField(raw, { if (it.length <= 256) raw = it }, singleLine = true,
                label = { Text("Entero con signo opcional") },
                isError = raw.isNotBlank() && result == null,
                modifier = Modifier.fillMaxWidth().testTag("radix_input"))
            if (result == null) {
                Text("Introduce dígitos válidos para la base seleccionada.", color = MaterialTheme.colorScheme.error)
            } else {
                bases.forEachIndexed { index, base ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(labels[index], style = MaterialTheme.typography.labelMedium)
                            SelectionContainer {
                                Text(result.getValue(base), style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.testTag("radix_result_" + base))
                            }
                        }
                        TextButton(onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("TodUno", result.getValue(base)))
                        }) { Text("Copiar") }
                    }
                }
            }
        }
    }
}
