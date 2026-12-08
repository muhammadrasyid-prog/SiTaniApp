package com.example.sitani.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitani.ui.theme.BrandPrimary
import com.example.sitani.ui.theme.SurfaceWhite
import com.example.sitani.ui.theme.TextSecondary
import java.time.LocalDate
import java.util.Calendar
import java.util.Locale

enum class PeriodMode { WEEK, MONTH, YEAR, ALL, CUSTOM }

private val shortMonthNames = listOf(
    "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
    "Jul", "Agt", "Sep", "Okt", "Nov", "Des"
)

fun periodLabel(
    mode: PeriodMode,
    calendar: Calendar,
    startDate: String? = null,
    endDate: String? = null
): String = when (mode) {
    PeriodMode.ALL -> "Semua"
    PeriodMode.YEAR -> "${calendar.get(Calendar.YEAR)}"
    PeriodMode.MONTH -> {
        val m = calendar.get(Calendar.MONTH)
        "${shortMonthNames.getOrElse(m) { "" }} ${calendar.get(Calendar.YEAR)}"
    }
    PeriodMode.WEEK -> {
        val cal = calendar.clone() as Calendar
        cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
        val startDay = cal.get(Calendar.DAY_OF_MONTH)
        val startMonth = shortMonthNames.getOrElse(cal.get(Calendar.MONTH)) { "" }
        cal.add(Calendar.DAY_OF_WEEK, 6)
        val endDay = cal.get(Calendar.DAY_OF_MONTH)
        val endMonth = shortMonthNames.getOrElse(cal.get(Calendar.MONTH)) { "" }
        if (startMonth == endMonth) "$startDay-$endDay $startMonth" else "$startDay $startMonth - $endDay $endMonth"
    }
    PeriodMode.CUSTOM -> {
        if (!startDate.isNullOrBlank() && !endDate.isNullOrBlank()) {
            runCatching {
                val sDate = LocalDate.parse(startDate)
                val eDate = LocalDate.parse(endDate)

                val sFmt = if (sDate.year != eDate.year) {
                    sDate.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID")))
                } else {
                    sDate.format(java.time.format.DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("id-ID")))
                }
                val eFmt = eDate.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID")))

                "$sFmt - $eFmt"
            }.getOrDefault("$startDate - $endDate")
        } else {
            "Rentang kustom"
        }
    }
}

fun matchesPeriod(
    tanggal: String,
    mode: PeriodMode,
    calendar: Calendar,
    startDate: String? = null,
    endDate: String? = null
): Boolean {
    val parts = tanggal.split("-")
    if (parts.size < 2) return true
    val itemYear = parts[0].toIntOrNull() ?: return true
    val itemMonth = parts[1].toIntOrNull()?.minus(1) ?: return true
    val itemDay = parts.getOrNull(2)?.toIntOrNull() ?: 1

    val selYear = calendar.get(Calendar.YEAR)
    val selMonth = calendar.get(Calendar.MONTH)

    return when (mode) {
        PeriodMode.ALL -> true
        PeriodMode.YEAR -> itemYear == selYear
        PeriodMode.MONTH -> itemYear == selYear && itemMonth == selMonth
        PeriodMode.WEEK -> {
            val itemCal = Calendar.getInstance().apply {
                set(itemYear, itemMonth, itemDay)
            }
            itemCal.get(Calendar.YEAR) == calendar.get(Calendar.YEAR) &&
                    itemCal.get(Calendar.WEEK_OF_YEAR) == calendar.get(Calendar.WEEK_OF_YEAR)
        }
        PeriodMode.CUSTOM -> {
            if (!startDate.isNullOrBlank() && !endDate.isNullOrBlank()) {
                runCatching {
                    val itemDate = LocalDate.parse(tanggal)
                    val sDate = LocalDate.parse(startDate)
                    val eDate = LocalDate.parse(endDate)
                    (itemDate.isEqual(sDate) || itemDate.isAfter(sDate)) &&
                        (itemDate.isEqual(eDate) || itemDate.isBefore(eDate))
                }.getOrDefault(true)
            } else {
                itemYear == selYear && itemMonth == selMonth && itemDay == calendar.get(Calendar.DAY_OF_MONTH)
            }
        }
    }
}

@Composable
fun PeriodFilter(
    mode: PeriodMode,
    selectedCalendar: Calendar,
    onModeChange: (PeriodMode) -> Unit,
    onCalendarChange: (Calendar) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color(0xFFF3F5F6),
            border = BorderStroke(1.dp, Color(0xFFE1E5EA)),
            modifier = Modifier.height(36.dp)
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    PeriodMode.WEEK to "Minggu",
                    PeriodMode.MONTH to "Bulan",
                    PeriodMode.YEAR to "Tahun"
                ).forEach { (pMode, label) ->
                    val isSelected = mode == pMode
                    Surface(
                        onClick = { onModeChange(pMode) },
                        shape = RoundedCornerShape(6.dp),
                        color = if (isSelected) BrandPrimary else Color.Transparent,
                        modifier = Modifier.height(30.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) Color.White else Color(0xFF475569)
                            )
                        }
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                onClick = {
                    val cal = selectedCalendar.clone() as Calendar
                    when (mode) {
                        PeriodMode.WEEK -> cal.add(Calendar.WEEK_OF_YEAR, -1)
                        PeriodMode.MONTH -> cal.add(Calendar.MONTH, -1)
                        PeriodMode.YEAR -> cal.add(Calendar.YEAR, -1)
                        else -> cal.add(Calendar.MONTH, -1)
                    }
                    onCalendarChange(cal)
                },
                shape = RoundedCornerShape(6.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, Color(0xFFE1E5EA)),
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("‹", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color(0xFF64748B))
                }
            }

            Text(
                text = periodLabel(mode, selectedCalendar),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF334155),
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 60.dp)
            )

            Surface(
                onClick = {
                    val cal = selectedCalendar.clone() as Calendar
                    when (mode) {
                        PeriodMode.WEEK -> cal.add(Calendar.WEEK_OF_YEAR, 1)
                        PeriodMode.MONTH -> cal.add(Calendar.MONTH, 1)
                        PeriodMode.YEAR -> cal.add(Calendar.YEAR, 1)
                        else -> cal.add(Calendar.MONTH, 1)
                    }
                    onCalendarChange(cal)
                },
                shape = RoundedCornerShape(6.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, Color(0xFFE1E5EA)),
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("›", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color(0xFF64748B))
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
