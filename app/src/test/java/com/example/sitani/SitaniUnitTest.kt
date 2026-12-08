package com.example.sitani

import com.example.sitani.data.AppDatabase
import com.example.sitani.data.SyncRepository
import com.example.sitani.data.SyncTimeSlot
import com.example.sitani.data.matchesYearOrMonth
import com.example.sitani.ui.components.PeriodMode
import com.example.sitani.ui.components.encodePhotoPaths
import com.example.sitani.ui.components.formatCompactMoney
import com.example.sitani.ui.components.formatFullMoney
import com.example.sitani.ui.components.matchesPeriod
import com.example.sitani.ui.components.parsePhotoPaths
import com.example.sitani.ui.components.sortAndGroupByMonth
import com.example.sitani.util.formatDateToDisplayShort
import com.example.sitani.util.formatMonthGroupHeader
import com.example.sitani.util.normalizeInput
import com.example.sitani.util.parseIndonesianNumber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.withLock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration.Companion.milliseconds

class SitaniUnitTest {

    // #4: Parse & encode path foto bukti (single legacy string maupun multi-foto maks 3)
    @Test
    fun photoPaths_parsesLegacySingleAndMultiUpToThree() {
        assertEquals(emptyList<String>(), parsePhotoPaths(null))
        assertEquals(emptyList<String>(), parsePhotoPaths("   "))
        assertEquals(listOf("/p/1.jpg"), parsePhotoPaths("/p/1.jpg"))

        assertNull(encodePhotoPaths(emptyList()))
        assertEquals("/p/1.jpg", encodePhotoPaths(listOf("/p/1.jpg")))

        val encoded = encodePhotoPaths(listOf("/p/1.jpg", "/p/2.jpg", "/p/3.jpg", "/p/4.jpg", "/p/1.jpg"))
        assertEquals(listOf("/p/1.jpg", "/p/2.jpg", "/p/3.jpg"), parsePhotoPaths(encoded))
    }

    // #5: Mutex sinkronisasi harus mencegah dua proses sinkronisasi berjalan bersamaan
    @Test
    fun syncMutex_serializesConcurrentSyncRuns() = runBlocking {
        val active = AtomicInteger(0)
        val maxConcurrent = AtomicInteger(0)

        val job1 = async(Dispatchers.Default) {
            SyncRepository.syncMutex.withLock {
                val now = active.incrementAndGet()
                maxConcurrent.accumulateAndGet(now, ::maxOf)
                delay(40.milliseconds)
                active.decrementAndGet()
            }
        }
        val job2 = async(Dispatchers.Default) {
            SyncRepository.syncMutex.withLock {
                val now = active.incrementAndGet()
                maxConcurrent.accumulateAndGet(now, ::maxOf)
                delay(40.milliseconds)
                active.decrementAndGet()
            }
        }
        job1.await()
        job2.await()
        assertEquals(1, maxConcurrent.get())
    }

    // #6: Migrasi 2 -> 3 harus tersedia secara eksplisit
    @Test
    fun appDatabase_hasExplicitMigration2To3() {
        assertEquals(2, AppDatabase.MIGRATION_2_3.startVersion)
        assertEquals(3, AppDatabase.MIGRATION_2_3.endVersion)
    }

    // #7: Ringkasan pupuk mengelompokkan satuan tanpa mencampur satuan berbeda
    @Test
    fun formatRingkasanSatuan_groupsByUnitWithoutMixing() {
        assertEquals("0", formatRingkasanSatuan(emptyList()))
        assertEquals("5 Karung", formatRingkasanSatuan(listOf(2.0 to "Karung", 3.0 to "karung")))
        assertEquals(
            "5 Karung + 2.5 Kol",
            formatRingkasanSatuan(listOf(2.0 to "Karung", 2.5 to "Kol", 3.0 to "Karung "))
        )
    }

    // #10: SessionGuard menahan auto-logout selama form atau sinkronisasi aktif
    @Test
    fun sessionGuard_tracksFormAndSyncActivity() {
        SessionGuard.formEntered()
        assertTrue(SessionGuard.hasForm)
        assertTrue(SessionGuard.busy.value)

        SessionGuard.syncStarted()
        assertTrue(SessionGuard.hasSync)
        SessionGuard.formExited()
        assertFalse(SessionGuard.hasForm)
        assertTrue(SessionGuard.busy.value)

        SessionGuard.syncFinished()
        assertFalse(SessionGuard.hasSync)
        assertFalse(SessionGuard.busy.value)
    }

    // #11: Format keuangan Rupiah (penuh & ringkas)
    @Test
    fun moneyFormatter_formatsIndonesianCurrencyCorrectly() {
        assertEquals("0", formatFullMoney(0L))
        assertEquals("1.250.000", formatFullMoney(1_250_000L))
        assertEquals("-500.000", formatFullMoney(-500_000L))
        assertEquals("99.500.000", formatCompactMoney(99_500_000L))
        assertEquals("150 jt", formatCompactMoney(150_000_000L))
        assertEquals("1,25 M", formatCompactMoney(1_250_000_000L))
        assertEquals("-1,5 T", formatCompactMoney(-1_500_000_000_000L))
    }

    // #11: Filter periode bulan, tahun, semua, dan rentang kustom
    @Test
    fun matchesPeriod_filtersDatesAccurately() {
        val cal = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 15) }

        assertTrue(matchesPeriod("2026-12-01", PeriodMode.MONTH, cal))
        assertFalse(matchesPeriod("2026-11-30", PeriodMode.MONTH, cal))
        assertTrue(matchesPeriod("2026-01-10", PeriodMode.YEAR, cal))
        assertFalse(matchesPeriod("2025-12-31", PeriodMode.YEAR, cal))
        assertTrue(matchesPeriod("2024-05-01", PeriodMode.ALL, cal))
        assertTrue(matchesPeriod("2026-12-10", PeriodMode.CUSTOM, cal, "2026-12-01", "2026-12-10"))
        assertFalse(matchesPeriod("2026-12-11", PeriodMode.CUSTOM, cal, "2026-12-01", "2026-12-10"))
    }

    // #11: Normalisasi input teks pupuk/komoditas dan slot jadwal sinkronisasi
    @Test
    fun normalizeInput_andSyncTimeSlot_handleEdgeCases() {
        assertEquals("", "   ".normalizeInput())
        assertEquals("NPK Phonska", "  npk   PHONSKA ".normalizeInput())
        assertEquals("SP-36", "sp36".normalizeInput())
        assertEquals("Urea 50 kg", "urea 50 KG".normalizeInput())

        assertEquals(SyncTimeSlot(7, 5), SyncTimeSlot.fromStorageString("07:05"))
        assertNull(SyncTimeSlot.fromStorageString("invalid"))
        assertEquals("07:05", SyncTimeSlot(7, 5).toStorageString())
    }

    // #12: Escape CSV melindungi tanda kutip, pemisah, baris baru, CR, dan formula injection
    @Test
    fun csvEscape_escapesDelimitersNewlinesAndFormulaInjection() {
        assertEquals("", csvEscape(null))
        assertEquals("Padi Ciherang", csvEscape("Padi Ciherang"))
        assertEquals("\"Pupuk; Urea\"", csvEscape("Pupuk; Urea"))
        assertEquals("\"Merk \"\"Super\"\"\"", csvEscape("Merk \"Super\""))
        assertEquals("\"Baris 1\nBaris 2\"", csvEscape("Baris 1\nBaris 2"))
        assertEquals("\"Baris 1\rBaris 2\"", csvEscape("Baris 1\rBaris 2"))

        assertEquals("'=SUM(A1:A10)", csvEscape("=SUM(A1:A10)"))
        assertEquals("'+1+1", csvEscape("+1+1"))
        assertEquals("'-2+3", csvEscape("-2+3"))
        assertEquals("'@cmd", csvEscape("@cmd"))
        assertEquals("'\tcalc", csvEscape("\tcalc"))
        assertEquals("\"'\rcalc\"", csvEscape("\rcalc"))
    }

    // #15: Filter periode Dasbor & pengurutan grup bulanan (belum sinkron dulu, lalu tanggal terbaru)
    @Test
    fun matchesYearOrMonth_andSortAndGroupByMonth_orderAndFilterCorrectly() {
        assertTrue(matchesYearOrMonth("2026-12-08", yearly = false, year = 2026, month = 11))
        assertFalse(matchesYearOrMonth("2026-11-08", yearly = false, year = 2026, month = 11))
        assertTrue(matchesYearOrMonth("2026-01-01", yearly = true, year = 2026, month = 11))
        assertFalse(matchesYearOrMonth("bad-date", yearly = false, year = 2026, month = 0))

        data class Tx(val id: String, val synced: Boolean, val date: String, val created: Long)
        val grouped = listOf(
            Tx("synced-new", true, "2026-12-20", 300),
            Tx("unsynced-old", false, "2026-12-05", 100),
            Tx("unsynced-new", false, "2026-12-10", 200),
            Tx("nov", true, "2026-11-15", 400)
        ).sortAndGroupByMonth({ it.synced }, { it.date }, { it.created })

        assertEquals(listOf("2026-12", "2026-11"), grouped.keys.toList())
        assertEquals(listOf("unsynced-new", "unsynced-old", "synced-new"), grouped["2026-12"]?.map { it.id })
    }

    @Test
    fun stringUtils_parseNumberAndFormatDatesCorrectly() {
        assertEquals(0.0, parseIndonesianNumber("   "), 0.0001)
        assertEquals(1250.75, parseIndonesianNumber("1.250,75"), 0.0001)
        assertEquals("DESEMBER 2026", formatMonthGroupHeader("2026-12-08"))
        assertEquals("8 Des", formatDateToDisplayShort("2026-12-08"))
        assertEquals("08 Des", formatDateToDisplayShort("2026-12-08", padDay = true))
        assertEquals("14 Agt", formatDateToDisplayShort("2026-08-14"))
    }
}
