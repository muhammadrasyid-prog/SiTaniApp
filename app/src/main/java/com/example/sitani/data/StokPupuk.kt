package com.example.sitani.data

/**
 * Sisa stok untuk satu kombinasi nama pupuk dan satuan.
 * [namaPupuk] ditulis mengikuti penulisan pada data Pupuk Masuk,
 * [satuan] mengikuti satuan yang dipakai pada data sumber,
 * [stok] adalah total kuantitas Pupuk Masuk dikurangi total kuantitas Pupuk Terpakai.
 */
data class StokPupuk(
    val namaPupuk: String,
    val satuan: String,
    val stok: Double
)
