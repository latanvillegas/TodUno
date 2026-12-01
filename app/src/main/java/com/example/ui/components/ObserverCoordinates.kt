package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.staticCompositionLocalOf

/** Shared manual observer coordinates, scoped to the running app; no GPS, network or database. */
internal class ObserverCoordinates(val latitude: MutableState<String>, val longitude: MutableState<String>)
internal val LocalObserverCoordinates = staticCompositionLocalOf<ObserverCoordinates?> { null }

@Composable
internal fun rememberObserverCoordinates(): ObserverCoordinates {
    val latitude = rememberSaveable { mutableStateOf("") }
    val longitude = rememberSaveable { mutableStateOf("") }
    return remember(latitude, longitude) { ObserverCoordinates(latitude, longitude) }
}
