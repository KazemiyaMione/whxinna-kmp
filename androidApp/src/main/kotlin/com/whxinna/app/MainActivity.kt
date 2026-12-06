package com.whxinna.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import com.whxinna.app.ble.WhxinnaBleManager
import com.whxinna.app.data.AndroidSessionStore
import com.whxinna.app.ui.WhxinnaApp
import com.whxinna.app.ui.theme.WhxinnaTheme
import com.whxinna.app.viewmodel.WhxinnaViewModel

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: WhxinnaViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val sessionStore = AndroidSessionStore(applicationContext)
        val bleManager = WhxinnaBleManager(applicationContext)
        val factory = WhxinnaViewModel.Factory(
            sessionStore = sessionStore,
            bleManager = bleManager,
        )
        viewModel = ViewModelProvider(this, factory)[WhxinnaViewModel::class.java]

        setContent {
            var themeConfig by remember { mutableStateOf(sessionStore.themeConfig) }
            WhxinnaTheme(config = themeConfig) {
                WhxinnaApp(
                    viewModel = viewModel,
                    themeConfig = themeConfig,
                    onThemeConfigChange = { updated ->
                        themeConfig = updated
                        sessionStore.themeConfig = updated
                    },
                )
            }
        }
    }
}
