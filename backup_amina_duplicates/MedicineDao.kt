
package com.pharmacare.app.data.local.amina

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicineDao {

    @Query("""
        SELECT * FROM medicines
        WHERE pharmacyId = :pharmacyId AND deleted = 0
        ORDER BY name
    """)
    fun observeByPharmacy(pharmacyId: String): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM medicines WHERE id = :id AND deleted = 0 LIMIT 1")
    suspend fun getById(id: String): MedicineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(medicine: MedicineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(medicines: List<MedicineEntity>)

    @Query("""
        UPDATE medicines
        SET deleted = 1, updatedAt = :updatedAt, syncStatus = 'PENDING'
        WHERE id = :id
    """)
    suspend fun softDelete(id: String, updatedAt: Long)

    @Query("SELECT * FROM medicines WHERE syncStatus = 'PENDING'")
    suspend fun getPending(): List<MedicineEntity>

    @Query("""
        UPDATE medicines
        SET syncStatus = 'SYNCED'
        WHERE id = :id AND updatedAt = :updatedAt
    """)
    suspend fun markSynced(id: String, updatedAt: Long)
}
