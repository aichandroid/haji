package com.haji2027.core.network.auth

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await

/**
 * Implementasi riil [FirebaseAuthProvider] menggunakan Firebase Authentication SDK.
 */
class DefaultFirebaseAuthProvider(
    authFactory: () -> FirebaseAuth? = {
        try {
            FirebaseAuth.getInstance()
        } catch (_: Throwable) {
            null
        }
    }
) : FirebaseAuthProvider {

    private val firebaseAuth: FirebaseAuth? by lazy(authFactory)

    override suspend fun signInAnonymously(): Result<AuthUser> = runCatching {
        val auth = firebaseAuth ?: throw IllegalStateException("Firebase Authentication belum terkonfigurasi (Mode Offline)")
        val authResult = auth.signInAnonymously().await()
        val user = authResult.user ?: throw IllegalStateException("Firebase user bernilai null setelah sign in anonim")
        val tokenResult = user.getIdToken(false).await()
        AuthUser(
            uid = user.uid,
            isAnonymous = user.isAnonymous,
            idToken = tokenResult.token
        )
    }

    override suspend fun getCurrentUser(): AuthUser? {
        val auth = firebaseAuth ?: return null
        val user = auth.currentUser ?: return null
        return AuthUser(
            uid = user.uid,
            isAnonymous = user.isAnonymous
        )
    }

    override suspend fun getIdToken(forceRefresh: Boolean): Result<String> = runCatching {
        val auth = firebaseAuth ?: throw IllegalStateException("Firebase Authentication belum terkonfigurasi (Mode Offline)")
        val user = auth.currentUser ?: throw IllegalStateException("Tidak ada sesi pengguna aktif")
        val tokenResult = user.getIdToken(forceRefresh).await()
        tokenResult.token ?: throw IllegalStateException("Gagal memperoleh ID token dari Firebase")
    }

    override suspend fun signOut() {
        firebaseAuth?.signOut()
    }

    override suspend fun deleteCurrentUser(): Result<Unit> = runCatching {
        val auth = firebaseAuth ?: return@runCatching
        val user = auth.currentUser ?: return@runCatching
        user.delete().await()
    }
}
