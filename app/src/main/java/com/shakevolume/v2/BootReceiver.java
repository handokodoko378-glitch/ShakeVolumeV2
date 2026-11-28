package com.shakevolume.v2;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {

        if (intent == null ||
                !Intent.ACTION_BOOT_COMPLETED.equals(
                        intent.getAction())) {
            return;
        }

        SharedPreferences prefs =
                context.getSharedPreferences(
                        "ShakeVolumeV2",
                        Context.MODE_PRIVATE);

        boolean serviceEnabled =
                prefs.getBoolean("serviceEnabled", false);

        boolean gameMode =
                prefs.getBoolean("gameMode", false);

        if (!serviceEnabled || gameMode) {
            return;
        }

        Intent serviceIntent = new Intent(
                context,
                ShakeDetectionService.class);

        if (Build.VERSION.SDK_INT >= 26) {
            context.startForegroundService(serviceIntent);
        } else {
            context.startService(serviceIntent);
        }
    }
}
