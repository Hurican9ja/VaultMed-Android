package app.vaultmed.android.tiles

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import app.vaultmed.android.MainActivity

private fun launchVaultAction(service: TileService, action: String) {
    val intent = Intent(service, MainActivity::class.java).apply {
        this.action = action
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val pi = PendingIntent.getActivity(
            service,
            action.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        service.startActivityAndCollapse(pi)
    } else {
        @Suppress("DEPRECATION")
        service.startActivityAndCollapse(intent)
    }
}

class VaultMedScanTileService : TileService() {
    override fun onStartListening() {
        qsTile?.apply {
            state = Tile.STATE_ACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        launchVaultAction(this, "app.vaultmed.android.SHORTCUT_SCAN")
    }
}

class VaultMedDoctorCardTileService : TileService() {
    override fun onStartListening() {
        qsTile?.apply {
            state = Tile.STATE_ACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        launchVaultAction(this, "app.vaultmed.android.SHORTCUT_FAMILY")
    }
}
