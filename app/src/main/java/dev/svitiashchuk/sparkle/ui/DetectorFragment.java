package dev.svitiashchuk.sparkle.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import dev.svitiashchuk.sparkle.R;
import dev.svitiashchuk.sparkle.databinding.FragmentDetectorBinding;
import dev.svitiashchuk.sparkle.model.CleaningAction;
import dev.svitiashchuk.sparkle.model.CleaningClassifier;
import dev.svitiashchuk.sparkle.services.DetectorService;

public class DetectorFragment extends Fragment {
    private FragmentDetectorBinding binding;
    private int secretTapCount = 0;
    private DetectorViewModel viewModel;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                    isGranted -> {
                        if (isGranted) {
                            startDetectorService();
                        } else {
                            Toast.makeText(requireContext(),
                                    R.string.permission_needed,
                                    Toast.LENGTH_SHORT).show();
                        }
                    });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentDetectorBinding.inflate(inflater, container, false);

        setupButtons();
        viewModel = new ViewModelProvider(requireActivity()).get(DetectorViewModel.class);

        viewModel.getServiceRunningState().observe(getViewLifecycleOwner(), this::updateButtonState);
        viewModel.getPrediction().observe(getViewLifecycleOwner(), prediction -> {
            if (prediction != null) updateUI(prediction);
        });

        return binding.getRoot();
    }

    private void setupButtons() {
        binding.btnToggleMonitor.setOnClickListener(v -> {
            boolean isRunning = Boolean.TRUE.equals(viewModel.getServiceRunningState().getValue());
            if (isRunning) {
                stopDetectorService();
            } else {
                if (Build.VERSION.SDK_INT >= 33
                        && ContextCompat.checkSelfPermission(
                        requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {

                    requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                    return;
                }
                startDetectorService();
            }
        });

        binding.tvTitle.setOnClickListener(v -> {
            secretTapCount++;
            if (secretTapCount >= 5) {
                secretTapCount = 0;
                Toast.makeText(getContext(),
                        R.string.dev_mode_enabled,
                        Toast.LENGTH_SHORT).show();
                startActivity(new Intent(getActivity(), DataCollectionActivity.class));
            }
        });
    }

    private void updateButtonState(boolean isServiceRunning) {
        if (isServiceRunning) {
            binding.btnToggleMonitor.setText(R.string.btn_stop);
            binding.btnToggleMonitor
                    .setBackgroundTintList(ContextCompat
                            .getColorStateList(requireContext(), android.R.color.holo_red_dark));

            if (binding.tvCurrentAction.getText().toString()
                    .equals(getString(R.string.status_waiting))) {
                binding.tvCurrentAction.setText(R.string.status_monitoring);
            }
        } else {
            binding.btnToggleMonitor.setText(R.string.btn_start);
            binding.btnToggleMonitor
                    .setBackgroundTintList(ContextCompat
                            .getColorStateList(requireContext(), R.color.color_record));
            resetUI();
        }
    }

    private void startDetectorService() {
        ContextCompat.startForegroundService(requireContext(),
                new Intent(getActivity(), DetectorService.class));
    }

    private void stopDetectorService() {
        requireActivity().stopService(new Intent(getActivity(),
                DetectorService.class));
    }

    private void resetUI() {
        binding.tvCurrentAction.setText(R.string.status_waiting);
        binding.tvConfidence.setText(R.string.confidence_default);
        binding.progressBarConfidence.setProgress(0);
        binding.cardIndicator.setCardBackgroundColor(Color.parseColor("#E0E0E0"));

        setIcon(R.drawable.ic_alarm, Color.parseColor("#555555"));
    }

    private void updateUI(CleaningClassifier.Prediction prediction) {
        int confPercent = (int) (prediction.confidence * 100);
        CleaningAction action = CleaningAction.fromLabel(prediction.label);

        binding.tvCurrentAction.setText(action.getNameResId());
        binding.tvConfidence.setText(getString(R.string.confidence_format, confPercent));
        binding.progressBarConfidence.setProgress(confPercent);

        updateCardColorAndIcon(prediction.label);
    }

    private void updateCardColorAndIcon(String label) {
        CleaningAction action = CleaningAction.fromLabel(label);
        binding.cardIndicator.setCardBackgroundColor(Color.parseColor(action.getColorHex()));
        setIcon(action.getIconResId(), Color.WHITE);
    }
    private void setIcon(int iconResId, int tintColor) {
        binding.ivActionIcon.setImageResource(iconResId);
        binding.ivActionIcon.setColorFilter(tintColor);
    }

    @Override
    public void onResume() {
        super.onResume();
        secretTapCount = 0;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}