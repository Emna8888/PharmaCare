
package com.pharmacare.app.firebase

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.pharmacare.app.common.model.User
import com.pharmacare.app.common.repository.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class FirebaseSessionManager(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) : SessionManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _currentUser = MutableStateFlow<User?>(null)

    init {
        auth.addAuthStateListener { firebaseAuth ->
            val firebaseUser = firebaseAuth.currentUser

            if (firebaseUser == null) {
                _currentUser.value = null
            } else {
                scope.launch {
                    try {
                        val snapshot = db.collection("users")
                            .document(firebaseUser.uid)
                            .get()
                            .await()

                        val user = snapshot.toObject(User::class.java)
                        _currentUser.value = user
                    } catch (e: Exception) {
                        _currentUser.value = null
                    }
                }
            }
        }
    }

    override fun getCurrentUser(): User? = _currentUser.value

    override fun observeCurrentUser(): StateFlow<User?> =
        _currentUser.asStateFlow()

    fun setCurrentUser(user: User) {
        _currentUser.value = user
    }

    override fun logout() {
        auth.signOut()
        _currentUser.value = null
    }
}
