package com.alkostream.alquiz.data.auth

import com.alkostream.alquiz.data.local.ProfileDataStore
import com.alkostream.alquiz.data.model.NicknameResult
import com.alkostream.alquiz.data.model.NicknameRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ProfileRepository(
    private val auth: AuthManager,
    private val store: ProfileDataStore,
    private val scope: CoroutineScope
) {
    val uid: StateFlow<String?> = auth.uid
    val nickname: Flow<String?> = store.nickname

    private var signInJob: Job? = null

    /**
     * Siguron që lojtari ka identitet. Pa internet, provon sërish me vonesë në rritje
     * (5s, 10s, 20s...) dhe ndalon pas 5 përpjekjesh. Mund të thirret sërish më vonë.
     */
    fun ensureIdentity() {
        if (auth.uid.value != null || signInJob?.isActive == true) return
        signInJob = scope.launch {
            var wait = 5_000L
            repeat(5) {
                if (auth.ensureSignedIn().isSuccess) return@launch
                delay(wait)
                wait = (wait * 2).coerceAtMost(60_000L)
            }
        }
    }

    /** Vlereson dhe ruan nofkën lokalisht. */
    suspend fun saveNickname(raw: String): NicknameResult {
        NicknameRules.validate(raw)?.let { return NicknameResult.Invalid(it) }
        val clean = NicknameRules.normalize(raw)
        store.saveNickname(clean)
        return NicknameResult.Saved(clean)
    }
}