package com.devvault.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.devvault.presentation.components.ErrorNotice
import com.devvault.presentation.theme.ThemeViewModel
import com.devvault.app.navigation.DevVaultNavigation
import com.devvault.presentation.theme.DevVaultTheme

class MainActivity : ComponentActivity() {
    private var shareQueue by mutableStateOf<List<SharedLink>>(emptyList())
    private val pendingShare: SharedLink? get() = shareQueue.firstOrNull()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A restored editor already owns the original intent. Only restore an unconsumed request.
        shareQueue = if (savedInstanceState == null) listOfNotNull(intent.toSharedLink()) else {
            val queue = savedInstanceState.getBundle("shareQueue")
            if (queue == null) emptyList() else (0 until queue.getInt("count")).mapNotNull {
                queue.getBundle(it.toString())?.let(SharedLink::fromBundle)
            }
        }
        setContent {
            val theme: ThemeViewModel = viewModel(factory = viewModelFactory { initializer {
                ThemeViewModel((application as DevVaultApp).container.settingsRepository)
            } })
            val mode by theme.mode.collectAsState()
            val themeError by theme.error.collectAsState()
            DevVaultTheme(mode) {
                val background = MaterialTheme.colorScheme.background
                SideEffect {
                    window.statusBarColor = background.toArgb()
                    window.navigationBarColor = background.toArgb()
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = background.luminance() > 0.5f
                        isAppearanceLightNavigationBars = background.luminance() > 0.5f
                    }
                }
                Surface {
                    Column {
                        themeError?.let { ErrorNotice(it, theme::retry) }
                        DevVaultNavigation(pendingShare, mode, theme::select) { id ->
                            shareQueue = shareQueue.filterNot { it.id == id }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.toSharedLink()?.let { shareQueue = shareQueue + it }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBundle("shareQueue", Bundle().apply {
            putInt("count", shareQueue.size)
            shareQueue.forEachIndexed { index, share -> putBundle(index.toString(), share.toBundle()) }
        })
        super.onSaveInstanceState(outState)
    }
}
