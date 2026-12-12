package com.alkostream.alquiz.ads

import android.app.Activity
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Pëlqimi (UMP) + nisja e SDK-së së reklamave.
 * Rregulli: asnjë reklamë nuk kërkohet para se Google të konfirmojë që lejohet (canRequestAds).
 */
class AdsController(
    private val appContext: Context,
    private val rewarded: RewardedAdManager
) {
    companion object {
        /** VETËM PËR TESTIM: true = simulon përdorues në Evropë që të shfaqet dritarja. Kthejeni në false para publikimit. */
        private const val DEBUG_FORCE_EEA = false

        /** ID-ja e pajisjes sate (del te Logcat kur DEBUG_FORCE_EEA = true). */
        private val TEST_DEVICE_HASHED_IDS: List<String> = emptyList()
    }

    private val info: ConsentInformation = UserMessagingPlatform.getConsentInformation(appContext)
    private val started = AtomicBoolean(false)
    @Volatile private var sdkReady = false

    private val _privacyOptionsRequired = MutableStateFlow(false)
    /** true = ekrani i lëmive shfaq butonin "Opsionet e privatësisë". */
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    private fun isDebuggable() =
        (appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    /** Thirret një herë në hapjen e aplikacionit, nga MainActivity. */
    fun start(activity: Activity) {
        if (!AdIds.ADS_ENABLED) {
            rewarded.enabled = false
            _privacyOptionsRequired.value = false
            return
        }
        val params = ConsentRequestParameters.Builder()
        if (isDebuggable() && DEBUG_FORCE_EEA) {
            val debug = ConsentDebugSettings.Builder(activity)
                .setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
            TEST_DEVICE_HASHED_IDS.forEach { debug.addTestDeviceHashedId(it) }
            params.setConsentDebugSettings(debug.build())
        }

        info.requestConsentInfoUpdate(
            activity,
            params.build(),
            {
                // Shfaq dritaren vetëm nëse kërkohet
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                    if (error != null) Log.w("ALQUIZ", "Dritarja e pëlqimit: ${error.message}")
                    refresh()
                }
            },
            { error ->
                Log.w("ALQUIZ", "Pëlqimi nuk u kontrollua: ${error.message}")
                refresh()
            }
        )

        // Pëlqimi mund të jetë dhënë në një sesion të mëparshëm: mos e prit rrjetin
        refresh()
    }

    /** Hap dritaren ku përdoruesi e ndryshon pëlqimin. */
    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
            if (error != null) Log.w("ALQUIZ", "Opsionet e privatësisë: ${error.message}")
            refresh()
        }
    }

    /** Vetëm për testim: fshin pëlqimin e ruajtur që dritarja të dalë përsëri. */
    fun resetConsentForTesting() {
        if (isDebuggable()) info.reset()
    }

    private fun refresh() {
        if (!AdIds.ADS_ENABLED) return
        _privacyOptionsRequired.value = info.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

        val can = info.canRequestAds()
        rewarded.enabled = can && sdkReady
        if (can) startSdk()

        Log.d(
            "ALQUIZ",
            "Reklamat: canRequestAds=${info.canRequestAds()}, consentStatus=${info.consentStatus}, " +
                    "sdkReady=$sdkReady, enabled=${rewarded.enabled}"
        )
    }

    private fun startSdk() {
        if (!started.compareAndSet(false, true)) return
        Thread {
            MobileAds.initialize(appContext) {
                sdkReady = true
                Handler(Looper.getMainLooper()).post {
                    rewarded.enabled = info.canRequestAds()
                    rewarded.preload()
                    Log.d("ALQUIZ", "Reklamat u nisën (lejohen: ${rewarded.enabled})")
                }
            }
        }.start()
    }
}