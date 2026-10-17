package org.hurmat.tasaaweer

import android.app.PendingIntent
import android.content.Intent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Quick settings tile: pause and resume blurring, or open setup if the service is off. */
class PauseTile : TileService() {

    override fun onStartListening() = update()

    override fun onClick() {
        if (!Prefs.serviceOn(this)) {
            val open = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE))
            return
        }
        val prefs = Prefs(this)
        prefs.enabled = !prefs.enabled
        update()
    }

    private fun update() {
        val tile = qsTile ?: return
        val on = Prefs.serviceOn(this)
        val enabled = Prefs(this).enabled
        tile.state = if (on && enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = getString(when {
            !on -> R.string.tile_not_set_up
            enabled -> R.string.tile_on
            else -> R.string.tile_paused
        })
        tile.updateTile()
    }
}
