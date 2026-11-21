package com.example.sitani.data

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.Calendar
import java.util.concurrent.TimeUnit

object SyncScheduler {
    private const val WORK_NAME = "sync_terjadwal"

    fun schedule(context: Context) {
        val settings = SyncSettings(context)

        if (!settings.isScheduleEnabled) {
            Log.d("Sync", "Jadwal sinkronisasi dimatikan, batalkan work")
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            return
        }

        val now = Calendar.getInstance()
        val morningToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, settings.morningHour)
            set(Calendar.MINUTE, settings.morningMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val eveningToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, settings.eveningHour)
            set(Calendar.MINUTE, settings.eveningMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val nextTime = when {
            now.before(morningToday) -> morningToday
            now.before(eveningToday) -> eveningToday
            else -> {
                Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, settings.morningHour)
                    set(Calendar.MINUTE, settings.morningMinute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
            }
        }

        val delayMillis = nextTime.timeInMillis - now.timeInMillis

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val workRequest = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            workRequest
        )

        Log.d("Sync", "Sinkronisasi terjadwal berikutnya: ${nextTime.time} (delay ${delayMillis / 1000 / 60} menit)")
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        Log.d("Sync", "Jadwal sinkronisasi dibatalkan")
    }
}
