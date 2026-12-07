package com.burhan.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.burhan.app.ui.BurhanRoot
import com.burhan.app.ui.app.AppViewModel
import com.burhan.app.ui.app.BurhanViewModelFactory
import com.burhan.app.ui.theme.BurhanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as BurhanApp).container
        setContent {
            val factory = remember { BurhanViewModelFactory(container) }
            val appViewModel: AppViewModel = viewModel(factory = factory)
            val themeMode by appViewModel.themeMode.collectAsStateWithLifecycle()
            BurhanTheme(themeMode = themeMode) {
                BurhanRoot(appViewModel = appViewModel, factory = factory)
            }
        }
    }
}
