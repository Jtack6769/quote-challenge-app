package com.example.data.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.data.model.ScheduleMode
import java.util.Calendar
import java.util.concurrent.TimeUnit

object SweepScheduler {
    const val UNIQUE_SWEEP_WORK_NAME = "tidysweep_periodic_check"
    const val KEY_TRIGGER_TYPE = "trigger_type"

    fun applySchedule(context: Context, mode: ScheduleMode, nightlyHour: Int) {
        val workManager = WorkManager.getInstance(context)
        if (mode == ScheduleMode.MANUAL) {
            workManager.cancelUniqueWork(UNIQUE_SWEEP_WORK_NAME)
            return
        }

        val requiresCharging = mode == ScheduleMode.CHARGING || mode == ScheduleMode.NIGHTLY_AND_CHARGING
        val isNightly = mode == ScheduleMode.NIGHTLY || mode == ScheduleMode.NIGHTLY_AND_CHARGING

        val constraints = Constraints.Builder()
            .setRequiresCharging(requiresCharging)
            .setRequiresBatteryNotLow(true)
            .build()

        val initialDelayMinutes = if (isNightly) {
            minutesUntilNextHour(nightlyHour)
        } else {
            15L
        }

        val repeatHours = if (isNightly) 24L else 6L
        val triggerLabel = when (mode) {
            ScheduleMode.NIGHTLY -> "Nightly"
            ScheduleMode.CHARGING -> "Charging"
            ScheduleMode.NIGHTLY_AND_CHARGING -> "Nightly & Charging"
            ScheduleMode.MANUAL -> "Manual"
        }

        val request = PeriodicWorkRequestBuilder<SweepWorker>(repeatHours, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .setInputData(workDataOf(KEY_TRIGGER_TYPE to triggerLabel))
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_SWEEP_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun minutesUntilNextHour(targetHour: Int, nowMillis: Long = System.currentTimeMillis()): Long {
        val safeHour = targetHour.coerceIn(0, 23)
        val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val next = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, safeHour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val diffMillis = (next.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
        return TimeUnit.MILLISECONDS.toMinutes(diffMillis)
    }
}
