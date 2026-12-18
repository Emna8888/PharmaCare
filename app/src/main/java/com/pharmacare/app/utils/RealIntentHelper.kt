
package com.pharmacare.app.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.pharmacare.app.common.helpers.IntentHelper

class RealIntentHelper : IntentHelper {

    override fun call(context: Context, phone: String) {
        val number = phone.trim()

        if (number.isBlank()) {
            showMessage(context, "Numéro de téléphone indisponible")
            return
        }

        openIntent(
            context,
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
        )
    }

    override fun sms(context: Context, phone: String, text: String) {
        val number = phone.trim()

        if (number.isBlank()) {
            showMessage(context, "Numéro de téléphone indisponible")
            return
        }

        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:${Uri.encode(number)}")
            putExtra("sms_body", text)
        }

        openIntent(context, intent)
    }

    override fun openMaps(
        context: Context,
        lat: Double,
        lng: Double,
        label: String
    ) {
        val query = if (label.isNotBlank()) {
            Uri.encode(label)
        } else {
            "$lat,$lng"
        }

        val uri = Uri.parse("geo:$lat,$lng?q=$query")
        openIntent(context, Intent(Intent.ACTION_VIEW, uri))
    }

    override fun openUrl(context: Context, url: String) {
        val normalized = url.trim()

        if (normalized.isBlank()) {
            showMessage(context, "Lien indisponible")
            return
        }

        val finalUrl = if (
            normalized.startsWith("https://", ignoreCase = true) ||
            normalized.startsWith("http://", ignoreCase = true)
        ) {
            normalized
        } else {
            "https://$normalized"
        }

        openIntent(
            context,
            Intent(Intent.ACTION_VIEW, Uri.parse(finalUrl))
        )
    }

    private fun openIntent(context: Context, intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            showMessage(context, "Aucune application compatible trouvée")
        } catch (_: SecurityException) {
            showMessage(context, "Ouverture non autorisée")
        }
    }

    private fun showMessage(context: Context, message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
}
