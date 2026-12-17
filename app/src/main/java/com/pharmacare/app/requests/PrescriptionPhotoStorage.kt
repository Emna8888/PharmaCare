
package com.pharmacare.app.requests

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.IOException

object PrescriptionPhotoStorage {

    @Throws(IOException::class)
    fun copyToAppStorage(
        context: Context,
        sourceUri: Uri
    ): String {
        val directory = File(context.filesDir, "prescriptions")

        if (!directory.exists() && !directory.mkdirs()) {
            throw IOException("Impossible de créer le dossier des ordonnances")
        }

        val destination = File(
            directory,
            "prescription_${System.currentTimeMillis()}.jpg"
        )

        val input = context.contentResolver.openInputStream(sourceUri)
            ?: throw IOException("Impossible de lire la photo sélectionnée")

        input.use { source ->
            destination.outputStream().use { output ->
                source.copyTo(output)
            }
        }

        return destination.absolutePath
    }

    fun openStoredFile(context: Context, path: String): File? {
        val file = File(path)
        return file.takeIf {
            it.isFile &&
                    it.canonicalPath.startsWith(
                        context.filesDir.canonicalPath + File.separator
                    )
        }
    }
}
