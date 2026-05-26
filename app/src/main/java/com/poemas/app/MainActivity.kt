package com.poemas.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.poemas.app.ui.PoemasApp
import com.poemas.app.ui.PoemasViewModel
import com.poemas.app.ui.PoemasViewModelFactory
import com.poemas.app.ui.theme.PoemasTheme

class MainActivity : ComponentActivity() {

    private val viewModel by viewModels<PoemasViewModel> {
        PoemasViewModelFactory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PoemasTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PoemasApp(viewModel = viewModel)
                }
            }
        }
    }
}
