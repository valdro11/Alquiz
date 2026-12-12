package com.alkostream.alquiz.data.language

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.alkostream.alquiz.data.model.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Mban gjuhën aktuale të aplikacionit. Ruajtjen e bën AppCompat,
 * ndërsa ky objekt u jep ViewModel-eve një Flow për t'u rindërtuar kur ndryshon gjuha.
 */
object LanguageManager {

    private val _current = MutableStateFlow(AppLanguage.SQ)
    val current: StateFlow<AppLanguage> = _current.asStateFlow()

    /** Thirret nga MainActivity me gjuhën që po përdorin vërtet burimet. */
    fun syncWithResources(languageCode: String?) {
        _current.value = AppLanguage.fromCode(languageCode)
    }

    /** Ndërron gjuhën dhe e ruan. AppCompat e rikrijon aktivitetin automatikisht. */
    fun set(language: AppLanguage) {
        if (_current.value == language) return
        _current.value = language
        AppCompatDelegate.setApplicationLocales(
            LocaleListCompat.forLanguageTags(language.code)
        )
    }
}