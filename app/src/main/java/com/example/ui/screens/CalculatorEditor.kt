package com.example.ui.screens

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.domain.CalculationRecord
import com.example.domain.ScientificCalculatorEngine

internal fun insertCalculatorToken(value: TextFieldValue, token: String): TextFieldValue {
    val start = value.selection.min
    val end = value.selection.max
    if (value.text.length - (end - start) + token.length > ScientificCalculatorEngine.MAX_EXPRESSION_LENGTH)
        return value
    val next = value.text.replaceRange(start, end, token)
    return TextFieldValue(next, TextRange(start + token.length))
}

internal fun deleteCalculatorToken(value: TextFieldValue): TextFieldValue {
    val start = value.selection.min
    val end = value.selection.max
    if (start != end) return TextFieldValue(value.text.removeRange(start, end), TextRange(start))
    if (start == 0) return value
    val prefix = ScientificCalculatorEngine.smartBackspace(value.text.substring(0, start))
    return TextFieldValue(prefix + value.text.substring(start), TextRange(prefix.length))
}

internal fun filterCalculatorHistory(records: List<CalculationRecord>, query: String): List<CalculationRecord> {
    val search = query.trim()
    if (search.isEmpty()) return records
    return records.filter {
        it.expression.contains(search, ignoreCase = true) ||
            it.result.contains(search, ignoreCase = true) ||
            it.badgeLabel?.contains(search, ignoreCase = true) == true
    }
}
