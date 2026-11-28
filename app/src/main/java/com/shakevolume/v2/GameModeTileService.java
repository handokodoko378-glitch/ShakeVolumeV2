package com.shakevolume.v2;

import android.content.Intent;
import android.content.SharedPreferences;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public class GameModeTileService extends TileService {

    private SharedPreferences prefs;

    private void loadPreferences() {
        prefs = getSharedPreferences(
                "ShakeVolumeV2", MODE_PRIVATE);
    }

    @Override
    public void onStartListening() {
        super.onStartListening();

        loadPreferences();
        updateTile();
    }

    @Override
    public void onClick() {
        super.onClick();

        loadPreferences();

        boolean current = prefs.getBoolean(
                "gameMode", false);

        boolean newState = !current;

        prefs.edit()
                .putBoolean("gameMode", newState)
                .apply();

        updateTile();

        Intent intent = new Intent(
                this,
                ShakeDetectionService.class);

        intent.setAction(
                ShakeDetectionService.ACTION_GAME_MODE_CHANGED);

        sendBroadcast(intent);
    }

    private void updateTile() {

        if (prefs == null) {
            loadPreferences();
        }

        Tile tile = getQsTile();

        if (tile == null) return;

        boolean enabled = prefs.getBoolean(
                "gameMode", false);

        tile.setLabel("Mode Game");

        tile.setSubtitle(
                enabled ? "Aktif" : "Nonaktif");

        tile.setState(
                enabled
                        ? Tile.STATE_ACTIVE
                        : Tile.STATE_INACTIVE);

        tile.updateTile();
    }
}
