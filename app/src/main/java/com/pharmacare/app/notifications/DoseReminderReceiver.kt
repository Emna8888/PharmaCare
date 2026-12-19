
package com.pharmacare.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.pharmacare.app.common.NotificationChannels
import com.pharmacare.app.common.ServiceLocator

class DoseReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val medicineName =
            intent.getStringExtra("medicineName") ?: "Your medicine"

        val doseId =
            intent.getStringExtra("doseId") ?: return

        ServiceLocator.notificationHelper.show(
            context = context,
            title = "Medication reminder",
            text = "It's time for your scheduled dose of $medicineName",
            channelId = NotificationChannels.DOSE_REMINDERS,
            notificationId = doseId.hashCode()
        )
    }
}
