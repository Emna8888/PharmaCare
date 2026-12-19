
package com.pharmacare.app.data.local.amina

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PharmacyDao {

    @Query("SELECT * FROM pharmacies WHERE deleted = 0 ORDER BY name")
    fun observeAll(): Flow<List<PharmacyEntity>>

    @Query("SELECT * FROM pharmacies WHERE deleted = 0 ORDER BY name")
    suspend fun getAll(): List<PharmacyEntity>

    @Query("SELECT * FROM pharmacies WHERE id = :id AND deleted = 0 LIMIT 1")
    suspend fun getById(id: String): PharmacyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(pharmacy: PharmacyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(pharmacies: List<PharmacyEntity>)

    @Query("""
        UPDATE pharmacies
        SET deleted = 1, updatedAt = :updatedAt, syncStatus = 'PENDING'
        WHERE id = :id
    """)
    suspend fun softDelete(id: String, updatedAt: Long)

    @Query("SELECT * FROM pharmacies WHERE syncStatus = 'PENDING'")
    suspend fun getPending(): List<PharmacyEntity>

    @Query("""
        UPDATE pharmacies
        SET syncStatus = 'SYNCED'
        WHERE id = :id AND updatedAt = :updatedAt
    """)
    suspend fun markSynced(id: String, updatedAt: Long)
}
