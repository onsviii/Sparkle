package dev.svitiashchuk.sparkle.data;

import android.content.Context;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.HashMap;
import java.util.Map;

import dev.svitiashchuk.sparkle.model.CleaningClassifier;

public class DetectorRepository {
    private static DetectorRepository instance;
    private final HistoryManager historyManager;

    private final MutableLiveData<CleaningClassifier.Prediction> prediction = new MutableLiveData<>();
    private final MutableLiveData<Map<String, Integer>> todayStats = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isServiceRunning = new MutableLiveData<>(false);

    private DetectorRepository(Context context) {
        historyManager = new HistoryManager(context);
        refreshStats();
    }

    public static synchronized DetectorRepository getInstance(Context context) {
        if (instance == null) {
            instance = new DetectorRepository(context.getApplicationContext());
        }
        return instance;
    }

    public LiveData<Boolean> getServiceRunningState() {
        return isServiceRunning;
    }

    public void setServiceRunning(boolean isRunning) {
        isServiceRunning.postValue(isRunning);
    }

    public void refreshStats() {
        Map<String, Integer> stats = new HashMap<>(6);

        stats.put("sweeping", historyManager.getTimeSeconds("sweeping"));
        stats.put("vacuuming", historyManager.getTimeSeconds("vacuuming"));
        stats.put("wiping", historyManager.getTimeSeconds("wiping"));
        stats.put("trash", historyManager.getTimeSeconds("trash"));
        stats.put("resting", historyManager.getTimeSeconds("resting"));
        stats.put("unknown", historyManager.getTimeSeconds("unknown"));

        todayStats.postValue(stats);
    }

    public LiveData<CleaningClassifier.Prediction> getPrediction() {
        return prediction;
    }

    public void updatePrediction(CleaningClassifier.Prediction newPrediction) {
        prediction.postValue(newPrediction);
    }

    public LiveData<Map<String, Integer>> getTodayStats() {
        return todayStats;
    }
}