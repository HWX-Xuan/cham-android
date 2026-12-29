package io.github.hwx_xuan.cham.service

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import io.github.hwx_xuan.cham.R
import io.github.hwx_xuan.cham.container
import io.github.hwx_xuan.cham.core.settings.SwitchSource
import java.util.Locale
import kotlinx.coroutines.launch

/**
 * Invisible entry point behind the app-icon shortcuts: applies the requested
 * country and finishes, so the launcher never flashes a window.
 */
class ShortcutSwitchActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val code = intent?.getStringExtra(ShortcutPublisher.EXTRA_COUNTRY)
        val container = application.container
        val country = code?.let { container.catalog.find(it) }

        if (country == null) {
            finish()
            return
        }

        val appLang = when (runCatching { container.settings.load().languageMode }.getOrDefault("system")) {
            "zh" -> "zh"
            "en" -> "en"
            else -> Locale.getDefault().language
        }
        val name = country.displayName(appLang)
        lifecycleScope.launch {
            val result = runCatching {
                SwitchEngine(container).applyCountry(country, source = SwitchSource.SHORTCUT)
            }.getOrNull()

            val message = when (result) {
                is QuickResult.Switched -> getString(R.string.shortcut_switched, name)
                is QuickResult.AskBeforeSwitch -> getString(R.string.notification_ask_switch, name)
                QuickResult.NoBackend -> getString(R.string.apply_needs_backend)
                is QuickResult.Failed -> getString(R.string.apply_failed, result.reason)
                is QuickResult.NeedsChoice -> getString(R.string.detect_conflict, result.consensus.candidates.size)
                QuickResult.Unchanged -> getString(R.string.shortcut_switched, name)
                null -> getString(R.string.apply_needs_backend)
            }
            Toast.makeText(this@ShortcutSwitchActivity, message, Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
