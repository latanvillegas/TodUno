package com.example.ui.screens

import android.content.Context
import android.content.SharedPreferences

/** Device-local display preference, shared by the world and astronomy clock pages. */
internal object ClockDialVisibilityStore {
    private const val FILE = "toduno_clock_ui"
    private const val KEY = "show_analog"
    fun preferences(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun read(preferences: SharedPreferences): Boolean = preferences.getBoolean(KEY, true)

    fun save(preferences: SharedPreferences, visible: Boolean) {
        preferences.edit().putBoolean(KEY, visible).apply()
    }
}
