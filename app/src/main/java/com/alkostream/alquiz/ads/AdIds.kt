package com.alkostream.alquiz.ads

/**
 * ID-të e njësive reklamuese.
 * TANI: ID-të provë të Google (nuk sjellin të ardhura, nuk rrezikojnë llogarinë).
 * Hapi 5: i zëvendësojmë me ID-të e vërteta nga AdMob.
 */
object AdIds {
    /** false = pa reklama (APK për faqe web dhe dyqane pa AdMob). true = versioni për Google Play. */
    const val ADS_ENABLED = false

    const val REWARDED = "ca-app-pub-3940256099942544/5224354917"
    const val INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712"
}