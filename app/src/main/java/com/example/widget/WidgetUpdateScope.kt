package com.example.widget

/** Limit requested widget IDs to instances registered for the exact provider. */
internal fun ownedWidgetIds(requested: IntArray, registered: IntArray): IntArray {
    if (requested.isEmpty() || registered.isEmpty()) return intArrayOf()
    val allowed = registered.toHashSet()
    return requested.asSequence().filter { it in allowed }.distinct().toList().toIntArray()
}
