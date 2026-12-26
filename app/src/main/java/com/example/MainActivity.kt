package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.preferences.QuickoraPreferencesRepository
import com.example.ui.QuickoraApp
import com.example.ui.theme.QuickoraTheme
import com.example.ui.viewmodel.QuickoraViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val preferencesRepository = QuickoraPreferencesRepository(applicationContext)
        val viewModel = ViewModelProvider(
            this,
            QuickoraViewModel.Factory(preferencesRepository),
        )[QuickoraViewModel::class.java]

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            QuickoraTheme(themeMode = uiState.themeMode) {
                QuickoraApp(viewModel = viewModel)
            }
        }
    }
}
