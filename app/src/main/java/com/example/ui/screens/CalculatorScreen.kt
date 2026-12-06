package com.example.ui.screens

import com.example.ui.components.ReferenceTabs
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.ui.components.ReferenceAstronomyTools
import com.example.ui.components.ReferenceConverter
import com.example.ui.components.CosmicReferenceCard
import com.example.ui.components.mainPanelItem
import com.example.ui.components.sidePanelItem
import com.example.ui.theme.CalculatorShellBackground
import com.example.ui.theme.LocalAppHaptics
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.components.PremiumDashboard
import com.example.ui.components.PremiumSectionHeader
import com.example.ui.components.fullWidthItem
import com.example.ui.components.focusableMainPanelItem
import com.example.ui.components.focusableSidePanelItem
import com.example.ui.components.ReferenceRadixConverter
import com.example.ui.theme.CalculatorTheme
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import com.example.ui.components.LocalCompactInstrument
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.domain.ScientificCalculatorEngine
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CalculationRecord
import com.example.ui.SeleniaUiState
import com.example.ui.components.SeleniaVectorIcons
import kotlinx.coroutines.delay

@Composable
fun CalculatorScreen(
    uiState: SeleniaUiState,
    onToggleRadiansMode: () -> Unit = {},
    onToggleInverseTrigMode: () -> Unit = {},
    onInputToken: (String) -> Unit,
    onInsertLastAnswer: () -> Unit = {},
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    onEvaluate: (String?) -> Unit,
    onUseHistoryItem: (CalculationRecord) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
    quickSettings: (@Composable () -> Unit)? = null,
    onExpressionChanged: ((String) -> Unit)? = null,
    onMemoryChange: ((Double?) -> Unit)? = null
) {
    val context = LocalContext.current
    val preferences = remember(context) { CalculatorExperienceStore.preferences(context) }
    var experience by remember(preferences) { mutableStateOf(CalculatorExperienceStore.read(preferences)) }
    DisposableEffect(preferences) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            experience = CalculatorExperienceStore.read(preferences)
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        experience = CalculatorExperienceStore.read(preferences)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val sound = rememberCalculatorSound(experience.sound)
    CalculatorTheme {
      CompositionLocalProvider(
          LocalCalculatorExperience provides experience,
          LocalCalculatorExperienceUpdate provides { next ->
              experience = next
              CalculatorExperienceStore.save(preferences, next)
          },
          LocalCalculatorSound provides sound
      ) {
        Box(
            modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            ScientificCalculatorContent(
                uiState = uiState,
                onToggleRadiansMode = onToggleRadiansMode,
                onToggleInverseTrigMode = onToggleInverseTrigMode,
                onInputToken = onInputToken,
                onInsertLastAnswer = onInsertLastAnswer,
                onClear = onClear,
                onBackspace = onBackspace,
                onEvaluate = onEvaluate,
                onUseHistoryItem = onUseHistoryItem,
                onClearHistory = onClearHistory,
                quickSettings = quickSettings,
                onExpressionChanged = onExpressionChanged,
                onMemoryChange = onMemoryChange
            )
        }
      }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScientificCalculatorContent(
    uiState: SeleniaUiState,
    onToggleRadiansMode: () -> Unit,
    onToggleInverseTrigMode: () -> Unit,
    onInputToken: (String) -> Unit,
    onInsertLastAnswer: () -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    onEvaluate: (String?) -> Unit,
    onUseHistoryItem: (CalculationRecord) -> Unit,
    onClearHistory: () -> Unit,
    quickSettings: (@Composable () -> Unit)?,
    onExpressionChanged: ((String) -> Unit)?,
    onMemoryChange: ((Double?) -> Unit)?
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalAppHaptics.current
    val tactileProfile = LocalCalculatorExperience.current.haptics
    val dark = LocalAppDarkTheme.current
    val displayBorder = remember(dark) { calculatorDisplayBorder(dark) }
    var copiedFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            delay(1600L)
            copiedFeedback = false
        }
    }

    fun copyResultToClipboard() {
        val valueToCopy = uiState.liveResultPreview
        if (valueToCopy.isBlank() || valueToCopy == "Error") return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("TodUno Resultado", valueToCopy))
        if (hapticsEnabled) performCalculatorHaptic(context, haptic, tactileProfile, CalculatorKeyKind.EQUAL)
        copiedFeedback = true
    }

    val isInv = uiState.isInverseTrigMode
    var referenceTab by rememberSaveable { mutableStateOf(0) }
    var fallbackMemory by rememberSaveable { mutableStateOf(0.0) }
    val memory = if (onMemoryChange != null) uiState.scientificMemory else fallbackMemory
    fun changeMemory(delta: Double?) {
        if (onMemoryChange != null) onMemoryChange(delta)
        else fallbackMemory = if (delta == null) 0.0 else (fallbackMemory + delta).takeIf { it.isFinite() } ?: fallbackMemory
    }
    var showMemory by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var resultConfirmation by remember { mutableStateOf(0L) }
    var editor by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(uiState.expression, TextRange(uiState.expression.length)))
    }
    var historyQuery by rememberSaveable { mutableStateOf("") }
    val historyMatches = remember(uiState.calculationHistory, historyQuery) {
        filterCalculatorHistory(uiState.calculationHistory, historyQuery)
    }
    LaunchedEffect(uiState.expression, editing) {
        if (editing && editor.text != uiState.expression) {
            editor = TextFieldValue(uiState.expression, TextRange(
                editor.selection.start.coerceIn(0, uiState.expression.length),
                editor.selection.end.coerceIn(0, uiState.expression.length)))
        }
    }
    fun updateEditor(next: TextFieldValue) {
        if (next.text.length > ScientificCalculatorEngine.MAX_EXPRESSION_LENGTH) return
        val changed = next.text != editor.text
        editor = next
        if (changed) onExpressionChanged?.invoke(next.text)
    }
    fun inputToken(token: String) {
        if (editing && onExpressionChanged != null) updateEditor(insertCalculatorToken(editor, token))
        else onInputToken(token)
    }
    fun deleteToken() {
        if (editing && onExpressionChanged != null) updateEditor(deleteCalculatorToken(editor))
        else onBackspace()
    }
    fun startEditing(expression: String) {
        if (onExpressionChanged == null) return
        editor = TextFieldValue(expression, TextRange(expression.length))
        editing = true
        if (expression != uiState.expression) onExpressionChanged(expression)
    }
    var showExperience by rememberSaveable { mutableStateOf(false) }
    if (showExperience) CalculatorExperienceDialog { showExperience = false }
    val evaluated = remember(uiState.expression, uiState.isRadiansMode) {
        com.example.domain.ScientificCalculatorEngine.evaluate(uiState.expression, uiState.isRadiansMode).getOrNull()
    }
    val wideHistory = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 800 && androidx.compose.ui.platform.LocalDensity.current.fontScale <= 1.15f

    PremiumDashboard(tag = "calculator_dashboard", spacing = 12.dp, referencePanels = true) {
        fullWidthItem("calculator_heading") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PremiumSectionHeader(stringResource(R.string.premium_calculator_title), "")
                ReferenceTabs(listOf("Científica", "Astronómica", "Conversor", "Historial", "Programador", "Ecuaciones"), referenceTab,
                    "calculator_reference_tab") { referenceTab = it }
            }
        }
        if (referenceTab == 1) fullWidthItem("astronomical_calculator") { ReferenceAstronomyTools(uiState) }
        if (referenceTab == 2) fullWidthItem("unit_converter") { ReferenceConverter() }
        if (referenceTab == 4) fullWidthItem("radix_converter") { ReferenceRadixConverter() }
        if (referenceTab == 5) fullWidthItem("equations") { com.example.ui.components.EquationTools() }
        // 1. Expression & Result Display Screen (tap result to copy)
        if (referenceTab == 0) focusableMainPanelItem("calc_controls", focused = !wideHistory) {
          val compact = LocalCompactInstrument.current
          Column(verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 12.dp)) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.8.dp,
                        brush = displayBorder,
                        shape = MaterialTheme.shapes.large
                    )
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (compact) 10.dp else 18.dp, vertical = if (compact) 6.dp else 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = buildString {
                                append(if (uiState.isRadiansMode) "Ángulo: RAD" else "Ángulo: DEG")
                                if (isInv) append(" • INV activo")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Ans = ${uiState.lastAnswer}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (editing && onExpressionChanged != null) {
                        androidx.compose.material3.OutlinedTextField(value = editor,
                            onValueChange = { updateEditor(it) }, label = { Text("Expresión") },
                            modifier = Modifier.fillMaxWidth().testTag("calc_expression_editor"))
                    } else Text(
                        text = uiState.expression.ifEmpty { "0" },
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calc_expression_display")
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    CosmicExtrudedNumber(
                        value = uiState.liveResultPreview,
                        confirmation = resultConfirmation,
                        onCopy = { copyResultToClipboard() }
                    )
                }
            }
            val secondaryControls: @Composable () -> Unit = {
            // 2. DEG/RAD, INV, Ans & Copy Quick Action Strip
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = uiState.isRadiansMode,
                    onClick = {
                        if (hapticsEnabled) performCalculatorHaptic(context, haptic, tactileProfile, CalculatorKeyKind.OPERATOR)
                        onToggleRadiansMode()
                    },
                    label = {
                        Text(
                            text = if (uiState.isRadiansMode) "RAD" else "DEG",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    modifier = Modifier.testTag("calc_deg_rad_chip")
                )
                FilterChip(
                    selected = isInv,
                    onClick = {
                        if (hapticsEnabled) performCalculatorHaptic(context, haptic, tactileProfile, CalculatorKeyKind.OPERATOR)
                        onToggleInverseTrigMode()
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.calc_inv_label),
                            fontWeight = FontWeight.Bold
                        )
                    },
                    modifier = Modifier.testTag("calc_inv_chip")
                )
                AssistChip(
                    onClick = {
                        if (hapticsEnabled) performCalculatorHaptic(context, haptic, tactileProfile, CalculatorKeyKind.OPERATOR)
                        if (editing && onExpressionChanged != null) {
                            uiState.lastAnswer.takeIf { it.isNotBlank() && it != "Error" }?.let(::inputToken)
                        } else onInsertLastAnswer()
                    },
                    label = { Text("Ans") },
                    modifier = Modifier.testTag("calc_ans_chip")
                )
                AssistChip(
                    onClick = { copyResultToClipboard() },
                    leadingIcon = {
                        Icon(
                            imageVector = if (copiedFeedback) {
                                Icons.Default.Check
                            } else {
                                SeleniaVectorIcons.ContentCopy
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            if (copiedFeedback) {
                                stringResource(R.string.calc_copied_label)
                            } else {
                                stringResource(R.string.calc_copy_label)
                            }
                        )
                    },
                    modifier = Modifier.testTag("calc_copy_chip")
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (onExpressionChanged != null) AssistChip(onClick = {
                    if (editing) editing = false else startEditing(uiState.expression)
                }, label = { Text(if (editing) "Cerrar edición" else "Editar expresión") },
                    modifier = Modifier.testTag("calc_edit_expression"))
                AssistChip(onClick = { showMemory = !showMemory }, label = { Text("Memoria") })
                AssistChip(onClick = { showExperience = true }, label = { Text("Estilo y efectos") },
                    modifier = Modifier.testTag("calc_experience_settings"))
                if (showMemory) {
                    AssistChip(onClick = { changeMemory(null) }, label = { Text("MC") })
                    AssistChip(onClick = {
                        val token = "(" + com.example.domain.ScientificCalculatorEngine.formatNumber(memory) + ")"
                        inputToken(token)
                    }, label = { Text("MR") })
                    AssistChip(enabled = evaluated?.let { (memory + it).isFinite() } == true,
                        onClick = { evaluated?.let { changeMemory(it) } }, label = { Text("M+") })
                    AssistChip(enabled = evaluated?.let { (memory - it).isFinite() } == true,
                        onClick = { evaluated?.let { changeMemory(-it) } }, label = { Text("M−") })
                }
            }
            if (showMemory) Text("M = " + com.example.domain.ScientificCalculatorEngine.formatNumber(memory),
                style = MaterialTheme.typography.labelMedium)
            }
            val scientificKeys: @Composable () -> Unit = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
                ) {
                    val sinLabel = if (isInv) "sin⁻¹" else "sin("
                    val sinToken = if (isInv) "asin(" else "sin("
                    CalcKeyButton(sinLabel, Modifier.weight(1f), isScientific = true, tag = "key_sin") {
                        inputToken(sinToken)
                    }

                    val cosLabel = if (isInv) "cos⁻¹" else "cos("
                    val cosToken = if (isInv) "acos(" else "cos("
                    CalcKeyButton(cosLabel, Modifier.weight(1f), isScientific = true, tag = "key_cos") {
                        inputToken(cosToken)
                    }

                    val tanLabel = if (isInv) "tan⁻¹" else "tan("
                    val tanToken = if (isInv) "atan(" else "tan("
                    CalcKeyButton(tanLabel, Modifier.weight(1f), isScientific = true, tag = "key_tan") {
                        inputToken(tanToken)
                    }

                    CalcKeyButton("√(", Modifier.weight(1f), isScientific = true, tag = "key_sqrt") {
                        inputToken("√(")
                    }
                    CalcKeyButton("^", Modifier.weight(1f), isScientific = true, tag = "key_pow") {
                        inputToken("^")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
                ) {
                    CalcKeyButton("(", Modifier.weight(1f), isScientific = true, tag = "key_open_paren") {
                        inputToken("(")
                    }
                    CalcKeyButton(")", Modifier.weight(1f), isScientific = true, tag = "key_close_paren") {
                        inputToken(")")
                    }

                    val constLabel = if (isInv) "e" else "π"
                    CalcKeyButton(constLabel, Modifier.weight(1f), isScientific = true, tag = "key_pi") {
                        inputToken(constLabel)
                    }

                    val logLabel = if (isInv) "log(" else "ln("
                    CalcKeyButton(logLabel, Modifier.weight(1f), isScientific = true, tag = "key_ln") {
                        inputToken(logLabel)
                    }

                    val postfixLabel = if (isInv) "x!" else "%"
                    val postfixToken = if (isInv) "!" else "%"
                    CalcKeyButton(postfixLabel, Modifier.weight(1f), isScientific = true, tag = "key_percent") {
                        inputToken(postfixToken)
                    }
                }

            }
            val numericKeys: @Composable () -> Unit = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
                ) {
                    CalcKeyButton("AC", Modifier.weight(1f), isDanger = true, tag = "key_clear") {
                        editor = TextFieldValue("")
                        onClear()
                    }
                    PremiumCalculatorKey(
                        kind = CalculatorKeyKind.BACKSPACE,
                        modifier = Modifier.weight(1f),
                        tag = "key_backspace",
                        spokenLabel = stringResource(R.string.calc_backspace_desc),
                        onClick = ::deleteToken
                    ) { color ->
                        Icon(
                            imageVector = SeleniaVectorIcons.Backspace,
                            contentDescription = null,
                            tint = color
                        )
                    }
                    CalcKeyButton("÷", Modifier.weight(1f), isOperator = true, tag = "key_divide") {
                        inputToken("÷")
                    }
                    CalcKeyButton("×", Modifier.weight(1f), isOperator = true, tag = "key_multiply") {
                        inputToken("×")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
                ) {
                    CalcKeyButton("7", Modifier.weight(1f), tag = "key_7") { inputToken("7") }
                    CalcKeyButton("8", Modifier.weight(1f), tag = "key_8") { inputToken("8") }
                    CalcKeyButton("9", Modifier.weight(1f), tag = "key_9") { inputToken("9") }
                    CalcKeyButton("−", Modifier.weight(1f), isOperator = true, tag = "key_minus") {
                        inputToken("-")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
                ) {
                    CalcKeyButton("4", Modifier.weight(1f), tag = "key_4") { inputToken("4") }
                    CalcKeyButton("5", Modifier.weight(1f), tag = "key_5") { inputToken("5") }
                    CalcKeyButton("6", Modifier.weight(1f), tag = "key_6") { inputToken("6") }
                    CalcKeyButton("+", Modifier.weight(1f), isOperator = true, tag = "key_plus") {
                        inputToken("+")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
                ) {
                    CalcKeyButton("1", Modifier.weight(1f), tag = "key_1") { inputToken("1") }
                    CalcKeyButton("2", Modifier.weight(1f), tag = "key_2") { inputToken("2") }
                    CalcKeyButton("3", Modifier.weight(1f), tag = "key_3") { inputToken("3") }
                    CalcKeyButton("=", Modifier.weight(1f), isPrimaryEqual = true, tag = "key_equals") {
                        if (uiState.expression.isNotBlank()) resultConfirmation++
                        onEvaluate(null)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
                ) {
                    CalcKeyButton("0", Modifier.weight(2f), tag = "key_0") { inputToken("0") }
                    CalcKeyButton(".", Modifier.weight(1f), tag = "key_decimal") { inputToken(".") }
                    CalcKeyButton("00", Modifier.weight(1f), tag = "key_double_zero") { inputToken("00") }
                }
            }
            if (!compact) secondaryControls()
            // 3. Scientific & Standard Keypad (3D Tactile Keycaps, INV-aware)
            Column(modifier = Modifier.testTag("calc_keypad_panel"), verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)) {
                if (!compact) scientificKeys()
                numericKeys()
                if (compact) scientificKeys()
            }
            if (compact) secondaryControls()
          }
        }

        // 4. Calculation History Tape
        if (referenceTab == 3 || (referenceTab == 0 && wideHistory)) focusableSidePanelItem("calc_history", focused = referenceTab == 3) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CosmicReferenceCard(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth().testTag("calc_history_panel")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = SeleniaVectorIcons.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.calc_history_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (uiState.calculationHistory.isNotEmpty()) {
                            TextButton(
                                onClick = onClearHistory,
                                modifier = Modifier.testTag("clear_calc_history_button")
                            ) {
                                Text(stringResource(R.string.calc_clear_history))
                            }
                        }
                    }

                    if (referenceTab == 3 && uiState.calculationHistory.isNotEmpty()) {
                        androidx.compose.material3.OutlinedTextField(
                            value = historyQuery, onValueChange = { historyQuery = it.take(256) },
                            label = { Text("Buscar expresión o resultado") },
                            singleLine = true, modifier = Modifier.fillMaxWidth().testTag("calc_history_search")
                        )
                        Text("${historyMatches.size} de ${uiState.calculationHistory.size} operaciones",
                            style = MaterialTheme.typography.labelSmall)
                    }
                    if (uiState.calculationHistory.isEmpty()) {
                        Text(
                            text = stringResource(R.string.calc_history_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (referenceTab == 3 && historyMatches.isEmpty()) {
                        Text("No hay coincidencias", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        val records = if (referenceTab == 3) historyMatches else uiState.calculationHistory.take(6)
                        records.forEach { item ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.Button) { editing = false; onUseHistoryItem(item); referenceTab = 0 }
                                    .testTag("history_item_${item.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        item.badgeLabel?.let { badge ->
                                            Text(
                                                text = badge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        Text(
                                            text = item.expression,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "= ${item.result}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (referenceTab == 3) {
                                            TextButton(onClick = {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                clipboard?.setPrimaryClip(ClipData.newPlainText("TodUno Resultado", item.result))
                                            }, modifier = Modifier.testTag("history_copy_${item.id}")) { Text("Copiar") }
                                            if (onExpressionChanged != null) TextButton(onClick = {
                                                startEditing(item.expression)
                                                referenceTab = 0
                                            }, modifier = Modifier.testTag("history_edit_${item.id}")) { Text("Editar") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
          }
        }
    }
}

@Composable
private fun CalcKeyButton(
    label: String,
    modifier: Modifier = Modifier,
    isOperator: Boolean = false,
    isScientific: Boolean = false,
    isDanger: Boolean = false,
    isPrimaryEqual: Boolean = false,
    tag: String,
    onClick: () -> Unit
) {
    val kind = when {
        isPrimaryEqual -> CalculatorKeyKind.EQUAL
        isDanger -> CalculatorKeyKind.DANGER
        isOperator -> CalculatorKeyKind.OPERATOR
        isScientific -> CalculatorKeyKind.SCIENTIFIC
        else -> CalculatorKeyKind.NUMERIC
    }
    PremiumCalculatorKey(
        kind = kind,
        modifier = modifier,
        tag = tag,
        spokenLabel = calculatorSpokenLabel(label),
        onClick = onClick
    ) { color ->
        Text(
            text = label,
            modifier = Modifier.clearAndSetSemantics {},
            style = if (isScientific) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}


@Composable
private fun calculatorSpokenLabel(label: String): String {
    val resource = when (label) {
        "sin(" -> R.string.calc_a11y_sin
        "sin⁻¹" -> R.string.calc_a11y_asin
        "cos(" -> R.string.calc_a11y_cos
        "cos⁻¹" -> R.string.calc_a11y_acos
        "tan(" -> R.string.calc_a11y_tan
        "tan⁻¹" -> R.string.calc_a11y_atan
        "√(" -> R.string.calc_a11y_sqrt
        "^" -> R.string.calc_a11y_power
        "(" -> R.string.calc_a11y_open
        ")" -> R.string.calc_a11y_close
        "π" -> R.string.calc_a11y_pi
        "e" -> R.string.calc_a11y_e
        "log(" -> R.string.calc_a11y_log
        "ln(" -> R.string.calc_a11y_ln
        "x!" -> R.string.calc_a11y_factorial
        "%" -> R.string.calc_a11y_percent
        "AC" -> R.string.calc_a11y_clear
        "÷" -> R.string.calc_a11y_divide
        "×" -> R.string.calc_a11y_multiply
        "−" -> R.string.calc_a11y_minus
        "+" -> R.string.calc_a11y_plus
        "=" -> R.string.calc_a11y_equals
        "." -> R.string.calc_a11y_decimal
        else -> return label
    }
    return stringResource(resource)
}
