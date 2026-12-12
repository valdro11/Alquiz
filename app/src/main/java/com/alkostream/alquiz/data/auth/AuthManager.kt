package com.alkostream.alquiz.data.auth

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.cancellation.CancellationException

class AuthManager(private val auth: FirebaseAuth = FirebaseAuth.getInstance()) {

    private val _uid = MutableStateFlow(auth.currentUser?.uid)

    /** UID-ja e lojtarit, ose null derisa të hyjë për herë të parë. */
    val uid: StateFlow<String?> = _uid.asStateFlow()

    suspend fun ensureSignedIn(): Result<String> {
        auth.currentUser?.uid?.let {
            _uid.value = it
            return Result.success(it)
        }
        return try {
            val user = auth.signInAnonymously().await().user
                ?: throw IllegalStateException("Hyrja anonime nuk ktheu përdorues")
            _uid.value = user.uid
            Result.success(user.uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("ALQUIZ", "Hyrja anonime dështoi: ${e.message}")
            Result.failure(e)
        }
    }
}