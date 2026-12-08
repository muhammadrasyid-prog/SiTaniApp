package com.example.sitani.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitani.ui.theme.SurfaceWhite
import com.example.sitani.ui.theme.TextPrimary
import com.example.sitani.ui.theme.TextSecondary

data class UsageMeta(
    val name: String,
    val count: Int,
    val lastUsed: Long
)

fun computeAutocompleteSuggestions(
    historyEntries: List<Pair<String, Long>>,
    defaultFallbackOptions: List<String>,
    query: String
): List<String> {
    val metaMap = mutableMapOf<String, UsageMeta>()

    historyEntries.forEach { (rawName, time) ->
        val trimmed = rawName.trim()
        if (trimmed.isNotBlank()) {
            val key = trimmed.lowercase()
            val existing = metaMap[key]
            if (existing == null) {
                metaMap[key] = UsageMeta(name = trimmed, count = 1, lastUsed = time)
            } else {
                metaMap[key] = UsageMeta(
                    name = if (time >= existing.lastUsed) trimmed else existing.name,
                    count = existing.count + 1,
                    lastUsed = maxOf(existing.lastUsed, time)
                )
            }
        }
    }

    val allMetas = if (metaMap.isNotEmpty()) {
        metaMap.values.toList()
    } else {
        defaultFallbackOptions.mapIndexed { index, name ->
            UsageMeta(
                name = name,
                count = defaultFallbackOptions.size - index,
                lastUsed = (defaultFallbackOptions.size - index).toLong()
            )
        }
    }

    val trimmedQuery = query.trim()
    val matches = if (trimmedQuery.isBlank()) {
        allMetas
    } else {
        allMetas.filter { it.name.contains(trimmedQuery, ignoreCase = true) }
    }

    if (matches.isEmpty()) {
        return emptyList()
    }

    // Top 4 by frequency
    val top4ByCount = matches
        .sortedWith(
            compareByDescending<UsageMeta> { it.count }
                .thenByDescending { it.lastUsed }
                .thenBy { it.name.lowercase() }
        )
        .take(4)

    val top4Keys = top4ByCount.map { it.name.lowercase() }.toSet()

    // 1 Terbaru that is NOT in top4
    val terbaruNot = matches
        .filter { it.name.lowercase() !in top4Keys }
        .maxByOrNull { it.lastUsed }

    val result = mutableListOf<String>()
    result.addAll(top4ByCount.map { it.name })
    if (terbaruNot != null && result.size < 5) {
        result.add(terbaruNot.name)
    }

    return result
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutocompleteFormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    historyEntries: List<Pair<String, Long>>,
    defaultFallbackOptions: List<String>,
    modifier: Modifier = Modifier,
    placeholder: String = "Ketik atau pilih...",
    isRequired: Boolean = false,
    errorText: String? = null,
    onOptionSelected: (String) -> Unit = {}
) {
    var expanded by remember { mutableStateOf(false) }

    val suggestions = remember(historyEntries, defaultFallbackOptions, value) {
        computeAutocompleteSuggestions(historyEntries, defaultFallbackOptions, value)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            modifier = Modifier.fillMaxWidth()
        ) {
            FormField(
                label = label,
                value = value,
                onValueChange = {
                    onValueChange(it)
                    expanded = true
                },
                placeholder = placeholder,
                isRequired = isRequired,
                errorText = errorText,
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor()
            )

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceWhite)
            ) {
                if (suggestions.isEmpty()) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Tidak ada hasil yang cocok",
                                color = TextSecondary,
                                fontSize = 14.sp
                            )
                        },
                        onClick = {},
                        enabled = false
                    )
                } else {
                    suggestions.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = option,
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            onClick = {
                                onValueChange(option)
                                onOptionSelected(option)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}
