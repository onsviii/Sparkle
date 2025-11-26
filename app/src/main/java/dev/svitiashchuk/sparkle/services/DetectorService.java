package dev.svitiashchuk.sparkle.services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.IBinder;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

import dev.svitiashchuk.sparkle.R;
import dev.svitiashchuk.sparkle.data.DetectorRepository;
import dev.svitiashchuk.sparkle.data.HistoryManager;
import dev.svitiashchuk.sparkle.model.CleaningAction;
import dev.svitiashchuk.sparkle.model.CleaningClassifier;
import dev.svitiashchuk.sparkle.ui.MainActivity;

public class DetectorService extends Service implements SensorEventListener {

    private static final String CHANNEL_ID = "SparkleDetectorChannel";
    private static final int NOTIFICATION_ID = 1;
    private static final int WINDOW_SIZE = 150; // 3.0 секунди
    private static final int STEP_SIZE = 50;
    private static final float CONFIDENCE_THRESHOLD = 0.70f; // Поріг впевненості

    private SensorManager sensorManager;
    private Sensor accelerometer, gyroscope;
    private CleaningClassifier classifier;
    private HistoryManager historyManager;
    private DetectorRepository repository;

    private final List<float[]> dataBuffer = new ArrayList<>(WINDOW_SIZE + STEP_SIZE);

    // Змінні для синхронізації сенсорів
    private final float[] lastAccel = new float[3];
    private final float[] lastGyro = new float[3];
    private boolean hasAccel = false;
    private boolean hasGyro = false;

    private static final int UNKNOWN_FILTER_SECONDS = 5;
    private int consecutiveUnknownSeconds = 0;

    // Змінні для згладжування
    private String lastStableLabel = "resting";
    private String pendingLabel = "";
    private int stabilityCounter = 0;
    private static final int STABILITY_THRESHOLD = 3;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        classifier = new CleaningClassifier(this);
        historyManager = new HistoryManager(this);
        repository = DetectorRepository.getInstance(this);
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);

        repository.setServiceRunning(true);
        startMonitoring();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE);

        Bitmap largeIcon = BitmapFactory.decodeResource(getResources(), R.mipmap.ic_launcher);
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.notification_title))
                .setContentText(getString(R.string.notification_text))
                .setSmallIcon(R.drawable.ic_stat_sparkle)
                .setLargeIcon(largeIcon)
                .setColor(ContextCompat.getColor(this, R.color.color_record))
                .setContentIntent(pendingIntent)
                .build();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification,
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }

        return START_STICKY;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            System.arraycopy(event.values, 0, lastAccel, 0, 3);
            hasAccel = true;
        } else if (event.sensor.getType() == Sensor.TYPE_GYROSCOPE) {
            System.arraycopy(event.values, 0, lastGyro, 0, 3);
            hasGyro = true;
        }

        if (hasAccel && hasGyro) {
            float[] sample = new float[6];
            System.arraycopy(lastAccel, 0, sample, 0, 3);
            System.arraycopy(lastGyro, 0, sample, 3, 3);

            dataBuffer.add(sample);

            hasAccel = false;
            hasGyro = false;

            if (dataBuffer.size() >= WINDOW_SIZE) {
                processData();

                if (dataBuffer.size() >= STEP_SIZE) {
                    dataBuffer.subList(0, STEP_SIZE).clear();
                }
            }
        }
    }

    private void startMonitoring() {
        if (accelerometer != null && gyroscope != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME);
            sensorManager.registerListener(this, gyroscope, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    private void processData() {
        CleaningClassifier.Prediction rawResult =
                classifier.predict(new ArrayList<>(dataBuffer));
        String stableResultForHistory;

        // --- ЛОГІКА ЗГЛАДЖУВАННЯ ---
        if (rawResult.confidence >= CONFIDENCE_THRESHOLD) {
            if (rawResult.label.equals(lastStableLabel)) {
                // Підтвердження поточної активності -> скидаємо лічильник зміни
                stabilityCounter = 0;
                pendingLabel = "";
            } else {
                // З'явилася нова активність-кандидат
                if (rawResult.label.equals(pendingLabel)) {
                    stabilityCounter++;
                } else {
                    pendingLabel = rawResult.label;
                    stabilityCounter = 1;
                }

                // Якщо кандидат стабільний 3 секунди -> змінюємо основну активність
                if (stabilityCounter >= STABILITY_THRESHOLD) {
                    lastStableLabel = pendingLabel;
                    stabilityCounter = 0;
                    pendingLabel = "";
                }
            }

            stableResultForHistory = lastStableLabel;
            int secondsToAdd = 1;

            if (consecutiveUnknownSeconds > 0 && consecutiveUnknownSeconds < UNKNOWN_FILTER_SECONDS) {
                secondsToAdd += consecutiveUnknownSeconds;
            }

            historyManager.addTime(stableResultForHistory, secondsToAdd);
            consecutiveUnknownSeconds = 0;

        } else {
            consecutiveUnknownSeconds++;

            if (consecutiveUnknownSeconds == UNKNOWN_FILTER_SECONDS) {
                historyManager.addTime("unknown", UNKNOWN_FILTER_SECONDS);
            } else if (consecutiveUnknownSeconds > UNKNOWN_FILTER_SECONDS) {
                historyManager.addTime("unknown", 1);
            }
        }

        if (rawResult.confidence >= CONFIDENCE_THRESHOLD) {
            int nameResId = CleaningAction.fromLabel(lastStableLabel).getNameResId();

            CleaningClassifier.Prediction uiPrediction = new CleaningClassifier.Prediction(
                    lastStableLabel,
                    nameResId,
                    rawResult.confidence
            );

            repository.updatePrediction(uiPrediction);
        } else {
            // Якщо впевненість низька - показуємо реальний результат
            repository.updatePrediction(rawResult);
        }

        repository.refreshStats();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(serviceChannel);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        sensorManager.unregisterListener(this);
        DetectorRepository.getInstance(this).setServiceRunning(false);
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}
}