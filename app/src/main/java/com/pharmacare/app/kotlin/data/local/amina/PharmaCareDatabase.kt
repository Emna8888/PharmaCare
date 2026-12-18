package com.pharmacare.app.data.local.amina

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Base Amina uniquement. Avant fusion, intégrer ces entités à l'AppDatabase partagé
 * avec Emna au lieu de garder deux bases concurrentes.
 */
@Database(
    entities = [PharmacyEntity::class, MedicineEntity::class, RequestEntity::class],
    version = 1,
    exportSchema = true
)
abstract class PharmaCareDatabase : RoomDatabase() {
    abstract fun pharmacyDao(): PharmacyDao
    abstract fun medicineDao(): MedicineDao
    abstract fun requestDao(): RequestDao

    companion object {
        @Volatile private var INSTANCE: PharmaCareDatabase? = null

        fun getInstance(context: Context): PharmaCareDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PharmaCareDatabase::class.java,
                    "pharmacare_amina.db"
                ).build().also { INSTANCE = it }
            }
    }
}
