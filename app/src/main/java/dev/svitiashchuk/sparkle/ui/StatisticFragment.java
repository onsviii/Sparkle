package dev.svitiashchuk.sparkle.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import java.util.Map;

import dev.svitiashchuk.sparkle.R;
import dev.svitiashchuk.sparkle.databinding.FragmentStatisticBinding;

public class StatisticFragment extends Fragment {
    private FragmentStatisticBinding binding;
    private DetectorViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentStatisticBinding.inflate(inflater, container, false);

        viewModel = new ViewModelProvider(requireActivity()).get(DetectorViewModel.class);

        viewModel.getTodayStats().observe(getViewLifecycleOwner(), stats -> {
            if (stats != null) {
                updateUI(stats);
            }
        });

        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.refreshStats();
        }
    }

    private void updateUI(Map<String, Integer> stats) {
        int tSweep = stats.getOrDefault("sweeping", 0);
        int tWipe = stats.getOrDefault("wiping", 0);
        int tVac = stats.getOrDefault("vacuuming", 0);
        int tTrash = stats.getOrDefault("trash", 0);
        int tRest = stats.getOrDefault("resting", 0);
        int tUnspecified = stats.getOrDefault("unknown", 0);

        binding.tvStatSweeping.setText(formatTime(tSweep));
        binding.tvStatWiping.setText(formatTime(tWipe));
        binding.tvStatVacuuming.setText(formatTime(tVac));
        binding.tvStatTrash.setText(formatTime(tTrash));
        binding.tvStatResting.setText(formatTime(tRest));
        binding.tvStatUnspecified.setText(formatTime(tUnspecified));

        int totalTime = tSweep + tWipe + tVac + tTrash + tRest + tUnspecified;
        binding.tvStatTotal.setText(getString(R.string.total_time_format, formatTime(totalTime)));

        if (totalTime > 0) {
            binding.pbSweeping.setMax(totalTime); binding.pbSweeping.setProgress(tSweep);
            binding.pbWiping.setMax(totalTime); binding.pbWiping.setProgress(tWipe);
            binding.pbVacuuming.setMax(totalTime); binding.pbVacuuming.setProgress(tVac);
            binding.pbTrash.setMax(totalTime); binding.pbTrash.setProgress(tTrash);
            binding.pbResting.setMax(totalTime); binding.pbResting.setProgress(tRest);
            binding.pbUnspecified.setMax(totalTime); binding.pbUnspecified.setProgress(tUnspecified);
        } else {
            // Reset progress bars to 0
            binding.pbSweeping.setProgress(0);
            binding.pbWiping.setProgress(0);
            binding.pbVacuuming.setProgress(0);
            binding.pbTrash.setProgress(0);
            binding.pbResting.setProgress(0);
            binding.pbUnspecified.setProgress(0);
        }
    }

    private String formatTime(int totalSeconds) {
        int hours = totalSeconds / 3600;
        int minutes = (totalSeconds % 3600) / 60;
        int seconds = totalSeconds % 60;

        if (hours > 0) {
            return getString(R.string.time_fmt_hours_min, hours, minutes);
        }

        return getString(R.string.time_fmt_min_sec, minutes, seconds);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}