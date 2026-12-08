package com.example.sitani.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PerawatanLahanDao {
    @Upsert
    suspend fun upsert(item: PerawatanLahanEntity)

    @Query("SELECT * FROM perawatan_lahan WHERE deletedAt IS NULL ORDER BY tanggal DESC, createdAt DESC")
    fun getAllActive(): Flow<List<PerawatanLahanEntity>>

    @Query("SELECT * FROM perawatan_lahan WHERE isSynced = 0 OR deletedAt IS NOT NULL AND isSynced = 0")
    suspend fun getUnsynced(): List<PerawatanLahanEntity>

    @Query("SELECT * FROM perawatan_lahan WHERE isSynced = 0 OR (deletedAt IS NOT NULL AND isSynced = 0)")
    fun getUnsyncedFlow(): Flow<List<PerawatanLahanEntity>>

    @Query("DELETE FROM perawatan_lahan WHERE id = :id")
    suspend fun hardDelete(id: String)

    @Query("SELECT COUNT(*) FROM perawatan_lahan WHERE isSynced = 0")
    fun getUnsyncedCount(): Flow<Int>

    @Query("UPDATE perawatan_lahan SET buktiFotoUrl = :url WHERE id = :id")
    suspend fun updateBuktiFotoUrlOnly(id: String, url: String)

    @Query("UPDATE perawatan_lahan SET buktiFotoLokal = :path WHERE id = :id")
    suspend fun updateBuktiFotoLokalOnly(id: String, path: String?)

    @Query("UPDATE perawatan_lahan SET isSynced = 1 WHERE id = :id AND updatedAt = :sentUpdatedAt")
    suspend fun markSyncedIfUnchanged(id: String, sentUpdatedAt: Long): Int

    @Query("SELECT * FROM perawatan_lahan WHERE id = :id")
    suspend fun getById(id: String): PerawatanLahanEntity?

    @Query("UPDATE perawatan_lahan SET deletedAt = :deletedAt, updatedAt = :updatedAt, isSynced = 0 WHERE id = :id")
    suspend fun softDelete(id: String, deletedAt: Long, updatedAt: Long)

    @Query("SELECT * FROM perawatan_lahan WHERE deletedAt IS NULL ORDER BY tanggal ASC")
    suspend fun getAllForExport(): List<PerawatanLahanEntity>

    @Query("SELECT * FROM perawatan_lahan WHERE deletedAt IS NULL AND tanggal BETWEEN :startDate AND :endDate ORDER BY tanggal ASC")
    suspend fun getByDateRange(startDate: String, endDate: String): List<PerawatanLahanEntity>

    @Query("SELECT kategoriBiaya FROM perawatan_lahan WHERE deletedAt IS NULL AND kategoriBiaya != '' GROUP BY kategoriBiaya ORDER BY MAX(tanggal) DESC, COUNT(*) DESC LIMIT 3")
    fun getSuggestedKategori(): Flow<List<String>>
}
