package com.alkostream.alquiz.data.repository

import android.util.Log
import com.alkostream.alquiz.data.auth.ProfileRepository
import com.alkostream.alquiz.data.model.LeaderboardEntry
import com.alkostream.alquiz.data.model.LeaderboardScope
import com.alkostream.alquiz.data.model.NicknameRules
import com.alkostream.alquiz.data.model.PlayerDoc
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.cancellation.CancellationException

/** Rezultati që merr ndërfaqja: rreshtat, nëse vijnë nga cache (offline), dhe nëse pati gabim. */
data class LeaderboardResult(
    val entries: List<LeaderboardEntry> = emptyList(),
    val fromCache: Boolean = false,
    val error: Boolean = false
)

class LeaderboardRepository(
    private val quizRepo: QuizRepository,
    private val profile: ProfileRepository,
    private val db: FirebaseFirestore,
    private val appScope: CoroutineScope
) {
    private val players get() = db.collection("players")

    private data class SyncSnapshot(
        val uid: String,
        val nickname: String,
        val total: Long,
        val byCategory: Map<String, Long>
    )

    // ------------------------------------------------------------------
    // 1) SINKRONIZIMI: progresi lokal (DataStore)  ->  Firestore
    // ------------------------------------------------------------------

    @OptIn(FlowPreview::class)
    fun startSync() {
        appScope.launch {
            combine(
                profile.uid.filterNotNull(),
                profile.nickname.filterNotNull(),
                quizRepo.observeProgress()
            ) { uid, nickname, progress ->
                val byCategory = progress
                    .mapValues { it.value.xp.toLong() }
                    .filterValues { it > 0 }
                SyncSnapshot(uid, nickname, byCategory.values.sum(), byCategory)
            }
                .distinctUntilChanged()
                .debounce(1_500)
                .catch { Log.e("ALQUIZ", "Sinkronizimi u ndal: ${it.message}") }
                .collect { push(it) }
        }
    }

    private fun push(s: SyncSnapshot) {
        val nickError = NicknameRules.validate(s.nickname)
        Log.d(
            "ALQUIZ",
            "Sinkronizim: uid=${s.uid.take(6)}… nofka='${s.nickname}' totalXp=${s.total} gabimNofke=$nickError"
        )
        if (nickError != null) return
        if (s.total <= 0L) return   // lojtarët pa XP nuk dërgohen

        val data = hashMapOf<String, Any>(
            "nickname" to s.nickname,
            "totalXp" to s.total,
            "xpByCategory" to s.byCategory,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        // Pa await: offline shkrimi futet në radhë dhe dërgohet kur kthehet interneti.
        players.document(s.uid).set(data, SetOptions.merge())
            .addOnSuccessListener { Log.d("ALQUIZ", "Sinkronizimi OK (${s.total} XP)") }
            .addOnFailureListener { Log.e("ALQUIZ", "Sinkronizimi DËSHTOI: ${it.message}") }
    }

    // ------------------------------------------------------------------
    // 2) PYETJET E RENDITJES
    // ------------------------------------------------------------------

    private fun greaterThan(board: LeaderboardScope, value: Number): Query = when (board) {
        LeaderboardScope.Overall -> players.whereGreaterThan("totalXp", value)
        is LeaderboardScope.Category ->
            players.whereGreaterThan(FieldPath.of("xpByCategory", board.categoryId), value)
    }

    private fun orderedQuery(board: LeaderboardScope): Query = when (board) {
        LeaderboardScope.Overall ->
            players.whereGreaterThan("totalXp", 0).orderBy("totalXp", Query.Direction.DESCENDING)
        is LeaderboardScope.Category -> {
            val f = FieldPath.of("xpByCategory", board.categoryId)
            players.whereGreaterThan(f, 0).orderBy(f, Query.Direction.DESCENDING)
        }
    }

    private fun xpFor(board: LeaderboardScope, p: PlayerDoc): Int = when (board) {
        LeaderboardScope.Overall -> p.totalXp
        is LeaderboardScope.Category -> p.xpByCategory[board.categoryId] ?: 0L
    }.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()

    // ------------------------------------------------------------------
    // 3) LEXIMI: tabela live
    // ------------------------------------------------------------------

    /** Dëgjuesi i Firestore. Në gabim e mbyll rrjedhën me atë gabim, që ta provojë sërish funksioni poshtë. */
    private fun listen(board: LeaderboardScope, limit: Long): Flow<LeaderboardResult> = callbackFlow {
        val registration = orderedQuery(board).limit(limit)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snap, error ->
                if (error != null || snap == null) {
                    Log.w("ALQUIZ", "Leximi i tabelës dështoi: ${error?.code} ${error?.message}")
                    close(error ?: IllegalStateException("Snapshot bosh"))
                    return@addSnapshotListener
                }

                val myUid = profile.uid.value
                var lastXp = -1
                var lastRank = 0
                val entries = snap.documents.mapIndexedNotNull { index, d ->
                    val p = d.toObject(PlayerDoc::class.java) ?: return@mapIndexedNotNull null
                    val xp = xpFor(board, p)
                    val rank = if (xp == lastXp) lastRank else index + 1   // barazim = i njëjti vend
                    lastXp = xp
                    lastRank = rank
                    LeaderboardEntry(
                        rank = rank,
                        uid = d.id,
                        nickname = p.nickname.ifBlank { "?" }.take(NicknameRules.MAX_LENGTH),
                        xp = xp,
                        isMe = d.id == myUid
                    )
                }
                Log.d(
                    "ALQUIZ",
                    "Tabela: ${entries.size} rreshta nga ${snap.size()} dokumente (cache=${snap.metadata.isFromCache})"
                )
                trySend(LeaderboardResult(entries, fromCache = snap.metadata.isFromCache))
            }
        awaitClose { registration.remove() }
    }

    /**
     * Tabela live: pret hyrjen anonime dhe, pas një gabimi, provon sërish
     * vetë (2s, 4s, 6s ... deri në 15s), pa e rihapur ekranin.
     */
    fun observeLeaderboard(board: LeaderboardScope, limit: Long = 50): Flow<LeaderboardResult> = flow {
        profile.uid.filterNotNull().first()
        var attempt = 0
        while (true) {
            var failed = false
            emitAll(
                listen(board, limit).catch {
                    failed = true
                    emit(LeaderboardResult(error = true))
                }
            )
            if (!failed) return@flow
            attempt++
            delay(minOf(2_000L * attempt, 15_000L))
        }
    }

    /**
     * Vendi yt kur nuk je mes rreshtave të shfaqur: numri i lojtarëve me më shumë XP + 1.
     * Kthen null offline ose nëse dështon (ndërfaqja e fsheh rreshtin).
     */
    suspend fun fetchMyRank(board: LeaderboardScope, myXp: Int): Int? {
        if (myXp <= 0) return null
        return try {
            val ahead = greaterThan(board, myXp).count().get(AggregateSource.SERVER).await().count
            (ahead + 1).toInt()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }
}