package com.pharmacare.app.firebase

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.pharmacare.app.common.AppResult
import com.pharmacare.app.common.repository.AuthRepository
import com.pharmacare.app.common.model.SyncStatus
import com.pharmacare.app.common.model.User
import com.pharmacare.app.common.model.UserRole
import kotlinx.coroutines.tasks.await

class FirebaseAuthRepository(
    private val onAuthenticated: (User) -> Unit = {}
) : AuthRepository {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override suspend fun register(
        name: String,
        email: String,
        password: String,
        phone: String,
        role: UserRole
    ): AppResult<User> {
        return try {
            val normalizedEmail = email.trim().lowercase()

            val authResult = auth.createUserWithEmailAndPassword(
                normalizedEmail,
                password
            ).await()

            val firebaseUser = authResult.user
                ?: return AppResult.Failure("Échec de la création du compte")

            val now = System.currentTimeMillis()

            val user = User(
                uid = firebaseUser.uid,
                name = name.trim(),
                email = normalizedEmail,
                phone = phone.trim(),
                role = role,
                createdAt = now,
                updatedAt = now,
                syncStatus = SyncStatus.SYNCED
            )

            db.collection("users")
                .document(user.uid)
                .set(user)
                .await()

            onAuthenticated(user)
            AppResult.Success(user)

        } catch (e: Exception) {
            AppResult.Failure(
                e.localizedMessage ?: "Échec de l'inscription",
                e
            )
        }
    }

    override suspend fun login(
        email: String,
        password: String
    ): AppResult<User> {
        return try {
            val normalizedEmail = email.trim().lowercase()

            val authResult = auth.signInWithEmailAndPassword(
                normalizedEmail,
                password
            ).await()

            val firebaseUser = authResult.user
                ?: return AppResult.Failure("Échec de la connexion")

            val snapshot = db.collection("users")
                .document(firebaseUser.uid)
                .get()
                .await()

            val user = snapshot.toObject(User::class.java)
                ?: return AppResult.Failure("Profil utilisateur introuvable")

            onAuthenticated(user)
            AppResult.Success(user)

        } catch (e: Exception) {
            AppResult.Failure(
                e.localizedMessage ?: "Échec de la connexion",
                e
            )
        }
    }

    override suspend fun sendPasswordReset(
        email: String
    ): AppResult<Unit> {
        return try {
            auth.sendPasswordResetEmail(email.trim()).await()
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Failure(
                e.localizedMessage ?: "Échec de la réinitialisation du mot de passe",
                e
            )
        }
    }
}