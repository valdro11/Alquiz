package com.alkostream.alquiz.data.model

import com.google.firebase.firestore.IgnoreExtraProperties

sealed interface LeaderboardScope {
    data object Overall : LeaderboardScope
    data class Category(val categoryId: String) : LeaderboardScope
}

@IgnoreExtraProperties
data class PlayerDoc(
    val nickname: String = "",
    val totalXp: Long = 0L,
    val xpByCategory: Map<String, Long> = emptyMap(),
)

data class LeaderboardEntry(
    val rank: Int,
    val uid: String,
    val nickname: String,
    val xp: Int,
    val isMe: Boolean,
)
