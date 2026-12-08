package com.example.sitani.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.util.Locale

/**
 * Formats financial numbers smartly according to Indonesian financial conventions:
 * - >= 1 Triliun (1.000.000.000.000) -> e.g. "1 T", "1,5 T"
 * - >= 1 Miliar (1.000.000.000)      -> e.g. "1 M", "1,25 M"
 * - >= 100 Juta (100.000.000)        -> e.g. "100 jt", "150 jt"
 * - Otherwise                        -> Full formatted string e.g. "1.250.000"
 */
fun formatCompactMoney(amount: Long): String {
    val absAmount = kotlin.math.abs(amount)
    return when {
        absAmount >= 1_000_000_000_000L -> {
            val value = absAmount / 1_000_000_000_000.0
            val formatted = String.format(Locale.forLanguageTag("id-ID"), "%.2f", value)
                .replace('.', ',')
                .trimEnd('0')
                .trimEnd(',')
            val prefix = if (amount < 0) "-" else ""
            "${prefix}${formatted} T"
        }
        absAmount >= 1_000_000_000L -> {
            val value = absAmount / 1_000_000_000.0
            val formatted = String.format(Locale.forLanguageTag("id-ID"), "%.2f", value)
                .replace('.', ',')
                .trimEnd('0')
                .trimEnd(',')
            val prefix = if (amount < 0) "-" else ""
            "${prefix}${formatted} M"
        }
        absAmount >= 100_000_000L -> {
            val value = absAmount / 1_000_000.0
            val formatted = String.format(Locale.forLanguageTag("id-ID"), "%.1f", value)
                .replace('.', ',')
                .trimEnd('0')
                .trimEnd(',')
            val prefix = if (amount < 0) "-" else ""
            "${prefix}${formatted} jt"
        }
        else -> {
            val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"))
            formatter.format(amount)
        }
    }
}

/**
 * Standard Indonesian Full Money Format (e.g. "1.250.000")
 */
fun formatFullMoney(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"))
    return formatter.format(amount)
}

/**
 * Responsive Typography component for Money text.
 * Automatically reduces font size if the text length is long to avoid UI clipping/overflow.
 */
@Composable
fun ResponsiveMoneyText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    maxFontSize: TextUnit = 26.sp,
    minFontSize: TextUnit = 16.sp,
    letterSpacing: TextUnit = TextUnit.Unspecified
) {
    val fontSize = rememberResponsiveFontSize(text, maxFontSize, minFontSize)
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        letterSpacing = letterSpacing,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

private fun rememberResponsiveFontSize(
    text: String,
    maxFontSize: TextUnit,
    minFontSize: TextUnit
): TextUnit {
    val len = text.length
    return when {
        len > 18 -> minFontSize
        len > 14 -> (maxFontSize.value * 0.70f).sp
        len > 10 -> (maxFontSize.value * 0.85f).sp
        else -> maxFontSize
    }
}
