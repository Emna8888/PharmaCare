
package com.pharmacare.app.data.local.amina

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PharmacyEntity::class,
        MedicineEntity::class,
        RequestEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PharmaCareDatabase : RoomDatabase() {

    abstract fun pharmacyDao(): PharmacyDao

    abstract fun medicineDao(): MedicineDao

    abstract fun requestDao(): RequestDao

    companion object {
        @Volatile
        private var INSTANCE: PharmaCareDatabase? = null

        fun getInstance(context: Context): PharmaCareDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PharmaCareDatabase::class.java,
                    "pharmacare_amina.db"
                )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
