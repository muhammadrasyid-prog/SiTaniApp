package com.example.sitani.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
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
import com.example.sitani.ui.theme.*

class ThousandsSeparatorVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val rawText = text.text.filter { it.isDigit() }
        if (rawText.isBlank()) {
            return TransformedText(text, OffsetMapping.Identity)
        }

        val formatted = StringBuilder()
        val n = rawText.length

        for (i in 0 until n) {
            formatted.append(rawText[i])
            if ((n - 1 - i) > 0 && (n - 1 - i) % 3 == 0) {
                formatted.append('.')
            }
        }

        val formattedString = formatted.toString()

        val offsetTranslator = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (offset <= 0) return 0
                val clampedOffset = offset.coerceAtMost(n)
                var dots = 0
                for (i in 0 until clampedOffset) {
                    if ((n - 1 - i) > 0 && (n - 1 - i) % 3 == 0 && i < clampedOffset - 1) {
                        dots++
                    }
                }
                return (clampedOffset + dots).coerceAtMost(formattedString.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                if (offset <= 0) return 0
                var digits = 0
                var pos = 0
                while (pos < offset && pos < formattedString.length) {
                    if (formattedString[pos] != '.') {
                        digits++
                    }
                    pos++
                }
                return digits.coerceAtMost(n)
            }
        }

        return TransformedText(AnnotatedString(formattedString), offsetTranslator)
    }
}

@Composable
fun MoneyField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "cth. 5.000",
    isRequired: Boolean = false,
    isError: Boolean = false,
    errorText: String? = null
) {
    val rawValue = remember(value) { value.filter { it.isDigit() } }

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
                val digitsOnly = input.filter { it.isDigit() }.take(14)
                onValueChange(digitsOnly)
            },
            placeholder = {
                if (placeholder.isNotBlank()) {
                    Text(placeholder, color = TextPlaceholder, fontSize = 14.sp)
                }
            },
            prefix = {
                Text("Rp", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 14.sp)
            },
            singleLine = true,
            visualTransformation = ThousandsSeparatorVisualTransformation(),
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
