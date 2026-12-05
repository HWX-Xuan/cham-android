package io.github.hwx_xuan.cham.service

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import io.github.hwx_xuan.cham.R
import io.github.hwx_xuan.cham.container
import java.util.Locale

/**
 * Publishes one app-icon shortcut per favourite country, so a long press on the
 * launcher icon offers "switch to X" directly. The number of shortcuts follows
 * the user setting (1..5).
 *
 * Uses the framework [ShortcutManager] with pushDynamicShortcuts, which keeps
 * frequently refreshed lists working without the setDynamicShortcuts quota.
 */
object ShortcutPublisher {

    const val ACTION_SWITCH = "io.github.hwx_xuan.cham.action.SWITCH_COUNTRY"
    const val EXTRA_COUNTRY = "country"

    fun sync(context: Context) {
        val app = context.applicationContext
        val container = app.container
        val settings = runCatching { container.settings.load() }.getOrNull() ?: return
        val manager = app.getSystemService(ShortcutManager::class.java) ?: return
        val language = Locale.getDefault().language
        val codes = settings.favorites.take(settings.tileFavoriteCount.coerceIn(1, 5))

        val shortcuts = codes.mapNotNull { code ->
            val country = container.catalog.find(code) ?: return@mapNotNull null
            val name = country.displayName(language)
            val intent = Intent(app, ShortcutSwitchActivity::class.java)
                .setAction(ACTION_SWITCH)
                .putExtra(EXTRA_COUNTRY, code)
            ShortcutInfo.Builder(app, "switch_${code.lowercase()}")
                .setShortLabel(name.take(9))
                .setLongLabel(name)
                .setIcon(Icon.createWithBitmap(flagBitmap(app, code)))
                .setIntent(intent)
                .build()
        }

        runCatching {
            val existing = manager.dynamicShortcuts.map { it.id }
            val wanted = shortcuts.map { it.id }
            val stale = existing.filterNot { it in wanted }
            if (stale.isNotEmpty()) manager.removeDynamicShortcuts(stale)

            if (existing.toSet() == wanted.toSet()) {
                // Same set: a plain update keeps the daily push quota untouched.
                manager.updateShortcuts(shortcuts)
            } else {
                shortcuts.forEach { shortcut -> manager.pushDynamicShortcut(shortcut) }
            }
        }
    }

    /** The circular flag that ships in assets, scaled for the launcher. */
    private fun flagBitmap(context: Context, code: String): Bitmap {
        val bitmap = runCatching {
            context.assets.open("flags/circle/${code.lowercase()}.png").use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull() ?: return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)

        val size = 108
        val scaled = Bitmap.createScaledBitmap(bitmap, size, size, true)
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
    }

    /** Launcher icon fallback for callers without a flag asset. */
    fun fallbackIcon(context: Context): Icon = Icon.createWithResource(context, R.mipmap.ic_launcher)
}
