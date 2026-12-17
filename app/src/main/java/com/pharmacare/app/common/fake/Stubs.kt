package com.pharmacare.app.common.fake

import android.content.Context
import android.util.Log
import com.pharmacare.app.common.helpers.IntentHelper
import com.pharmacare.app.common.helpers.NotificationHelper

private const val TAG = "PharmaCareStub"

/** Placeholder until Amina's real IntentHelper exists: only writes to Logcat. */
class StubIntentHelper : IntentHelper {
    override fun call(context: Context, phone: String) { Log.d(TAG, "call $phone") }
    override fun sms(context: Context, phone: String, text: String) { Log.d(TAG, "sms $phone: $text") }
    override fun openMaps(context: Context, lat: Double, lng: Double, label: String) {
        Log.d(TAG, "maps $lat,$lng ($label)")
    }
    override fun openUrl(context: Context, url: String) { Log.d(TAG, "url $url") }
}

/** Placeholder until Emna's real NotificationHelper exists: only writes to Logcat. */
class StubNotificationHelper : NotificationHelper {
    override fun show(
        context: Context, title: String, text: String,
        channelId: String, notificationId: Int, deepLink: String?
    ) {
        Log.d(TAG, "notification [$channelId] $title - $text")
    }
}
