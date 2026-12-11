package com.game.allodds

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.game.allodds.ui.GameScreen
import com.game.allodds.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GameScreen(
                viewModel = viewModel,
                onQuitApp = { finish() }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.tiltSensor.start()
    }

    override fun onPause() {
        super.onPause()
        viewModel.tiltSensor.stop()
    }
}
