package com.alkostream.alquiz.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

/** Ngarkon paraprakisht një reklamë me shpërblim dhe e shfaq kur kërkohet. Thirret vetëm nga threadi kryesor. */
class RewardedAdManager(private val appContext: Context) {

    companion object {
        /** Nëse reklama nuk është e disponueshme, përdoruesi e merr shpërblimin falas. */
        const val GRANT_WHEN_UNAVAILABLE = false
    }

    @Volatile
    var enabled: Boolean = false
    val isReady: Boolean get() = enabled && ad != null

    private var ad: RewardedAd? = null
    private var loading = false

    fun preload() {
        Log.d("ALQUIZ", "preload(): enabled=$enabled, ngarkuar=${ad != null}, duke_ngarkuar=$loading")
        if (!enabled || ad != null || loading) return
        loading = true
        RewardedAd.load(
            appContext,
            AdIds.REWARDED,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(loaded: RewardedAd) {
                    ad = loaded
                    loading = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    ad = null
                    loading = false
                    Log.d("ALQUIZ", "Reklama dështoi: ${error.code} ${error.message}")
                }
            }
        )
    }

    /**
     * [onRewarded]: përdoruesi e pa videon deri në fund (thirret pasi të mbyllet reklama).
     * [onUnavailable]: nuk kishte reklamë ose nuk u shfaq dot.
     * [onFinished]: thirret gjithmonë në fund, për çdo rast.
     */
    fun show(
        activity: Activity,
        onRewarded: () -> Unit,
        onUnavailable: () -> Unit,
        onFinished: () -> Unit
    ) {
        val current = ad
        if (current == null) {
            preload()
            onUnavailable()
            onFinished()
            return
        }
        var rewarded = false
        current.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                ad = null
                preload()
                if (rewarded) onRewarded()
                onFinished()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                ad = null
                preload()
                onUnavailable()
                onFinished()
            }
        }
        current.show(activity) { rewarded = true }
    }
}
