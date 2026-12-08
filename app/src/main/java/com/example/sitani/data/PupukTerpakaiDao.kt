package com.example.sitani.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PupukTerpakaiDao {
    @Upsert
    suspend fun upsert(item: PupukTerpakaiEntity)

    @Query("SELECT * FROM pupuk_terpakai WHERE deletedAt IS NULL ORDER BY tanggalPakai DESC, createdAt DESC")
    fun getAllActive(): Flow<List<PupukTerpakaiEntity>>

    @Query("SELECT * FROM pupuk_terpakai WHERE isSynced = 0 OR deletedAt IS NOT NULL AND isSynced = 0")
    suspend fun getUnsynced(): List<PupukTerpakaiEntity>

    @Query("SELECT * FROM pupuk_terpakai WHERE isSynced = 0 OR (deletedAt IS NOT NULL AND isSynced = 0)")
    fun getUnsyncedFlow(): Flow<List<PupukTerpakaiEntity>>

    @Query("DELETE FROM pupuk_terpakai WHERE id = :id")
    suspend fun hardDelete(id: String)

    @Query("SELECT COUNT(*) FROM pupuk_terpakai WHERE isSynced = 0")
    fun getUnsyncedCount(): Flow<Int>

    @Query("UPDATE pupuk_terpakai SET buktiFotoUrl = :url WHERE id = :id")
    suspend fun updateBuktiFotoUrlOnly(id: String, url: String)

    @Query("UPDATE pupuk_terpakai SET buktiFotoLokal = :path WHERE id = :id")
    suspend fun updateBuktiFotoLokalOnly(id: String, path: String?)

    @Query("UPDATE pupuk_terpakai SET isSynced = 1 WHERE id = :id AND updatedAt = :sentUpdatedAt")
    suspend fun markSyncedIfUnchanged(id: String, sentUpdatedAt: Long): Int

    @Query("SELECT * FROM pupuk_terpakai WHERE id = :id")
    suspend fun getById(id: String): PupukTerpakaiEntity?

    @Query("UPDATE pupuk_terpakai SET deletedAt = :deletedAt, updatedAt = :updatedAt, isSynced = 0 WHERE id = :id")
    suspend fun softDelete(id: String, deletedAt: Long, updatedAt: Long)

    @Query("SELECT * FROM pupuk_terpakai WHERE deletedAt IS NULL ORDER BY tanggalPakai ASC")
    suspend fun getAllForExport(): List<PupukTerpakaiEntity>

    @Query("SELECT * FROM pupuk_terpakai WHERE deletedAt IS NULL AND tanggalPakai BETWEEN :startDate AND :endDate ORDER BY tanggalPakai ASC")
    suspend fun getByDateRange(startDate: String, endDate: String): List<PupukTerpakaiEntity>

    /**
     * Sisa stok per nama pupuk dan satuan: total kuantitas Pupuk Masuk dikurangi
     * total kuantitas Pupuk Terpakai. Baris yang deletedAt-nya terisi diabaikan.
     * Pengelompokan memakai nama dan satuan yang dinormalisasi (trim + huruf kecil),
     * sedangkan nama dan satuan yang ditampilkan diambil dari penulisan pada
     * data Pupuk Masuk terbaru untuk kombinasi tersebut.
     */
    @Query(
        """
        SELECT
            COALESCE(
                (SELECT m2.namaPupuk
                   FROM pupuk_masuk m2
                  WHERE m2.deletedAt IS NULL
                    AND TRIM(LOWER(m2.namaPupuk)) = g.namaPupukNorm
                    AND TRIM(LOWER(m2.satuan)) = g.satuanNorm
                  ORDER BY m2.tanggal DESC, m2.createdAt DESC
                  LIMIT 1),
                g.namaPupukNorm
            ) AS namaPupuk,
            COALESCE(
                (SELECT m3.satuan
                   FROM pupuk_masuk m3
                  WHERE m3.deletedAt IS NULL
                    AND TRIM(LOWER(m3.namaPupuk)) = g.namaPupukNorm
                    AND TRIM(LOWER(m3.satuan)) = g.satuanNorm
                  ORDER BY m3.tanggal DESC, m3.createdAt DESC
                  LIMIT 1),
                g.satuanNorm
            ) AS satuan,
            SUM(CASE WHEN g.sumber = 0 THEN g.kuantitas ELSE -g.kuantitas END) AS stok
        FROM (
            SELECT TRIM(LOWER(m.namaPupuk)) AS namaPupukNorm,
                   TRIM(LOWER(m.satuan)) AS satuanNorm,
                   m.kuantitas AS kuantitas,
                   0 AS sumber
              FROM pupuk_masuk m
             WHERE m.deletedAt IS NULL
            UNION ALL
            SELECT TRIM(LOWER(t.namaPupuk)) AS namaPupukNorm,
                   TRIM(LOWER(t.satuan)) AS satuanNorm,
                   t.kuantitas AS kuantitas,
                   1 AS sumber
              FROM pupuk_terpakai t
             WHERE t.deletedAt IS NULL
        ) g
        GROUP BY g.namaPupukNorm, g.satuanNorm
        """
    )
    fun getStokPupuk(): Flow<List<StokPupuk>>
}
