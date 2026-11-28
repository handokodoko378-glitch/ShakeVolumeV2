package com.shakevolume.v2;

import android.content.Intent;
import android.content.SharedPreferences;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public class GameModeTileService extends TileService {

    private SharedPreferences prefs;

    @Override
    public void onStartListening() {
        super.onStartListening();

        prefs = getSharedPreferences(
                "ShakeVolumeV2", MODE_PRIVATE);

        updateTile();
    }

    @Override
    public void onClick() {
        super.onClick();

        boolean current = prefs.getBoolean(
                "gameMode", false);

        boolean newState = !current;

        prefs.edit()
                .putBoolean("gameMode", newState)
                .apply();

        updateTile();

        Intent intent = new Intent(
                this, ShakeDetectionService.class);

        if (newState) {
            stopService(intent);
        } else {
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                startForegroundService(intent);
            } else {
                startService(intent);
            }
        }
    }

    private void updateTile() {

        if (getQsTile() == null) return;

        boolean enabled = prefs.getBoolean(
                "gameMode", false);

        Tile tile = getQsTile();

        tile.setLabel("Mode Game");
        tile.setSubtitle(
                enabled ? "Aktif" : "Nonaktif");

        tile.setState(
                enabled ? Tile.STATE_ACTIVE :
                Tile.STATE_INACTIVE);

        tile.updateTile();
    }
}
