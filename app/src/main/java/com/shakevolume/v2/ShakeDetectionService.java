package com.shakevolume.v2;

import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.content.pm.ServiceInfo;

public class ShakeDetectionService extends Service
        implements SensorEventListener {

    public static final String ACTION_GAME_MODE_CHANGED =
            "com.shakevolume.v2.GAME_MODE_CHANGED";

    private static final String CHANNEL_ID = "shake_v2_channel";
    private static final int NOTIFICATION_ID = 202;

    private SensorManager sensorManager;
    private Sensor accelerometer;
    private AudioManager audioManager;
    private SharedPreferences prefs;
    private Vibrator vibrator;
    private Handler handler;

    private float gravityX;
    private float gravityY;
    private float gravityZ;

    private boolean initialized = false;
    private boolean sensorActive = false;
    private boolean continuousMode = false;
    private boolean receiverRegistered = false;

    private long firstPulseAt = 0;
    private long lastPulseAt = 0;
    private long lastVolumeChange = 0;

    private int pulseCount = 0;

    private Runnable gestureRunnable;

    private final BroadcastReceiver systemReceiver =
            new BroadcastReceiver() {

        @Override
        public void onReceive(Context context, Intent intent) {

            if (intent == null) return;

            String action = intent.getAction();

            if (Intent.ACTION_SCREEN_OFF.equals(action)) {

                stopSensor();

            } else if (Intent.ACTION_SCREEN_ON.equals(action)) {

                startSensor();

            } else if (ACTION_GAME_MODE_CHANGED.equals(action)) {

                updateGameMode();
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();

        prefs = getSharedPreferences(
                "ShakeVolumeV2", MODE_PRIVATE);

        handler = new Handler(Looper.getMainLooper());

        audioManager = (AudioManager)
                getSystemService(Context.AUDIO_SERVICE);

        sensorManager = (SensorManager)
                getSystemService(Context.SENSOR_SERVICE);

        accelerometer = sensorManager.getDefaultSensor(
                Sensor.TYPE_ACCELEROMETER);

        if (Build.VERSION.SDK_INT >= 31) {

            VibratorManager manager =
                    (VibratorManager) getSystemService(
                            Context.VIBRATOR_MANAGER_SERVICE);

            vibrator = manager.getDefaultVibrator();

        } else {

            vibrator = (Vibrator)
                    getSystemService(Context.VIBRATOR_SERVICE);
        }

        createNotificationChannel();

        IntentFilter filter = new IntentFilter();

        filter.addAction(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_SCREEN_ON);
        filter.addAction(ACTION_GAME_MODE_CHANGED);

        if (Build.VERSION.SDK_INT >= 33) {

            registerReceiver(
                    systemReceiver,
                    filter,
                    Context.RECEIVER_NOT_EXPORTED);

        } else {

            registerReceiver(systemReceiver, filter);
        }

        receiverRegistered = true;
    }

    @Override
    public int onStartCommand(
            Intent intent, int flags, int startId) {

        Notification notification = createNotification();

        if (Build.VERSION.SDK_INT >= 34) {

            startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);

        } else {

            startForeground(NOTIFICATION_ID, notification);
        }

        updateGameMode();

        return START_STICKY;
    }

    private void createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= 26) {

            NotificationChannel channel =
                    new NotificationChannel(
                            CHANNEL_ID,
                            "Shake Volume V2",
                            NotificationManager.IMPORTANCE_LOW);

            channel.setDescription(
                    "Layanan kontrol volume menggunakan sensor gerak");

            NotificationManager manager =
                    getSystemService(NotificationManager.class);

            manager.createNotificationChannel(channel);
        }
    }

    private Notification createNotification() {

        Notification.Builder builder;

        if (Build.VERSION.SDK_INT >= 26) {

            builder = new Notification.Builder(this, CHANNEL_ID);

        } else {

            builder = new Notification.Builder(this);
        }

        boolean gameMode =
                prefs.getBoolean("gameMode", false);

        return builder
                .setContentTitle("Shake Volume V2")
                .setContentText(
                        gameMode
                                ? "Mode Game aktif - sensor dijeda"
                                : "Kontrol volume siap digunakan")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setOngoing(true)
                .build();
    }

    private void updateNotification() {

        NotificationManager manager =
                (NotificationManager)
                        getSystemService(Context.NOTIFICATION_SERVICE);

        manager.notify(
                NOTIFICATION_ID,
                createNotification());
    }

    private void updateGameMode() {

        boolean gameMode =
                prefs.getBoolean("gameMode", false);

        if (gameMode) {

            stopSensor();

        } else {

            PowerManager powerManager =
                    (PowerManager) getSystemService(
                            Context.POWER_SERVICE);

            if (powerManager != null &&
                    powerManager.isInteractive()) {

                startSensor();
            }
        }

        updateNotification();
    }

    private void startSensor() {

        if (sensorActive || accelerometer == null) return;

        if (prefs.getBoolean("gameMode", false)) return;

        boolean registered = sensorManager.registerListener(
                this,
                accelerometer,
                SensorManager.SENSOR_DELAY_GAME);

        if (registered) {

            sensorActive = true;
            initialized = false;

            resetGesture();
        }
    }

    private void stopSensor() {

        if (sensorManager != null) {

            sensorManager.unregisterListener(this);
        }

        sensorActive = false;
        initialized = false;

        resetGesture();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {

        if (!sensorActive ||
                event.sensor.getType() !=
                        Sensor.TYPE_ACCELEROMETER) {

            return;
        }

        if (prefs.getBoolean("gameMode", false)) {

            stopSensor();
            return;
        }

        float x = event.values[0];
        float y = event.values[1];
        float z = event.values[2];

        if (!initialized) {

            gravityX = x;
            gravityY = y;
            gravityZ = z;

            initialized = true;
            return;
        }

        float alpha = 0.85f;

        gravityX = alpha * gravityX + (1 - alpha) * x;
        gravityY = alpha * gravityY + (1 - alpha) * y;
        gravityZ = alpha * gravityZ + (1 - alpha) * z;

        float lx = x - gravityX;
        float ly = y - gravityY;
        float lz = z - gravityZ;

        float magnitude = (float) Math.sqrt(
                lx * lx + ly * ly + lz * lz);

        int sensitivity =
                prefs.getInt("sensitivity", 50);

        float threshold =
                15f - (sensitivity * 0.075f);

        long now = System.currentTimeMillis();

        if (magnitude >= threshold &&
                now - lastPulseAt >= 140) {

            registerShakePulse(now);
        }
    }

    private void registerShakePulse(long now) {

        if (lastPulseAt == 0 ||
                now - lastPulseAt > 700) {

            firstPulseAt = now;
            pulseCount = 0;
            continuousMode = false;
        }

        pulseCount++;
        lastPulseAt = now;

        if (gestureRunnable == null) {

            gestureRunnable = new Runnable() {

                @Override
                public void run() {

                    long current =
                            System.currentTimeMillis();

                    if (lastPulseAt == 0) return;

                    long silence = current - lastPulseAt;

                    if (silence > 500) {

                        if (!continuousMode &&
                                pulseCount >= 3 &&
                                lastPulseAt - firstPulseAt <= 650) {

                            if (raiseVolume()) {
                                vibrateIfEnabled();
                            }
                        }

                        resetGesture();
                        return;
                    }

                    if (current - firstPulseAt >= 850 &&
                            pulseCount >= 4) {

                        continuousMode = true;
                    }

                    if (continuousMode) {

                        int speed =
                                prefs.getInt("speed", 250);

                        if (current - lastVolumeChange >= speed) {

                            lastVolumeChange = current;

                            if (lowerVolume()) {
                                vibrateIfEnabled();
                            }
                        }
                    }

                    handler.postDelayed(this, 50);
                }
            };

            handler.post(gestureRunnable);
        }
    }

    private void resetGesture() {

        if (gestureRunnable != null) {

            handler.removeCallbacks(gestureRunnable);
        }

        gestureRunnable = null;

        firstPulseAt = 0;
        lastPulseAt = 0;
        pulseCount = 0;

        continuousMode = false;
        lastVolumeChange = 0;
    }

    private int getMinimumStep() {

        int max = audioManager.getStreamMaxVolume(
                AudioManager.STREAM_MUSIC);

        int percent =
                prefs.getInt("minVolume", 20);

        return Math.round(max * percent / 100f);
    }

    private int getMaximumStep() {

        int max = audioManager.getStreamMaxVolume(
                AudioManager.STREAM_MUSIC);

        int percent =
                prefs.getInt("maxVolume", 85);

        return Math.round(max * percent / 100f);
    }

    private boolean lowerVolume() {

        int current = audioManager.getStreamVolume(
                AudioManager.STREAM_MUSIC);

        int minimum = getMinimumStep();

        if (current <= minimum) return false;

        audioManager.setStreamVolume(
                AudioManager.STREAM_MUSIC,
                Math.max(minimum, current - 1),
                AudioManager.FLAG_SHOW_UI);

        return true;
    }

    private boolean raiseVolume() {

        int current = audioManager.getStreamVolume(
                AudioManager.STREAM_MUSIC);

        int maximum = getMaximumStep();

        if (current >= maximum) return false;

        audioManager.setStreamVolume(
                AudioManager.STREAM_MUSIC,
                Math.min(maximum, current + 1),
                AudioManager.FLAG_SHOW_UI);

        return true;
    }

    private void vibrateIfEnabled() {

        if (!prefs.getBoolean("vibration", true)) return;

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
                    VibrationEffect.createOneShot(
                            duration, amplitude));

        } else {

            vibrator.vibrate(duration);
        }
    }

    @Override
    public void onAccuracyChanged(
            Sensor sensor, int accuracy) {
    }

    @Override
    public void onDestroy() {

        stopSensor();

        if (receiverRegistered) {

            try {
                unregisterReceiver(systemReceiver);
            } catch (Exception ignored) {
            }
        }

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
                }
                             
