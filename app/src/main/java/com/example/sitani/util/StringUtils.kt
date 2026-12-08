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

private val monthNamesUpper = listOf(
    "JANUARI", "FEBRUARI", "MARET", "APRIL", "MEI", "JUNI",
    "JULI", "AGUSTUS", "SEPTEMBER", "OKTOBER", "NOVEMBER", "DESEMBER"
)

private val monthNamesShortId = listOf(
    "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
    "Jul", "Agt", "Sep", "Okt", "Nov", "Des"
)

fun parseIndonesianNumber(input: String): Double {
    if (input.isBlank()) return 0.0
    val cleaned = input.trim().replace(".", "").replace(",", ".")
    return cleaned.toDoubleOrNull() ?: 0.0
}

fun formatMonthGroupHeader(dateStr: String): String {
    return try {
        val parts = dateStr.split("-")
        if (parts.size >= 2) {
            val year = parts[0]
            val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
            "${monthNamesUpper.getOrElse(monthIdx) { "" }} $year"
        } else {
            dateStr.uppercase()
        }
    } catch (_: Exception) {
        dateStr.uppercase()
    }
}

fun formatDateToDisplayShort(dateStr: String, padDay: Boolean = false): String {
    return try {
        val parts = dateStr.split("-")
        if (parts.size >= 3) {
            val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
            val day = if (padDay) parts[2].padStart(2, '0') else (parts[2].toIntOrNull() ?: parts[2]).toString()
            val monthStr = monthNamesShortId.getOrElse(monthIdx) { parts[1] }
            "$day $monthStr"
        } else {
            dateStr
        }
    } catch (_: Exception) {
        dateStr
    }
}
