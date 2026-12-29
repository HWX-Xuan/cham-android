package io.github.hwx_xuan.cham.service

import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.github.hwx_xuan.cham.R
import io.github.hwx_xuan.cham.container
import java.util.Locale
import java.util.TimeZone

/**
 * The tile toggles between the first two favourite countries: one tap goes to
 * the other one. The subtitle names the country and saved time zone the next
 * tap will pick, without ever blocking the QS main thread.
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
        val appLang = when (settings?.languageMode) {
            "zh" -> "zh"
            "en" -> "en"
            else -> Locale.getDefault().language
        }

        tile.label = getString(R.string.tile_label)
        tile.subtitle = nextCountry?.let { country ->
            val name = country.displayName(appLang)
            val resolvedZone = container.settings.resolveTimeZoneFor(
                code = country.code,
                validZoneIds = country.timeZones.map { it.id },
                catalogDefaultZone = country.defaultTimeZone,
            )
            "$name · ${resolvedZone.substringAfterLast('/').replace('_', ' ')}"
        } ?: TimeZone.getDefault().id

        tile.icon = Icon.createWithResource(this, R.drawable.ic_tile_cham)
        tile.state = Tile.STATE_INACTIVE
        tile.updateTile()
    }
}
