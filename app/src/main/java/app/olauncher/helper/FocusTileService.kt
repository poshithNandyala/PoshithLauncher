package app.olauncher.helper

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import app.olauncher.data.Prefs

// Quick Settings tile: one tap starts deep focus with the saved duration (or opens the running timer)
class FocusTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = if (DeepFocus.isActive(this@FocusTileService)) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                subtitle = if (DeepFocus.isActive(this@FocusTileService))
                    DeepFocus.formatRemaining(DeepFocus.remainingMs(this@FocusTileService))
                else "${Prefs(this@FocusTileService).focusMinutes} min"
            updateTile()
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        super.onClick()
        val intent = DeepFocus.begin(this, Prefs(this).focusMinutes)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
            startActivityAndCollapse(
                PendingIntent.getActivity(this, 1, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            )
        else @Suppress("DEPRECATION") startActivityAndCollapse(intent)
        onStartListening()
    }
}
