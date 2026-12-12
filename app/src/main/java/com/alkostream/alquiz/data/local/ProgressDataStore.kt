package com.alkostream.alquiz.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.alkostream.alquiz.data.model.CategoryProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "alquiz_progress")

class ProgressDataStore(private val context: Context) {

    private fun xpKey(id: String) = intPreferencesKey("xp_$id")
    private fun unlockedKey(id: String) = intPreferencesKey("unlocked_$id")
    private fun completedKey(id: String) = stringSetPreferencesKey("completed_$id")

    /** XP-ja më e mirë e fituar ndonjëherë në një nivel të caktuar. */
    private fun bestXpKey(id: String, level: Int) = intPreferencesKey("bestxp_${id}_$level")

    private fun Preferences.toProgress(id: String) = CategoryProgress(
        categoryId = id,
        xp = this[xpKey(id)] ?: 0,
        unlockedLevel = this[unlockedKey(id)] ?: 1,
        completedLevels = (this[completedKey(id)] ?: emptySet()).mapNotNull { it.toIntOrNull() }.toSet()
    )

    /** Progresi i të gjitha kategorive, përditësohet automatikisht kur ndryshon diçka. */
    fun observeProgress(categoryIds: List<String>): Flow<Map<String, CategoryProgress>> =
        context.dataStore.data.map { prefs ->
            categoryIds.associateWith { prefs.toProgress(it) }
        }

    /**
     * Ruan rezultatin e një niveli dhe kthen XP-në që u SHTUA vërtet.
     *
     * Rregulli: shtohet vetëm përmirësimi mbi rezultatin më të mirë të këtij niveli.
     * Nivelet e kaluara para këtij rregulli (pa rezultat të ruajtur) nuk japin më XP.
     * Niveli zhbllokohet vetëm nëse [passed] = true.
     */
    suspend fun saveLevelResult(
        categoryId: String,
        level: Int,
        xpEarned: Int,
        passed: Boolean,
        maxLevel: Int
    ): Int {
        var awarded = 0
        context.dataStore.edit { prefs ->
            val current = prefs.toProgress(categoryId)

            val storedBest = prefs[bestXpKey(categoryId, level)]
            val best = storedBest
                ?: if (level in current.completedLevels) Int.MAX_VALUE else 0

            awarded = (xpEarned - best).coerceAtLeast(0)
            if (awarded > 0) {
                prefs[xpKey(categoryId)] = current.xp + awarded
                prefs[bestXpKey(categoryId, level)] = xpEarned
            }

            if (passed) {
                prefs[completedKey(categoryId)] =
                    (current.completedLevels + level).map { it.toString() }.toSet()
                prefs[unlockedKey(categoryId)] =
                    maxOf(current.unlockedLevel, minOf(level + 1, maxLevel))
            }
        }
        return awarded
    }

    /** Fshin gjithçka (për testim). */
    suspend fun resetAll() {
        context.dataStore.edit { it.clear() }
    }
}