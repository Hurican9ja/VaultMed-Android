package app.vaultmed.android

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.vaultmed.android.data.SupabaseProvider
import app.vaultmed.android.ui.auth.AccessDeniedScreen
import app.vaultmed.android.ui.auth.BiometricHelper
import app.vaultmed.android.ui.auth.BootScreen
import app.vaultmed.android.ui.auth.FreshInstallIntroScreen
import app.vaultmed.android.ui.auth.LockScreen
import app.vaultmed.android.ui.auth.LoginScreen
import app.vaultmed.android.ui.auth.OrientationScreen
import app.vaultmed.android.ui.main.AuthGate
import app.vaultmed.android.ui.main.MainScreen
import app.vaultmed.android.ui.main.VaultViewModel
import app.vaultmed.android.ui.theme.VaultMedTheme
import app.vaultmed.android.widget.WidgetActions
import app.vaultmed.android.widget.WidgetUpdater
import io.github.jan.supabase.auth.handleDeeplinks

class MainActivity : FragmentActivity() {
    private val viewModel: VaultViewModel by viewModels()
    private var pendingShortcutAction by mutableStateOf<String?>(null)
    private var pendingWidgetRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (SupabaseProvider.isConfigured) {
            runCatching { SupabaseProvider.client.handleDeeplinks(intent) }
        }
        processShareIntent(intent)
        processShortcutIntent(intent)
        processWidgetIntent(intent)

        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = state.prefs.darkTheme ?: systemDark
            val biometricsSupported = remember { BiometricHelper.canAuthenticate(this) }
            var biometricError by remember { mutableStateOf<String?>(null) }
            var startSignupFromTour by remember { mutableStateOf(false) }
            var showTourOverlay by remember { mutableStateOf(false) }

            LaunchedEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                )
            }

            LaunchedEffect(state.prefs.blockScreenshots) {
                if (state.prefs.blockScreenshots) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            LaunchedEffect(pendingShortcutAction, state.gate) {
                val act = pendingShortcutAction ?: return@LaunchedEffect
                if (state.gate != AuthGate.Ready) return@LaunchedEffect
                when (act) {
                    "app.vaultmed.android.SHORTCUT_SCAN" -> viewModel.openAddSheet()
                    "app.vaultmed.android.SHORTCUT_MEDICINES" -> viewModel.openMedicinesSheet(true)
                    "app.vaultmed.android.SHORTCUT_FAMILY" -> {
                        state.snapshot.members.firstOrNull()?.let { viewModel.openDoctorCard(it) }
                    }
                }
                pendingShortcutAction = null
            }

            VaultMedTheme(
                darkTheme = darkTheme,
                largeText = state.prefs.largeText,
                dynamicColor = state.prefs.dynamicColor,
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    when (val gate = state.gate) {
                        AuthGate.Booting -> BootScreen()

                        AuthGate.SignedOut -> {
                            val signedOutStep = when {
                                !state.prefs.hasSeenIntro && !showTourOverlay -> "intro"
                                !state.prefs.hasSeenOrientation || showTourOverlay -> "tour"
                                else -> "login"
                            }
                            AnimatedContent(
                                targetState = signedOutStep,
                                transitionSpec = {
                                    fadeIn(tween(340)) togetherWith fadeOut(tween(240))
                                },
                                label = "signedOutFlow",
                            ) { step ->
                                when (step) {
                                    "intro" -> FreshInstallIntroScreen(
                                        onFinished = viewModel::completeFreshIntro,
                                    )

                                    "tour" -> OrientationScreen(
                                        replayMode = showTourOverlay && state.prefs.hasSeenOrientation,
                                        onCreateAccount = {
                                            startSignupFromTour = true
                                            showTourOverlay = false
                                            viewModel.completeOrientation()
                                        },
                                        onSignIn = {
                                            startSignupFromTour = false
                                            showTourOverlay = false
                                            viewModel.completeOrientation()
                                        },
                                        onSkip = {
                                            showTourOverlay = false
                                            viewModel.completeOrientation()
                                        },
                                    )

                                    else -> LoginScreen(
                                        busy = state.authBusy,
                                        errorMessage = state.authError,
                                        otpSentToEmail = state.otpSentToEmail,
                                        initialSignupMode = startSignupFromTour,
                                        onSendOtp = viewModel::sendEmailOtp,
                                        onVerifyOtp = viewModel::verifyEmailOtp,
                                        onResetOtp = viewModel::resetOtpStep,
                                        onGoogleSignIn = viewModel::signInWithGoogle,
                                        onReplayTour = { showTourOverlay = true },
                                    )
                                }
                            }
                        }

                        is AuthGate.AccessDenied -> AccessDeniedScreen(
                            email = gate.email,
                            isRefreshing = state.isRefreshing,
                            onRetry = viewModel::refreshVault,
                            onSignOut = viewModel::signOut,
                        )

                        AuthGate.Locked -> {
                            LaunchedEffect(Unit) {
                                if (biometricsSupported) {
                                    BiometricHelper.authenticate(
                                        activity = this@MainActivity,
                                        onSuccess = {
                                            biometricError = null
                                            viewModel.onBiometricUnlocked()
                                        },
                                        onError = { biometricError = it },
                                    )
                                } else {
                                    viewModel.onBiometricUnlocked()
                                }
                            }
                            LockScreen(
                                email = state.snapshot.userEmail,
                                errorMessage = biometricError,
                                onUnlockClick = {
                                    biometricError = null
                                    if (biometricsSupported) {
                                        BiometricHelper.authenticate(
                                            activity = this@MainActivity,
                                            onSuccess = { viewModel.onBiometricUnlocked() },
                                            onError = { biometricError = it },
                                        )
                                    } else {
                                        viewModel.onBiometricUnlocked()
                                    }
                                },
                                onSignOut = viewModel::signOut,
                            )
                        }

                        AuthGate.Ready -> MainScreen(
                            state = state,
                            darkTheme = darkTheme,
                            biometricsSupported = biometricsSupported,
                            viewModel = viewModel,
                            pendingWidgetRoute = pendingWidgetRoute,
                            onConsumeWidgetRoute = { pendingWidgetRoute = null },
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppForegrounded()
    }

    override fun onStop() {
        if (!isChangingConfigurations) {
            viewModel.onAppBackgrounded()
        }
        super.onStop()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        WidgetUpdater.refreshAll(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (SupabaseProvider.isConfigured) {
            runCatching { SupabaseProvider.client.handleDeeplinks(intent) }
        }
        processShareIntent(intent)
        processShortcutIntent(intent)
        processWidgetIntent(intent)
    }

    private fun processWidgetIntent(intent: Intent?) {
        val action = intent?.action ?: return
        pendingWidgetRoute = when (action) {
            WidgetActions.ACTION_OPEN_HOME -> "home"
            WidgetActions.ACTION_OPEN_SEARCH -> "search"
            WidgetActions.ACTION_OPEN_STATS -> "stats"
            WidgetActions.ACTION_OPEN_SCAN -> "scan"
            WidgetActions.ACTION_OPEN_UPLOAD -> "upload"
            WidgetActions.ACTION_OPEN_MEDS -> "meds"
            WidgetActions.ACTION_OPEN_DOCTOR -> "doctor"
            WidgetActions.ACTION_OPEN_MEMBER -> intent.getStringExtra(WidgetActions.EXTRA_MEMBER_ID)
                ?.takeIf { it.isNotBlank() }?.let { "member:$it" } ?: "home"
            WidgetActions.ACTION_OPEN_DOC -> intent.getStringExtra(WidgetActions.EXTRA_DOC_ID)
                ?.takeIf { it.isNotBlank() }?.let { "doc:$it" } ?: "home"
            else -> return
        }
    }

    private fun processShortcutIntent(intent: Intent?) {
        val action = intent?.action ?: return
        if (action.startsWith("app.vaultmed.android.SHORTCUT_")) {
            pendingShortcutAction = action
        }
    }

    @Suppress("DEPRECATION")
    private fun processShareIntent(intent: Intent?) {
        intent ?: return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (uri != null) {
                    viewModel.handleSharedUris(this, listOf(uri), intent.type)
                }
            }

            Intent.ACTION_SEND_MULTIPLE -> {
                val uris = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                }
                if (!uris.isNullOrEmpty()) {
                    viewModel.handleSharedUris(this, uris, intent.type)
                }
            }
        }
    }
}
