package io.github.hwx_xuan.cham

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.hwx_xuan.cham.ui.AppViewModel
import io.github.hwx_xuan.cham.ui.CountrySheet
import io.github.hwx_xuan.cham.ui.HomeScreen
import io.github.hwx_xuan.cham.ui.MessageAction
import io.github.hwx_xuan.cham.ui.Screen
import io.github.hwx_xuan.cham.ui.SettingsScreen
import io.github.hwx_xuan.cham.ui.theme.ChamTheme
import io.github.hwx_xuan.cham.service.ChamService

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { ChamApp() }
    }
}

@Composable
private fun ChamApp(vm: AppViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }

    ChamTheme(mode = state.settings.themeMode) {
        val notificationPermission = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { /* the service still shows its notification on pre-13 devices */ }

        LaunchedEffect(Unit) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        LaunchedEffect(state.ready, state.settings.keepNotification) {
            if (state.ready && state.settings.keepNotification) {
                ChamService.start(context)
            }
        }

        LaunchedEffect(state.message) {
            val message = state.message ?: return@LaunchedEffect
            val result = snackbar.showSnackbar(
                message = context.getString(message.text, *message.args.toTypedArray()),
                actionLabel = when (message.action) {
                    MessageAction.NONE -> null
                    MessageAction.OPEN_SETTINGS -> context.getString(R.string.settings_title)
                    MessageAction.OPEN_LANGUAGE_SETTINGS -> context.getString(R.string.open_language_settings)
                },
                duration = SnackbarDuration.Short,
                withDismissAction = true,
            )
            if (result == SnackbarResult.ActionPerformed) {
                when (message.action) {
                    MessageAction.OPEN_SETTINGS -> vm.openSettings()
                    MessageAction.OPEN_LANGUAGE_SETTINGS -> runCatching {
                        context.startActivity(Intent(Settings.ACTION_LOCALE_SETTINGS))
                    }

                    MessageAction.NONE -> Unit
                }
            }
            vm.dismissMessage()
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                when (state.screen) {
                    Screen.HOME -> HomeScreen(state, vm)
                    Screen.SETTINGS -> SettingsScreen(state, vm)
                }

                if (state.selected != null) {
                    CountrySheet(state, vm, snackbar)
                }
            }
        }
    }

    BackHandler(enabled = state.screen == Screen.SETTINGS) { vm.openHome() }
    BackHandler(enabled = state.selected != null) { vm.dismissSelection() }
}
