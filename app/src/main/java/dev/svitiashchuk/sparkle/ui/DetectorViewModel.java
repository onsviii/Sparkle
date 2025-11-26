package dev.svitiashchuk.sparkle.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import java.util.Map;

import dev.svitiashchuk.sparkle.data.DetectorRepository;
import dev.svitiashchuk.sparkle.model.CleaningClassifier;

public class DetectorViewModel extends AndroidViewModel {
    private final DetectorRepository repository;

    public DetectorViewModel(@NonNull Application application) {
        super(application);
        repository = DetectorRepository.getInstance(application);
    }

    public LiveData<CleaningClassifier.Prediction> getPrediction() {
        return repository.getPrediction();
    }

    public LiveData<Map<String, Integer>> getTodayStats() {
        return repository.getTodayStats();
    }

    public void refreshStats() {
        repository.refreshStats();
    }

    public LiveData<Boolean> getServiceRunningState() {
        return repository.getServiceRunningState();
    }

    public void setServiceState(boolean isRunning) {
        repository.setServiceRunning(isRunning);
    }
}