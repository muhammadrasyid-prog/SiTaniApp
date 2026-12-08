package com.example.sitani.data

import androidx.room.Entity // Menandai data class sebagai tabel database Room
import androidx.room.PrimaryKey // Menentukan kolom kunci utama (primary key) tabel
import java.util.UUID // Menghasilkan ID unik acak untuk tiap catatan baru

@Entity(tableName = "penjualan_panen") // Tabel lokal Room (Offline-First: semua transaksi disimpan di HP dulu)
data class PenjualanPanenEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(), // Pakai UUID dari HP agar ID unik tanpa menunggu server
    val createdBy: String,
    val buktiFotoUrl: String?,
    val buktiFotoLokal: String?, // Path foto di penyimpanan lokal sebelum diunggah ke Supabase Storage
    val isSynced: Boolean = false, // Penanda Offline-First: false = belum naik ke Supabase
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?, // Soft-Delete: tidak langsung dihapus dari DB agar penghapusan ikut tersinkron ke server
    val tanggalJual: String,
    val jenisTanaman: String,
    val volumeKg: Double,
    val hargaPerKg: Long,
    val totalHarga: Long,
    val namaPembeli: String?,
    val keterangan: String?
)
