package com.alkostream.alquiz.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.profileStore: DataStore<Preferences> by preferencesDataStore(name = "alquiz_profile")

class ProfileDataStore(private val context: Context) {

    private val nicknameKey = stringPreferencesKey("nickname")

    /** null = përdoruesi nuk ka zgjedhur ende nofkë. */
    val nickname: Flow<String?> = context.profileStore.data.map { it[nicknameKey] }

    suspend fun saveNickname(nickname: String) {
        context.profileStore.edit { it[nicknameKey] = nickname }
    }
}