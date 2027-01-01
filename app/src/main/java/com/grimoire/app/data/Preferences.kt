package com.grimoire.app.data

import android.content.SharedPreferences

/** Reads restored numeric settings even when a backup encoded a float as an integer. */
fun SharedPreferences.getFloatCompatible(key: String, defaultValue: Float): Float {
    return when (val value = all[key]) {
        is Float -> value
        is Number -> value.toFloat().also { edit().putFloat(key, it).apply() }
        else -> defaultValue
    }
}
