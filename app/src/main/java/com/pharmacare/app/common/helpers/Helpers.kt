package com.pharmacare.app.common.helpers

import android.content.Context
import com.pharmacare.app.common.NotificationChannels

/**
 * Owner: Amina (real version lives in the utils package).
 * Emna uses it for: call a pharmacy, SMS the caregiver, open Maps.
 */
interface IntentHelper {
    fun call(context: Context, phone: String)
    fun sms(context: Context, phone: String, text: String = "")
    fun openMaps(context: Context, lat: Double, lng: Double, label: String = "")
    fun openUrl(context: Context, url: String)
}

/**
 * Owner: Emna (real version lives in the notifications package).
 * Amina uses it for: "your request is ready".
 * deepLink is optional: which screen opens when the notification is tapped.
 */
interface NotificationHelper {
    fun show(
        context: Context,
        title: String,
        text: String,
        channelId: String = NotificationChannels.REQUEST_UPDATES,
        notificationId: Int = System.currentTimeMillis().toInt(),
        deepLink: String? = null
    )
}
