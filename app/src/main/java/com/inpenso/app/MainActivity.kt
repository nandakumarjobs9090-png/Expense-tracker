package com.inpenso.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.inpenso.app.ui.theme.InpensoTheme

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    /** Incremented whenever the launcher shortcut or widget asks for the "add transaction" form. */
    private var addRequest by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Only consume the launch intent on a fresh start; after rotation the action was already handled.
        if (savedInstanceState == null) handleIntent(intent)

        setContent {
            val theme by vm.theme.collectAsStateWithLifecycle()
            InpensoTheme(theme) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    InpensoApp(vm = vm, addRequest = addRequest)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == ACTION_ADD_TRANSACTION) {
            addRequest++
            // Clear it so recreating the activity (e.g. rotation) doesn't reopen the form.
            intent.action = null
        }
    }

    companion object {
        const val ACTION_ADD_TRANSACTION = "com.inpenso.app.ACTION_ADD_TRANSACTION"
    }
}
