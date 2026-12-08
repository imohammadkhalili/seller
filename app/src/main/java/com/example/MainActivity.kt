package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.PreferencesRepository
import com.example.data.StoreRepository
import com.example.data.firebase.FirebaseAuthRepository
import com.example.data.firebase.FirestoreSyncRepository
import com.example.data.local.NerkhYarDatabase
import com.example.model.ThemeMode
import com.example.ui.NerkhYarApp
import com.example.ui.PricingViewModel
import com.example.ui.theme.NerkhYarTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferencesRepository = PreferencesRepository(applicationContext)
        val database = NerkhYarDatabase.getInstance(applicationContext)
        val storeRepository = StoreRepository(database.storeDao())
        val firebaseAuthRepository = FirebaseAuthRepository(applicationContext)
        val firestoreSyncRepository = FirestoreSyncRepository(
            context = applicationContext,
            authRepository = firebaseAuthRepository
        )

        setContent {
            val pricingViewModel: PricingViewModel = viewModel(
                factory = PricingViewModel.Factory(
                    preferencesRepository = preferencesRepository,
                    storeRepository = storeRepository,
                    firebaseAuthRepository = firebaseAuthRepository,
                    firestoreSyncRepository = firestoreSyncRepository
                )
            )
            val uiState by pricingViewModel.uiState.collectAsStateWithLifecycle()
            val themeMode = uiState.preferences.themeMode
            val accentColor = uiState.preferences.accentColor
            val isDark = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK, ThemeMode.AMOLED_DARK -> true
            }

            LaunchedEffect(Unit) {
                firebaseAuthRepository.attemptSilentSignInIfNeeded(this@MainActivity)
            }

            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
            }

            NerkhYarTheme(
                themeMode = themeMode,
                accentColor = accentColor
            ) {
                NerkhYarApp(
                    viewModel = pricingViewModel,
                    isDarkTheme = isDark
                )
            }
        }
    }
}
