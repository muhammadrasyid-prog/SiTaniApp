package com.example.sitani.ui.components

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitani.ui.theme.BorderDefault
import com.example.sitani.ui.theme.BrandPrimary
import com.example.sitani.ui.theme.SurfaceWhite
import com.example.sitani.ui.theme.TextSecondary
import java.time.LocalDate
import java.util.Calendar
import java.util.Locale

enum class PeriodMode { MONTH, YEAR, ALL, CUSTOM }

private val monthNames = listOf(
    "Januari", "Februari", "Maret", "April", "Mei", "Juni",
    "Juli", "Agustus", "September", "Oktober", "November", "Desember"
)

fun periodLabel(mode: PeriodMode, calendar: Calendar): String = when (mode) {
    PeriodMode.ALL -> "Semua periode"
    PeriodMode.YEAR -> "${calendar.get(Calendar.YEAR)}"
    PeriodMode.MONTH -> {
        val m = calendar.get(Calendar.MONTH)
        "${monthNames.getOrElse(m) { "" }} ${calendar.get(Calendar.YEAR)}"
    }
    PeriodMode.CUSTOM -> runCatching {
        LocalDate.of(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.DAY_OF_MONTH)
        ).format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", Locale("id", "ID")))
    }.getOrDefault("")
}

fun matchesPeriod(tanggal: String, mode: PeriodMode, calendar: Calendar): Boolean {
    val parts = tanggal.split("-")
    if (parts.size < 2) return true
    val itemYear = parts[0].toIntOrNull() ?: return true
    val itemMonth = parts[1].toIntOrNull()?.minus(1) ?: return true
    val selYear = calendar.get(Calendar.YEAR)
    val selMonth = calendar.get(Calendar.MONTH)
    return when (mode) {
        PeriodMode.ALL -> true
        PeriodMode.YEAR -> itemYear == selYear
        PeriodMode.MONTH -> itemYear == selYear && itemMonth == selMonth
        PeriodMode.CUSTOM -> {
            val itemDay = parts.getOrNull(2)?.toIntOrNull() ?: return true
            itemYear == selYear && itemMonth == selMonth && itemDay == calendar.get(Calendar.DAY_OF_MONTH)
        }
    }
}

@Composable
fun PeriodFilter(
    mode: PeriodMode,
    selectedCalendar: Calendar,
    onModeChange: (PeriodMode) -> Unit,
    onCalendarChange: (Calendar) -> Unit,
    modifier: Modifier = Modifier,
    showAll: Boolean = true,
    showCustom: Boolean = true
) {
    val context = LocalContext.current
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = BrandPrimary,
        selectedLabelColor = androidx.compose.ui.graphics.Color.White
    )

    Card(
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BorderDefault),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = mode == PeriodMode.MONTH,
                    onClick = { onModeChange(PeriodMode.MONTH) },
                    label = { Text("Bulan Ini", fontSize = 13.sp) },
                    colors = chipColors,
                    modifier = Modifier.height(48.dp)
                )
                FilterChip(
                    selected = mode == PeriodMode.YEAR,
                    onClick = { onModeChange(PeriodMode.YEAR) },
                    label = { Text("Tahun Ini", fontSize = 13.sp) },
                    colors = chipColors,
                    modifier = Modifier.height(48.dp)
                )
                if (showAll) {
                    FilterChip(
                        selected = mode == PeriodMode.ALL,
                        onClick = { onModeChange(PeriodMode.ALL) },
                        label = { Text("Semua", fontSize = 13.sp) },
                        colors = chipColors,
                        modifier = Modifier.height(48.dp)
                    )
                }
                if (showCustom) {
                    FilterChip(
                        selected = mode == PeriodMode.CUSTOM,
                        onClick = { onModeChange(PeriodMode.CUSTOM) },
                        label = { Text("Pilih Tanggal", fontSize = 13.sp) },
                        colors = chipColors,
                        modifier = Modifier.height(48.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (mode == PeriodMode.ALL) {
                    Text(
                        periodLabel(mode, selectedCalendar),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            val cal = selectedCalendar.clone() as Calendar
                            when (mode) {
                                PeriodMode.MONTH -> cal.add(Calendar.MONTH, -1)
                                PeriodMode.YEAR -> cal.add(Calendar.YEAR, -1)
                                else -> {}
                            }
                            onCalendarChange(cal)
                        }) {
                            Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Periode sebelumnya")
                        }
                        Text(
                            periodLabel(mode, selectedCalendar),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        IconButton(onClick = {
                            val cal = selectedCalendar.clone() as Calendar
                            when (mode) {
                                PeriodMode.MONTH -> cal.add(Calendar.MONTH, 1)
                                PeriodMode.YEAR -> cal.add(Calendar.YEAR, 1)
                                else -> {}
                            }
                            onCalendarChange(cal)
                        }) {
                            Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Periode berikutnya")
                        }
                    }
                }

                if (mode == PeriodMode.CUSTOM) {
                    TextButton(
                        onClick = {
                            DatePickerDialog(
                                context,
                                { _, year, month, dayOfMonth ->
                                    val cal = selectedCalendar.clone() as Calendar
                                    cal.set(year, month, dayOfMonth)
                                    onCalendarChange(cal)
                                },
                                selectedCalendar.get(Calendar.YEAR),
                                selectedCalendar.get(Calendar.MONTH),
                                selectedCalendar.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = BrandPrimary)
                    ) {
                        Icon(
                            Icons.Default.DateRange,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("Ubah", fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun PeriodSummary(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(label, fontSize = 12.sp, color = TextSecondary)
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}
