package com.alkostream.alquiz.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alkostream.alquiz.AlquizApp
import com.alkostream.alquiz.ui.nickname.NicknameScreen
import com.alkostream.alquiz.ui.theme.BgDeep
import com.alkostream.alquiz.ui.theme.NeonPurple
import kotlinx.coroutines.flow.map

@Composable
fun AppRoot() {
    val profile = (LocalContext.current.applicationContext as AlquizApp).profileRepository

    // null = po ngarkohet, "" = nuk ka nofkë ende, tjetër = nofka e ruajtur
    val nicknameFlow = remember(profile) { profile.nickname.map { it ?: "" } }
    val nickname by nicknameFlow.collectAsStateWithLifecycle<String?>(initialValue = null)

    when (nickname) {
        null -> Box(Modifier.fillMaxSize().background(BgDeep), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = NeonPurple)
        }
        "" -> NicknameScreen()
        else -> AppNavigation()
    }
}