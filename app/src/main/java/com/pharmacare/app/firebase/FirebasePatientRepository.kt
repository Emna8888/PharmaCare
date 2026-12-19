
package com.pharmacare.app.firebase

import com.google.firebase.firestore.FirebaseFirestore
import com.pharmacare.app.common.AppResult
import com.pharmacare.app.common.model.PatientProfile
import com.pharmacare.app.common.repository.PatientRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirebasePatientRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) : PatientRepository {

    override fun observeProfile(uid: String): Flow<PatientProfile?> =
        callbackFlow {
            val listener = db.collection("patients")
                .document(uid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }

                    val profile = snapshot
                        ?.takeIf { it.exists() }
                        ?.toObject(PatientProfile::class.java)

                    trySend(profile)
                }

            awaitClose { listener.remove() }
        }

    override suspend fun saveProfile(
        profile: PatientProfile
    ): AppResult<Unit> {
        return try {
            db.collection("patients")
                .document(profile.uid)
                .set(profile)
                .await()

            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Failure(
                e.localizedMessage ?: "Impossible d'enregistrer le profil patient",
                e
            )
        }
    }
}
