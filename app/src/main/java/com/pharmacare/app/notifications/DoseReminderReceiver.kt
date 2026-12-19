
package com.pharmacare.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.pharmacare.app.common.NotificationChannels
import com.pharmacare.app.common.ServiceLocator

class DoseReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val medicineName =
            intent.getStringExtra("medicineName") ?: "Votre médicament"

        val doseId =
            intent.getStringExtra("doseId") ?: return

        ServiceLocator.notificationHelper.show(
            context = context,
            title = "Rappel de médicament",
            text = "C'est l'heure de prendre votre dose de $medicineName",
            channelId = NotificationChannels.DOSE_REMINDERS,
            notificationId = doseId.hashCode()
        )
    }
}
