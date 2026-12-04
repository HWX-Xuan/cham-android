package io.github.hwx_xuan.cham.service

import android.content.Intent
import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.github.hwx_xuan.cham.R
import io.github.hwx_xuan.cham.container
import kotlinx.coroutines.runBlocking

/**
 * One tap on the tile detects the current country and switches. The subtitle
 * shows the device's current zone so the tile doubles as a status readout.
 */
class ChamTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    override fun onClick() {
        super.onClick()
        qsTile?.apply {
            state = Tile.STATE_ACTIVE
            updateTile()
        }
        ChamService.startDetect(this)
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        tile.label = getString(R.string.tile_label)
        tile.subtitle = runCatching {
            runBlocking {
                application.container.backends.resolve().timeZone.current()
            }
        }.getOrNull() ?: java.util.TimeZone.getDefault().id
        tile.icon = Icon.createWithResource(this, R.drawable.ic_tile)
        tile.state = Tile.STATE_INACTIVE
        tile.updateTile()
    }
}
