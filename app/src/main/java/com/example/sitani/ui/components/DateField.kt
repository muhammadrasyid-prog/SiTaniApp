package com.example.sitani.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitani.ui.theme.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SitaniDatePickerDialog(
    initialDateString: String,
    onDismiss: () -> Unit,
    onDateSelected: (String) -> Unit
) {
    val today = remember { LocalDate.now() }
    val todayUtcMillis = remember(today) {
        today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val initialMillis = remember(initialDateString, todayUtcMillis) {
        runCatching {
            LocalDate.parse(initialDateString).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }.getOrDefault(todayUtcMillis).coerceAtMost(todayUtcMillis)
    }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialMillis,
        yearRange = 2000..today.year,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis <= todayUtcMillis

            override fun isSelectableYear(year: Int): Boolean = year <= today.year
        }
    )

    val localeId = remember { Locale.forLanguageTag("id-ID") }
    val headlineText = remember(pickerState.selectedDateMillis, localeId) {
        pickerState.selectedDateMillis?.let { millis ->
            Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                .format(DateTimeFormatter.ofPattern("d MMM yyyy", localeId))
        } ?: "Pilih tanggal"
    }

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        onDateSelected(picked.toString())
                    }
                    onDismiss()
                }
            ) {
                Text("Pilih", color = BrandPrimary, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = TextSecondary)
            }
        },
        colors = DatePickerDefaults.colors(containerColor = SurfaceWhite)
    ) {
        DatePicker(
            state = pickerState,
            showModeToggle = false,
            title = {
                Text(
                    text = "Pilih tanggal",
                    fontSize = 14.sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                )
            },
            headline = {
                Text(
                    text = headlineText,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp)
                )
            },
            colors = DatePickerDefaults.colors(
                containerColor = SurfaceWhite,
                selectedDayContainerColor = BrandPrimary,
                selectedYearContainerColor = BrandPrimary,
                todayDateBorderColor = BrandPrimary,
                todayContentColor = BrandPrimary
            )
        )
    }
}

@Composable
fun DateField(
    label: String,
    dateString: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    isRequired: Boolean = false,
    isError: Boolean = false,
    errorText: String? = null
) {
    var showDialog by remember { mutableStateOf(false) }
    val localeId = remember { Locale.forLanguageTag("id-ID") }
    val formattedDisplay = remember(dateString, localeId) {
        runCatching {
            val parsed = LocalDate.parse(dateString)
            parsed.format(DateTimeFormatter.ofPattern("d MMM yyyy", localeId))
        }.getOrDefault(dateString)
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

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceWhite)
                .border(
                    width = 1.dp,
                    color = if (isError || errorText != null) DangerStrong else BorderChart,
                    shape = RoundedCornerShape(10.dp)
                )
                .clickable { showDialog = true }
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formattedDisplay.ifBlank { "Pilih tanggal" },
                    color = if (formattedDisplay.isNotBlank()) TextPrimary else TextPlaceholder,
                    fontSize = 14.sp
                )
                Icon(
                    imageVector = Icons.Default.DateRange,
                    contentDescription = "Pilih Tanggal",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (errorText != null) {
            Text(
                text = errorText,
                color = DangerStrong,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }

    if (showDialog) {
        SitaniDatePickerDialog(
            initialDateString = dateString,
            onDismiss = { showDialog = false },
            onDateSelected = onDateSelected
        )
    }
}
