package com.innout.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.innout.app.security.BiometricLock
import com.innout.app.ui.theme.InNOutTheme

class MainActivity : FragmentActivity() {

    private val vm: MainViewModel by viewModels()

    /** Incremented whenever the launcher shortcut or widget asks for the "add transaction" form. */
    private var addRequest by mutableIntStateOf(0)
    private var isUnlocked by mutableStateOf(false)
    private var lockError by mutableStateOf<String?>(null)
    private var authenticating = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        isUnlocked = !vm.biometricLockEnabled.value
        // Only consume the launch intent on a fresh start; after rotation the action was already handled.
        if (savedInstanceState == null) handleIntent(intent)

        setContent {
            val theme by vm.theme.collectAsStateWithLifecycle()
            val lockEnabled by vm.biometricLockEnabled.collectAsStateWithLifecycle()
            InNOutTheme(theme) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    if (lockEnabled && !isUnlocked) {
                        LockScreen(
                            errorText = lockError,
                            onUnlock = ::promptUnlock,
                        )
                    } else {
                        InNOutApp(vm = vm, addRequest = addRequest)
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (vm.biometricLockEnabled.value && !isUnlocked) {
            promptUnlock()
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && vm.biometricLockEnabled.value) {
            if (vm.suppressLockOnce) {
                vm.suppressLockOnce = false
            } else {
                isUnlocked = false
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun promptUnlock() {
        if (authenticating || isUnlocked) return
        if (!BiometricLock.canAuthenticate(this)) {
            isUnlocked = true
            return
        }
        authenticating = true
        lockError = null
        BiometricLock.authenticate(
            activity = this,
            onSuccess = {
                authenticating = false
                lockError = null
                isUnlocked = true
            },
            onError = { message ->
                authenticating = false
                lockError = message
            },
        )
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == ACTION_ADD_TRANSACTION) {
            addRequest++
            // Clear it so recreating the activity (e.g. rotation) doesn't reopen the form.
            intent.action = null
        }
    }

    companion object {
        const val ACTION_ADD_TRANSACTION = "com.innout.app.ACTION_ADD_TRANSACTION"
    }
}

@Composable
private fun LockScreen(errorText: String?, onUnlock: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp),
        )
        Text("IN N OUT is locked", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = errorText ?: "Unlock with biometrics or device PIN to view your finances.",
            style = MaterialTheme.typography.bodyMedium,
            color = if (errorText != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onUnlock) {
            Text("Unlock")
        }
    }
}
