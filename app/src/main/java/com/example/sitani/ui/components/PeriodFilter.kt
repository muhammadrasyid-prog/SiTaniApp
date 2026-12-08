package com.example.sitani.ui.components

import java.time.LocalDate
import java.time.format.DateTimeFormatter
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
                    sDate.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID")))
                } else {
                    sDate.format(DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("id-ID")))
                }
                val eFmt = eDate.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID")))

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

/** Mengurutkan transaksi: belum disinkron dulu, lalu tanggal & createdAt terbaru, dan dikelompokkan per bulan terbaru. */
fun <T> List<T>.sortAndGroupByMonth(
    isSyncedOf: (T) -> Boolean,
    dateOf: (T) -> String,
    createdAtOf: (T) -> Long
): Map<String, List<T>> =
    sortedWith(
        compareBy<T> { isSyncedOf(it) }
            .thenByDescending { dateOf(it) }
            .thenByDescending { createdAtOf(it) }
    ).groupBy { item ->
        val parts = dateOf(item).split("-")
        if (parts.size >= 2) "${parts[0]}-${parts[1]}" else "OTHERS"
    }.toList()
        .sortedByDescending { (key, _) -> if (key == "OTHERS") "" else key }
        .toMap()
