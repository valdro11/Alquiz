package com.alkostream.alquiz.data.model

import java.util.Locale
import kotlin.random.Random

enum class NicknameError { TOO_SHORT, TOO_LONG, INVALID_CHARS, NOT_ALLOWED }

sealed interface NicknameResult {
    data class Saved(val nickname: String) : NicknameResult
    data class Invalid(val error: NicknameError) : NicknameResult
}

/**
 * Rregullat e nofkës. Gabimet kthehen si kode (jo tekste), që ndërfaqja t'i përkthejë në sq/en/mk.
 */
object NicknameRules {
    const val MIN_LENGTH = 3
    const val MAX_LENGTH = 16

    // Shkronja (përfshirë ë, ç dhe cirilike), numra, _ . -  (pa hapësira)
    private val ALLOWED = Regex("^[\\p{L}\\p{N}_.\\-]+$")

    // Emra që mund të përdoren për t'u dukur si administrator
    private val RESERVED = setOf("admin", "administrator", "moderator", "alquiz", "support", "system")

    // Shto këtu pjesë fjalësh të papërshtatshme në gjuhët e tua (me shkronja të vogla).
    // Lista i përket vendimit tënd; filtri bazik nuk zëvendëson raportimin/moderimin.
    private val BLOCKED_PARTS: Set<String> = emptySet()

    /** Heq hapësirat anash. */
    fun normalize(raw: String): String = raw.trim()

    /** Kthen null nëse nofka është e vlefshme, përndryshe gabimin. */
    fun validate(raw: String): NicknameError? {
        val name = normalize(raw)
        val length = name.codePointCount(0, name.length)
        if (length < MIN_LENGTH) return NicknameError.TOO_SHORT
        if (length > MAX_LENGTH) return NicknameError.TOO_LONG
        if (!ALLOWED.matches(name)) return NicknameError.INVALID_CHARS

        val lower = name.lowercase(Locale.ROOT)
        if (lower in RESERVED) return NicknameError.NOT_ALLOWED
        if (BLOCKED_PARTS.any { it in lower }) return NicknameError.NOT_ALLOWED
        return null
    }

    /** Nofkë e sugjeruar, p.sh. "Lojtari4821". */
    fun suggest(): String = "Lojtari" + Random.nextInt(1000, 10000)
}