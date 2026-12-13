package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.GamePlayScreen
import com.example.ui.GameViewModel
import com.example.ui.LobbyScreen
import com.example.ui.theme.MorsalinBattleRoyaleTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Immersive game mode hiding system bars gracefully while preserving cutout insets
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())

        setContent {
            MorsalinBattleRoyaleTheme {
                val vm: GameViewModel = viewModel()
                val profile by vm.profile.collectAsState()
                val sim by vm.activeSimulation.collectAsState()

                val activeSim = sim
                if (activeSim == null) {
                    LobbyScreen(profile = profile, viewModel = vm)
                } else {
                    GamePlayScreen(simulation = activeSim, viewModel = vm)
                }
            }
        }
    }
}
