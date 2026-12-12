package com.alkostream.alquiz.data.model

/** Gjuhët e mbështetura. [code] përputhet me dosjet values-en, values-mk dhe skedarët questions_xx.json */
enum class AppLanguage(val code: String, val nativeName: String) {
    SQ("sq", "Shqip"),
    EN("en", "English"),
    MK("mk", "Македонски");

    companion object {
        /** Kodi i panjohur (p.sh. "fr") kthehet në shqip, njësoj si res/values. */
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: SQ
    }
}