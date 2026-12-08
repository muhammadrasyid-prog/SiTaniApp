package com.example.sitani.util

import java.util.Locale

/**
 * Normalizes user text input so that different capitalizations (e.g. "Padi", "PADI", "PAdi", "padi")
 * are standardized to proper Title Case ("Padi").
 */
fun String.normalizeInput(): String {
    val trimmed = this.trim()
    if (trimmed.isEmpty()) return ""
    return trimmed.split(Regex("\\s+")).joinToString(" ") { word ->
        when (val lower = word.lowercase(Locale.getDefault())) {
            "npk" -> "NPK"
            "sp-36" -> "SP-36"
            "sp36" -> "SP-36"
            "kg" -> "kg"
            else -> {
                lower.replaceFirstChar { char ->
                    if (char.isLowerCase()) char.titlecase(Locale.getDefault()) else char.toString()
                }
            }
        }
    }
}
