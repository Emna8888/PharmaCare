
package com.pharmacare.app

import android.app.Application
import com.pharmacare.app.common.ServiceLocator
import com.pharmacare.app.data.local.amina.PharmaCareDatabase
import com.pharmacare.app.data.local.amina.seedAminaDatabaseIfEmpty
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class PharmaCareApplication : Application() {

    lateinit var database: PharmaCareDatabase
        private set

    override fun onCreate() {
        super.onCreate()

        database = PharmaCareDatabase.getInstance(this)

        // Préparer les données avant que les écrans les consultent.
        runBlocking(Dispatchers.IO) {
            seedAminaDatabaseIfEmpty(database)
        }

        // Activer Room uniquement pour les repositories d'Amina.
        // Les repositories d'authentification et de traitement
        // d'Emna restent inchangés.
        ServiceLocator.useRoomRepositories(this)
    }
}
