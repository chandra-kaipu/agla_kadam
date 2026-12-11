package com.aglakadam.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.aglakadam.app.ui.AglaKadamAppViewModel
import com.aglakadam.app.ui.AglaKadamNavHost

class MainActivity : ComponentActivity() {
    private val viewModel: AglaKadamAppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AglaKadamNavHost(
                viewModel = viewModel,
                onCounterModeWindowUpdate = { brightAndAwake ->
                    val params = window.attributes
                    if (brightAndAwake) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        params.screenBrightness = 0.95f
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        params.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                    }
                    window.attributes = params
                }
            )
        }
    }
}
