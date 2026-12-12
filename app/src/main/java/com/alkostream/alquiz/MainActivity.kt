package com.alkostream.alquiz

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import com.alkostream.alquiz.data.language.LanguageManager
import com.alkostream.alquiz.navigation.AppRoot
import com.alkostream.alquiz.ui.theme.AlquizTheme

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        LanguageManager.syncWithResources(resources.configuration.locales[0].language)

        // Pëlqimi dhe nisja e reklamave. Nuk shfaq asnjë reklamë, vetëm përgatit SDK-në.
        if (savedInstanceState == null) {
            (application as AlquizApp).adsController.start(this)
        }

        setContent {
            AlquizTheme {
                AppRoot()
            }
        }
    }
}