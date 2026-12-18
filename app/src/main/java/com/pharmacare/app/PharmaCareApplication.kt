
package com.pharmacare.app

import android.app.Application
import com.pharmacare.app.data.local.amina.PharmaCareDatabase

class PharmaCareApplication : Application() {

    // Initialisation de la base locale.
    lateinit var database: PharmaCareDatabase
        private set

    override fun onCreate() {
        super.onCreate()
        database = PharmaCareDatabase.getInstance(this)
    }
}
