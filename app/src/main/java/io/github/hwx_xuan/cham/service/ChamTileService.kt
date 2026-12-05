package io.github.hwx_xuan.cham.service

import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.github.hwx_xuan.cham.R
import io.github.hwx_xuan.cham.container
import kotlinx.coroutines.runBlocking

/**
 * The tile toggles between the first two favourite countries: one tap goes to
 * the other one. The subtitle names the country the next tap will pick, so the
 * toggle is readable without opening the app.
 */
class ChamTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    override fun onClick() {
        super.onClick()

        val container = application.container
        val settings = runCatching { container.settings.load() }.getOrNull()
        val next = settings?.let { container.settings.nextTileFavorite(it.lastSwitch?.countryCode, limit = 2) }
        val country = next?.let { container.catalog.find(it) }

        if (country == null) {
            // Nothing pinned yet: fall back to detecting the current country.
            ChamService.startDetect(this)
            return
        }

        qsTile?.apply {
            state = Tile.STATE_ACTIVE
            updateTile()
        }
        ChamService.switchFavorite(this, country.code)
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val container = application.container
        val settings = runCatching { container.settings.load() }.getOrNull()
        val nextCode = settings?.let { container.settings.nextTileFavorite(it.lastSwitch?.countryCode, limit = 2) }
        val nextCountry = nextCode?.let { container.catalog.find(it) }

        tile.label = getString(R.string.tile_label)
        tile.subtitle = nextCountry?.let { country ->
            val name = country.displayName(java.util.Locale.getDefault().language)
            "$name · ${country.defaultTimeZone.substringAfterLast('/')}"
        } ?: runCatching {
            runBlocking { container.backends.resolve().timeZone.current() }
        }.getOrNull() ?: java.util.TimeZone.getDefault().id

        tile.icon = Icon.createWithResource(this, R.drawable.ic_tile_cham)
        tile.state = Tile.STATE_INACTIVE
        tile.updateTile()
    }
}
