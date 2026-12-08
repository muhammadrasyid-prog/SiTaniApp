package com.example.sitani.data

import android.content.Context
import androidx.room.Database // Mendefinisikan kelas database utama Room dan daftar entitasnya
import androidx.room.Room // Builder untuk membuat instance SQLite Room
import androidx.room.RoomDatabase // Kelas induk database Room
import androidx.room.migration.Migration // Mendefinisikan migrasi skema antar versi database
import androidx.sqlite.db.SupportSQLiteDatabase // Antarmuka SQLite level rendah untuk perintah DDL migrasi

// Konfigurasi database lokal Room SQLite (Single Source of Truth untuk arsitektur Offline-First) berisi 6 tabel versi 3
@Database(
    entities = [
        PenjualanPanenEntity::class,
        PerawatanLahanEntity::class,
        KepentinganUmumEntity::class,
        PupukMasukEntity::class,
        PupukTerpakaiEntity::class,
        ProfileEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun penjualanPanenDao(): PenjualanPanenDao
    abstract fun perawatanLahanDao(): PerawatanLahanDao
    abstract fun kepentinganUmumDao(): KepentinganUmumDao
    abstract fun pupukMasukDao(): PupukMasukDao
    abstract fun pupukTerpakaiDao(): PupukTerpakaiDao
    abstract fun profileDao(): ProfileDao

    companion object {
        // Migrasi skema Room dari versi 2 ke 3 untuk menambah tabel profiles tanpa menghapus data lama
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) { // db = objek SQLite langsung saat migrasi
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `profiles` (`id` TEXT NOT NULL, `nama` TEXT, `role` TEXT, `isActive` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
            }
        }

        @Volatile // Memastikan perubahan INSTANCE langsung terlihat di semua thread
        private var INSTANCE: AppDatabase? = null // Singleton database agar hanya ada 1 koneksi Room

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) { // Kunci thread agar tidak terbuat 2 instance sekaligus
                val instance = Room.databaseBuilder(
                    context.applicationContext, // Pakai applicationContext agar tidak membocorkan memori Activity
                    AppDatabase::class.java,
                    "sitani_database" // Nama file SQLite di penyimpanan internal aplikasi
                ).addMigrations(MIGRATION_2_3).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
