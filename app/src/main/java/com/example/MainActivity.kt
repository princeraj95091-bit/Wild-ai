package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.PlaceholderAiRepository
import com.example.data.PreferencesRepository
import com.example.data.WildRepository
import com.example.data.local.WildDatabase
import com.example.ui.WildApp
import com.example.ui.WildViewModel
import com.example.ui.WildViewModelFactory
import com.example.ui.theme.WildAiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = WildDatabase.getInstance(applicationContext)
        val repository = WildRepository(db.wildDao())
        val aiRepository = PlaceholderAiRepository()
        val preferencesRepository = PreferencesRepository(applicationContext)
        val factory = WildViewModelFactory(
            repository = repository,
            aiRepository = aiRepository,
            preferencesRepository = preferencesRepository
        )

        setContent {
            val viewModel: WildViewModel = viewModel(factory = factory)
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()

            WildAiTheme(themeMode = preferences.themeMode) {
                WildApp(viewModel = viewModel)
            }
        }
    }
}
