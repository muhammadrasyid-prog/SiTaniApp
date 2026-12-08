package com.example.sitani.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitani.ui.theme.BorderChart
import com.example.sitani.ui.theme.BrandPrimary
import com.example.sitani.ui.theme.DangerStrong
import com.example.sitani.ui.theme.SurfaceWhite
import com.example.sitani.ui.theme.TextPlaceholder
import com.example.sitani.ui.theme.TextPrimary
import com.example.sitani.ui.theme.TextSecondary

class DecimalVolumeVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val rawText = text.text
        if (rawText.isBlank()) {
            return TransformedText(text, OffsetMapping.Identity)
        }

        val hasComma = rawText.contains(',')
        val parts = rawText.split(',')
        val intPart = parts[0].filter { it.isDigit() }
        val decPart = parts.getOrNull(1)?.filter { it.isDigit() } ?: ""

        val formattedInt = StringBuilder()
        val n = intPart.length

        for (i in 0 until n) {
            formattedInt.append(intPart[i])
            if ((n - 1 - i) > 0 && (n - 1 - i) % 3 == 0) {
                formattedInt.append('.')
            }
        }

        val formattedString = if (hasComma) {
            "${formattedInt.toString()},$decPart"
        } else {
            formattedInt.toString()
        }

        val offsetTranslator = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (offset <= 0) return 0
                val clampedOffset = offset.coerceAtMost(rawText.length)

                if (clampedOffset <= n) {
                    var dots = 0
                    for (i in 0 until clampedOffset) {
                        if ((n - 1 - i) > 0 && (n - 1 - i) % 3 == 0 && i < clampedOffset - 1) {
                            dots++
                        }
                    }
                    return (clampedOffset + dots).coerceAtMost(formattedString.length)
                } else {
                    var dotsInInt = 0
                    for (i in 0 until n) {
                        if ((n - 1 - i) > 0 && (n - 1 - i) % 3 == 0 && i < n - 1) {
                            dotsInInt++
                        }
                    }
                    val extra = clampedOffset - n
                    return (n + dotsInInt + extra).coerceAtMost(formattedString.length)
                }
            }

            override fun transformedToOriginal(offset: Int): Int {
                if (offset <= 0) return 0
                val clampedOffset = offset.coerceAtMost(formattedString.length)
                var nonDotCount = 0
                for (i in 0 until clampedOffset) {
                    if (formattedString[i] != '.') {
                        nonDotCount++
                    }
                }
                return nonDotCount.coerceAtMost(rawText.length)
            }
        }

        return TransformedText(AnnotatedString(formattedString), offsetTranslator)
    }
}

@Composable
fun VolumeField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    unitSuffix: String = "",
    placeholder: String = "cth. 12,5",
    isRequired: Boolean = false,
    isError: Boolean = false,
    errorText: String? = null
) {
    val rawValue = remember(value) {
        val sb = StringBuilder()
        var hasDecimal = false
        for (char in value) {
            if (char.isDigit()) {
                sb.append(char)
            } else if ((char == ',' || char == '.') && !hasDecimal) {
                sb.append(',')
                hasDecimal = true
            }
        }
        sb.toString()
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            if (isRequired) {
                Text(
                    text = "*",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = DangerStrong
                )
            }
        }

        OutlinedTextField(
            value = rawValue,
            onValueChange = { input ->
                val sb = StringBuilder()
                var hasDecimal = false
                for (char in input) {
                    if (char.isDigit()) {
                        sb.append(char)
                    } else if ((char == ',' || char == '.') && !hasDecimal) {
                        sb.append(',')
                        hasDecimal = true
                    }
                }
                onValueChange(sb.toString())
            },
            placeholder = {
                if (placeholder.isNotBlank()) {
                    Text(placeholder, color = TextPlaceholder, fontSize = 14.sp)
                }
            },
            suffix = {
                if (unitSuffix.isNotBlank()) {
                    Text(unitSuffix, fontWeight = FontWeight.SemiBold, color = TextSecondary, fontSize = 14.sp)
                }
            },
            singleLine = true,
            visualTransformation = DecimalVolumeVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = isError || errorText != null,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BrandPrimary,
                unfocusedBorderColor = BorderChart,
                errorBorderColor = DangerStrong,
                focusedContainerColor = SurfaceWhite,
                unfocusedContainerColor = SurfaceWhite,
                errorContainerColor = SurfaceWhite
            ),
            modifier = Modifier.fillMaxWidth()
        )

        if (errorText != null) {
            Text(
                text = errorText,
                color = DangerStrong,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}
