package com.alkostream.alquiz

import android.app.Application
import com.alkostream.alquiz.ads.AdsController
import com.alkostream.alquiz.ads.RewardedAdManager
import com.alkostream.alquiz.data.auth.AuthManager
import com.alkostream.alquiz.data.auth.ProfileRepository
import com.alkostream.alquiz.data.local.ProfileDataStore
import com.alkostream.alquiz.data.local.ProgressDataStore
import com.alkostream.alquiz.data.repository.LeaderboardRepository
import com.alkostream.alquiz.data.repository.QuizRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AlquizApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var repository: QuizRepository
        private set

    lateinit var profileRepository: ProfileRepository
        private set

    lateinit var leaderboardRepository: LeaderboardRepository
        private set

    lateinit var rewardedAds: RewardedAdManager
        private set

    lateinit var adsController: AdsController
        private set

    override fun onCreate() {
        super.onCreate()
        repository = QuizRepository(this, ProgressDataStore(this))
        profileRepository = ProfileRepository(AuthManager(), ProfileDataStore(this), appScope)
        profileRepository.ensureIdentity()

        rewardedAds = RewardedAdManager(this)
        adsController = AdsController(this, rewardedAds)

        leaderboardRepository = LeaderboardRepository(
            quizRepo = repository,
            profile = profileRepository,
            db = FirebaseFirestore.getInstance(),
            appScope = appScope
        )
        leaderboardRepository.startSync()
    }
}