package com.pharmacare.app.common.sync

/**
 * One SyncTask per owner / group of entities (e.g. "treatments", "requests").
 *
 * push(): send every row with syncStatus = PENDING to Firestore, then mark it SYNCED.
 * pull(): download documents changed since the last sync and save them locally.
 *         Conflict rule: the version with the latest updatedAt wins.
 */
interface SyncTask {
    val name: String
    suspend fun push()
    suspend fun pull()
}
