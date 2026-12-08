package com.example.sitani.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `profiles` (`id` TEXT NOT NULL, `nama` TEXT, `role` TEXT, `isActive` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sitani_database"
                ).addMigrations(MIGRATION_2_3).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
