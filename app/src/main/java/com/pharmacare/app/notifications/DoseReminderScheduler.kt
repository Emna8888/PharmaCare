
package com.pharmacare.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.pharmacare.app.common.model.DoseLog

object DoseReminderScheduler {

    private fun createPendingIntent(
        context: Context,
        dose: DoseLog
    ): PendingIntent {
        val intent = Intent(context, DoseReminderReceiver::class.java).apply {
            putExtra("doseId", dose.id)
            putExtra("medicineName", dose.medicineName)
        }

        return PendingIntent.getBroadcast(
            context,
            dose.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun schedule(context: Context, dose: DoseLog) {
        if (dose.scheduledAt <= System.currentTimeMillis()) return

        val alarmManager =
            context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            dose.scheduledAt,
            createPendingIntent(context, dose)
        )
    }

    fun cancel(context: Context, dose: DoseLog) {
        val alarmManager =
            context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        alarmManager.cancel(createPendingIntent(context, dose))
    }
}
