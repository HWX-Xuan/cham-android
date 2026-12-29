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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.hwx_xuan.cham.ui.AppViewModel
import io.github.hwx_xuan.cham.ui.CountrySheet
import io.github.hwx_xuan.cham.ui.HomeScreen
import io.github.hwx_xuan.cham.ui.MessageAction
import io.github.hwx_xuan.cham.ui.Screen
import io.github.hwx_xuan.cham.ui.SettingsScreen
import io.github.hwx_xuan.cham.ui.components.openSystemLanguageSettings
import io.github.hwx_xuan.cham.ui.theme.ChamTheme
import io.github.hwx_xuan.cham.service.ChamService
import android.content.res.Configuration
import java.util.Locale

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

    ProvideAppLanguage(state.settings.languageMode) {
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

        LaunchedEffect(state.ready, state.settings.keepNotification, state.settings.autoSwitch) {
            if (state.ready && (state.settings.keepNotification || state.settings.autoSwitch)) {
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
                    MessageAction.OPEN_LANGUAGE_SETTINGS -> openSystemLanguageSettings(context)

                    MessageAction.NONE -> Unit
                }
            }
            vm.dismissMessage()
        }

        Scaffold(
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface,
            snackbarHost = {
                SnackbarHost(snackbar) { data ->
                    androidx.compose.material3.Snackbar(
                        snackbarData = data,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                    )
                }
            },
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                AnimatedContent(
                    targetState = state.screen,
                    transitionSpec = {
                        val enter = fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 14 }
                        val exit = fadeOut(tween(150)) + slideOutHorizontally(tween(260)) { -it / 14 }
                        enter togetherWith exit
                    },
                    label = "screen",
                ) { screen ->
                    when (screen) {
                        Screen.HOME -> HomeScreen(state, vm)
                        Screen.SETTINGS -> SettingsScreen(state, vm)
                    }
                }

                if (state.selected != null) {
                    CountrySheet(state, vm, snackbar)
                }
            }
        }
    }

    }
    BackHandler(enabled = state.screen == Screen.SETTINGS) { vm.openHome() }
    BackHandler(enabled = state.selected != null) { vm.dismissSelection() }
}

@Composable
private fun ProvideAppLanguage(mode: String, content: @Composable () -> Unit) {
    val context = LocalContext.current
    if (mode != "zh" && mode != "en") {
        content()
        return
    }
    val locale = remember(mode) { Locale.forLanguageTag(if (mode == "zh") "zh-Hans-CN" else "en") }
    val config = remember(mode, context) {
        Configuration(context.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
    }
    val localized = remember(mode, context) { context.createConfigurationContext(config) }
    // Overriding LocalContext detaches the activity-scoped owners that Compose
    // derives from it, so hand the real ones through explicitly.
    val resultRegistry = LocalActivityResultRegistryOwner.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val viewModelStoreOwner = LocalViewModelStoreOwner.current
    CompositionLocalProvider(
        LocalContext provides localized,
        LocalConfiguration provides config,
        LocalActivityResultRegistryOwner provides requireNotNull(resultRegistry),
        LocalLifecycleOwner provides lifecycleOwner,
        LocalViewModelStoreOwner provides requireNotNull(viewModelStoreOwner),
        content = content,
    )
}
