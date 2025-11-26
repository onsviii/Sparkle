package dev.svitiashchuk.sparkle.data;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import java.util.ArrayList;
import java.util.List;

import dev.svitiashchuk.sparkle.model.CleaningAction;

public class SensorRecorder implements SensorEventListener {

    private final SensorManager sensorManager;
    private final Sensor accelerometer;
    private final Sensor gyroscope;

    private boolean isRecording = false;
    private CleaningAction currentAction;

    // Буфер даних у пам'яті
    private final List<String> dataBuffer = new ArrayList<>();

    // Тимчасове зберігання останніх показників для синхронізації
    private final float[] lastAccel = new float[3];
    private final float[] lastGyro = new float[3];

    public SensorRecorder(Context context) {
        sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
        } else {
            accelerometer = null;
            gyroscope = null;
        }
    }

    public boolean isSensorsAvailable() {
        return accelerometer != null && gyroscope != null;
    }

    public void start(CleaningAction action) {
        this.currentAction = action;
        this.dataBuffer.clear();
        // Додаємо CSV заголовок
        dataBuffer.add("timestamp,accel_x,accel_y,accel_z,gyro_x,gyro_y,gyro_z,label");

        if (isSensorsAvailable()) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME);
            sensorManager.registerListener(this, gyroscope, SensorManager.SENSOR_DELAY_GAME);
            isRecording = true;
        }
    }

    public List<String> stop() {
        isRecording = false;
        sensorManager.unregisterListener(this);

        return new ArrayList<>(dataBuffer);
    }

    public boolean isRecording() {
        return isRecording;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!isRecording) return;

        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            System.arraycopy(event.values, 0, lastAccel, 0, 3);
        } else if (event.sensor.getType() == Sensor.TYPE_GYROSCOPE) {
            System.arraycopy(event.values, 0, lastGyro, 0, 3);
        }

        // Формуємо рядок CSV
        // timestamp, ax, ay, az, gx, gy, gz, label_id
        String record = System.currentTimeMillis() + "," +
                lastAccel[0] + "," + lastAccel[1] + "," + lastAccel[2] + "," +
                lastGyro[0] + "," + lastGyro[1] + "," + lastGyro[2] + "," +
                currentAction.getId();

        dataBuffer.add(record);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}
}
