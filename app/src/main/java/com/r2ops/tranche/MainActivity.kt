package com.r2ops.tranche

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.r2ops.tranche.ui.components.AppStartupShimmer
import com.r2ops.tranche.ui.components.PulseLogo
import com.r2ops.tranche.ui.components.TactileButton
import com.r2ops.tranche.ui.navigation.AppDeepLink
import com.r2ops.tranche.ui.navigation.TrancheApp
import com.r2ops.tranche.ui.theme.PulseTheme
import com.r2ops.tranche.ui.theme.TrancheTheme

class MainActivity : FragmentActivity() {

    private var sharedSmsText by mutableStateOf<String?>(null)
    private var pendingDeepLink by mutableStateOf<AppDeepLink?>(null)
    private var isUnlocked by mutableStateOf(false)
    private var authErrorText by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        extractSharedText(intent)
        extractDeepLink(intent)

        val appContainer = (application as TrancheApplication).container

        setContent {
            val prefsOrNull by appContainer.preferencesRepository.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = null)

            val prefs = prefsOrNull
            if (prefs == null) {
                TrancheTheme {
                    AppStartupShimmer()
                }
            } else {
                // Toggle FLAG_SECURE dynamically
                LaunchedEffect(prefs.flagSecureEnabled) {
                    if (prefs.flagSecureEnabled) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }

                // Trigger biometric prompt when lock is enabled and app is locked
                LaunchedEffect(prefs.biometricLockEnabled) {
                    if (!prefs.biometricLockEnabled) {
                        isUnlocked = true
                    } else if (!isUnlocked) {
                        launchBiometricPrompt()
                    }
                }

                TrancheTheme(
                    themeMode = prefs.themeMode,
                    dynamicColor = prefs.dynamicColorEnabled,
                    appAccentArgb = prefs.appAccentArgb
                ) {
                    if (prefs.biometricLockEnabled && !isUnlocked) {
                        AppLockScreen(
                            errorText = authErrorText,
                            onUnlockClick = { launchBiometricPrompt() }
                        )
                    } else {
                        TrancheApp(
                            container = appContainer,
                            prefs = prefs,
                            sharedSmsText = sharedSmsText,
                            onConsumeSharedText = { sharedSmsText = null },
                            pendingDeepLink = pendingDeepLink,
                            onConsumeDeepLink = { pendingDeepLink = null }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedText(intent)
        extractDeepLink(intent)
    }

    private fun extractDeepLink(intent: Intent?) {
        AppDeepLink.fromIntent(intent)?.let { deepLink ->
            pendingDeepLink = deepLink
        }
    }

    private fun extractSharedText(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!text.isNullOrBlank()) {
                sharedSmsText = text
            }
        }
    }

    private fun launchBiometricPrompt() {
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        val manager = BiometricManager.from(this)
        if (manager.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            // No screen lock / biometric enrolled on device
            isUnlocked = true
            return
        }

        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    authErrorText = null
                    isUnlocked = true
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    authErrorText = errString.toString()
                }
            }
        )

        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.lock_prompt_title))
            .setSubtitle(getString(R.string.lock_prompt_subtitle))
            .setAllowedAuthenticators(authenticators)
            .build()

        prompt.authenticate(info)
    }
}

@Composable
private fun AppLockScreen(
    errorText: String?,
    onUnlockClick: () -> Unit
) {
    val pulseColors = PulseTheme.colors
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = pulseColors.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            PulseLogo(size = 68.dp)
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.lock_screen_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.lock_screen_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (!errorText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            TactileButton(
                onClick = onUnlockClick,
                containerColor = pulseColors.yellow,
                contentColor = pulseColors.onFabContainer,
                cornerRadius = 14.dp,
                shadowOffset = 3.dp,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Fingerprint,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = stringResource(R.string.lock_screen_cta),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
