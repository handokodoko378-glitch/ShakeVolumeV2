package com.shakevolume.v2;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

public class MainActivity extends Activity {

    private SharedPreferences prefs;
    private LinearLayout root;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences(
                "ShakeVolumeV2", MODE_PRIVATE);

        normalizeVolumeLimits();

        ScrollView scroll = new ScrollView(this);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(36, 36, 36, 36);

        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("Shake Volume V2");
        title.setTextSize(28);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(null, 1);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Kontrol volume tanpa tombol fisik");
        subtitle.setTextSize(14);
        subtitle.setGravity(Gravity.CENTER);
        root.addView(subtitle);

        addSpace();
        addHeading("PENGATURAN SENSOR");

        addSlider("Sensitivitas Goyangan",
                "sensitivity", 50, 1, 100, "%");

        addSlider("Kecepatan Perubahan Volume",
                "speed", 250, 100, 500, " ms");

        addHeading("BATAS VOLUME");

        addSlider("Volume Minimum",
                "minVolume", 20, 0, 90, "%");

        addSlider("Volume Maksimum",
                "maxVolume", 85, 10, 100, "%");

        addHeading("PENGATURAN GETARAN");

        addSwitch("Getaran Aktif", "vibration", true);

        addSlider("Kekuatan Getaran",
                "vibrationStrength", 60, 1, 100, "%");

        addSlider("Durasi Getaran",
                "vibrationDuration", 45, 10, 200, " ms");

        addHeading("MODE GAME");

        addSwitch("Mode Game", "gameMode", false);

        addSpace();

        Button testVibration = new Button(this);
        testVibration.setText("TES GETARAN");

        testVibration.setOnClickListener(v -> {
            if (prefs.getBoolean("vibration", true)) {
                testVibration();
            } else {
                showMessage("Getaran sedang dinonaktifkan.");
            }
        });

        root.addView(testVibration);

        Button calibrate = new Button(this);
        calibrate.setText("KALIBRASI SENSOR");

        calibrate.setOnClickListener(v ->
                showMessage("Kalibrasi sensor belum tersedia."));

        root.addView(calibrate);

        addSpace();

        Button start = new Button(this);
        start.setText("AKTIFKAN SHAKE VOLUME");
        start.setOnClickListener(v ->
                requestPermissionAndStart());

        root.addView(start);

        Button stop = new Button(this);
        stop.setText("MATIKAN SHAKE VOLUME");

        stop.setOnClickListener(v -> {

            prefs.edit()
                    .putBoolean("serviceEnabled", false)
                    .apply();

            stopService(new Intent(
                    this, ShakeDetectionService.class));

            showMessage("Shake Volume dimatikan.");
        });

        root.addView(stop);

        TextView info = new TextView(this);

        info.setText(
                "\nCara penggunaan:\n" +
                "• Goyang terus untuk menurunkan volume.\n" +
                "• Goyang 3 kali untuk menaikkan volume.\n" +
                "• Berhenti menggoyang untuk menghentikan perubahan.\n" +
                "• Layar mati akan menghentikan deteksi sensor.\n" +
                "• Mode Game menghentikan deteksi sementara.\n"
        );

        info.setTextSize(14);
        root.addView(info);

        setContentView(scroll);
    }

    private void normalizeVolumeLimits() {

        int minimum = prefs.getInt("minVolume", 20);
        int maximum = prefs.getInt("maxVolume", 85);

        minimum = Math.max(0, Math.min(90, minimum));
        maximum = Math.max(10, Math.min(100, maximum));

        if (minimum >= maximum) {
            if (minimum < 100) {
                maximum = minimum + 1;
            } else {
                minimum = maximum - 1;
            }
        }

        prefs.edit()
                .putInt("minVolume", minimum)
                .putInt("maxVolume", maximum)
                .apply();
    }

    private void addHeading(String text) {

        addSpace();

        TextView heading = new TextView(this);
        heading.setText(text);
        heading.setTextSize(18);
        heading.setTypeface(null, 1);

        root.addView(heading);

        addSpace();
    }

    private void addSlider(
            String label,
            String key,
            int defaultValue,
            int min,
            int max,
            String unit) {

        TextView heading = new TextView(this);
        heading.setText(label);
        heading.setTextSize(15);
        heading.setTypeface(null, 1);

        root.addView(heading);

        TextView value = new TextView(this);
        root.addView(value);

        SeekBar seek = new SeekBar(this);
        seek.setMax(max - min);

        int saved = prefs.getInt(key, defaultValue);
        saved = Math.max(min, Math.min(max, saved));

        seek.setProgress(saved - min);
        value.setText(saved + unit);

        seek.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {

            @Override
            public void onProgressChanged(
                    SeekBar bar,
                    int progress,
                    boolean fromUser) {

                int actual = progress + min;

                if (key.equals("minVolume")) {

                    int maximum =
                            prefs.getInt("maxVolume", 85);

                    actual = Math.min(actual, maximum - 1);

                } else if (key.equals("maxVolume")) {

                    int minimum =
                            prefs.getInt("minVolume", 20);

                    actual = Math.max(actual, minimum + 1);
                }

                actual = Math.max(min, Math.min(max, actual));

                if (bar.getProgress() != actual - min) {
                    bar.setProgress(actual - min);
                }

                value.setText(actual + unit);

                prefs.edit()
                        .putInt(key, actual)
                        .apply();
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
            }
        });

        root.addView(seek);
        addSpace();
    }

    private void addSwitch(
            String label,
            String key,
            boolean defaultValue) {

        Switch toggle = new Switch(this);

        toggle.setText(label);
        toggle.setTextSize(16);

        toggle.setChecked(
                prefs.getBoolean(key, defaultValue));

        toggle.setOnCheckedChangeListener(
                (button, checked) -> {

            prefs.edit()
                    .putBoolean(key, checked)
                    .apply();

            if (key.equals("gameMode")) {
                handleGameModeChange(checked);
            }
        });

        root.addView(toggle);
        addSpace();
    }

    private void handleGameModeChange(boolean enabled) {

        if (!prefs.getBoolean("serviceEnabled", false)) {
            return;
        }

        if (!enabled) {

            // Mode Game dimatikan: pastikan layanan berjalan kembali.
            startServiceSafely();

        } else {

            // Mode Game diaktifkan: minta layanan menjeda sensor.
            Intent intent = new Intent(
                    ShakeDetectionService.ACTION_GAME_MODE_CHANGED);

            intent.setPackage(getPackageName());

            sendBroadcast(intent);
        }
    }

    private void testVibration() {

        android.os.Vibrator vibrator;

        if (Build.VERSION.SDK_INT >= 31) {

            android.os.VibratorManager manager =
                    (android.os.VibratorManager)
                    getSystemService(VIBRATOR_MANAGER_SERVICE);

            vibrator = manager.getDefaultVibrator();

        } else {

            vibrator = (android.os.Vibrator)
                    getSystemService(VIBRATOR_SERVICE);
        }

        if (vibrator == null ||
                !vibrator.hasVibrator()) return;

        int strength =
                prefs.getInt("vibrationStrength", 60);

        int duration =
                prefs.getInt("vibrationDuration", 45);

        if (Build.VERSION.SDK_INT >= 26) {

            int amplitude = Math.max(
                    1, Math.min(255, strength * 255 / 100));

            vibrator.vibrate(
                    android.os.VibrationEffect.createOneShot(
                            duration, amplitude));

        } else {

            vibrator.vibrate(duration);
        }
    }

    private void requestPermissionAndStart() {

        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(
                        Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                    new String[]{
                            Manifest.permission.POST_NOTIFICATIONS
                    },
                    100);

            return;
        }

        startServiceSafely();
    }

    private void startServiceSafely() {

        Intent intent = new Intent(
                this, ShakeDetectionService.class);

        try {

            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(intent);
            } else {
                startService(intent);
            }

            prefs.edit()
                    .putBoolean("serviceEnabled", true)
                    .apply();

            showMessage("Permintaan aktivasi layanan dikirim.");

        } catch (Exception e) {

            prefs.edit()
                    .putBoolean("serviceEnabled", false)
                    .apply();

            showMessage("Gagal mengaktifkan layanan.");
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode, permissions, grantResults);

        if (requestCode == 100) {

            if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                startServiceSafely();

            } else {

                showMessage("Izin notifikasi belum diberikan.");
            }
        }
    }

    private void showMessage(String message) {

        android.widget.Toast.makeText(
                this,
                message,
                android.widget.Toast.LENGTH_SHORT
        ).show();
    }

    private void addSpace() {

        View space = new View(this);

        space.setLayoutParams(
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        20));

        root.addView(space);
    }
}
