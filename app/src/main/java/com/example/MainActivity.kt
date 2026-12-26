package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.PhantomAppShell
import com.example.ui.PhantomViewModel
import com.example.ui.theme.PhantomSpaceTheme

class MainActivity : ComponentActivity() {
    private val viewModel: PhantomViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            PhantomSpaceTheme(darkTheme = settings.darkTheme) {
                PhantomAppShell(viewModel = viewModel)
            }
        }
    }
}
