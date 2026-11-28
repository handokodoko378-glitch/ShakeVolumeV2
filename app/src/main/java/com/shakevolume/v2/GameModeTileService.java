package com.shakevolume.v2;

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
    }

    private void updateTile() {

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

