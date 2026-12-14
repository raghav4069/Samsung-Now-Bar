package com.nowbar.legacy

import android.content.Intent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Quick Settings tile for the AOD switch. The user adds it from the shade's Edit tiles screen. */
class AodTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        syncTile()
    }

    override fun onClick() {
        super.onClick()
        val enabled = !Cfg.b(this, "aod_enabled", true)
        Cfg.set(this, "aod_enabled", enabled)
        if (!enabled) {
            sendBroadcast(Intent(AodActivity.ACTION_DISABLE))
        }
        qsTile?.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        qsTile?.label = "AOD"
        qsTile?.updateTile()
    }

    private fun syncTile() {
        qsTile?.state = if (Cfg.b(this, "aod_enabled", true)) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        qsTile?.label = "AOD"
        qsTile?.updateTile()
    }
}
