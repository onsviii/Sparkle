package dev.svitiashchuk.sparkle.ui;

import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.google.android.material.card.MaterialCardView;

import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.svitiashchuk.sparkle.R;
import dev.svitiashchuk.sparkle.data.SensorRecorder;
import dev.svitiashchuk.sparkle.databinding.ActivityDataCollectionBinding;
import dev.svitiashchuk.sparkle.model.CleaningAction;

public class DataCollectionActivity extends AppCompatActivity {

    private ActivityDataCollectionBinding binding;
    private SensorRecorder sensorRecorder;

    // Карта для зв'язку UI та Моделі
    private final Map<MaterialCardView, CleaningAction> cardsMap = new HashMap<>();
    private MaterialCardView currentSelectedCard = null;

    private CleaningAction selectedAction = CleaningAction.SWEEPING;
    private List<String> dataToSave;

    private final ActivityResultLauncher<String> createDocumentLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"), uri -> {
                if (uri != null) {
                    writeFileContent(uri);
                } else {
                    Toast.makeText(this, R.string.dc_save_cancel, Toast.LENGTH_SHORT).show();
                    updateStatusText(R.string.dc_status_selected, getString(selectedAction.getNameResId()));
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDataCollectionBinding.inflate(getLayoutInflater());
        hideSystemUI();
        setContentView(binding.getRoot());

        sensorRecorder = new SensorRecorder(this);

        if (!sensorRecorder.isSensorsAvailable()) {
            binding.tvStatus.setText(R.string.dc_status_sensors_missing);
            binding.btnRecord.setEnabled(false);
        }

        setupCards();

        binding.btnClose.setOnClickListener(v -> {
            if (sensorRecorder.isRecording()) {
                sensorRecorder.stop();
            }

            finish();
        });

        binding.btnRecord.setOnClickListener(v -> {
            if (sensorRecorder.isRecording()) {
                stopRecordingProcess();
            } else {
                startRecordingProcess();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemUI();
    }

    private void hideSystemUI() {
        WindowInsetsControllerCompat windowInsetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        windowInsetsController.setSystemBarsBehavior(
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        );
        windowInsetsController.hide(WindowInsetsCompat.Type.systemBars());
    }

    private void setupCards() {
        bindCard(binding.cardResting, CleaningAction.RESTING);
        bindCard(binding.cardSweeping, CleaningAction.SWEEPING);
        bindCard(binding.cardWiping, CleaningAction.WIPING);
        bindCard(binding.cardVacuuming, CleaningAction.VACUUMING);
        bindCard(binding.cardTrash, CleaningAction.TRASH);

        selectCard(binding.cardResting.getRoot(), CleaningAction.RESTING);
    }

    private void bindCard(dev.svitiashchuk.sparkle.databinding.ItemCardSelectionBinding cardBinding, CleaningAction action) {
        MaterialCardView cardView = cardBinding.getRoot();

        cardBinding.tvTitle.setText(action.getNameResId());
        cardBinding.ivIcon.setImageResource(action.getIconResId());

        cardsMap.put(cardView, action);

        cardView.setOnClickListener(v -> {
            if (!sensorRecorder.isRecording()) {
                selectCard(cardView, action);
            }
        });
    }

    private void selectCard(MaterialCardView card, CleaningAction action) {
        if (currentSelectedCard == card) return;

        if (currentSelectedCard != null) {
            currentSelectedCard
                    .setStrokeColor(ContextCompat
                            .getColor(this, R.color.card_stroke_default));
            currentSelectedCard
                    .setCardBackgroundColor(ContextCompat
                            .getColor(this, R.color.card_bg_default));
            currentSelectedCard.setStrokeWidth(dpToPx(2));
        }

        currentSelectedCard = card;
        selectedAction = action;

        card.setStrokeColor(ContextCompat.getColor(this, R.color.card_stroke_selected));
        card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.card_bg_selected));
        card.setStrokeWidth(dpToPx(4));

        updateStatusText(R.string.dc_status_selected, getString(action.getNameResId()));
    }

    private void startRecordingProcess() {
        sensorRecorder.start(selectedAction);

        binding.btnRecord.setText(R.string.dc_btn_stop);
        binding.btnRecord
                .setBackgroundTintList(ContextCompat
                        .getColorStateList(this, R.color.color_stop));

        updateStatusText(R.string.dc_status_recording,
                getString(selectedAction.getNameResId()));

        for (MaterialCardView card : cardsMap.keySet()) {
            card.setEnabled(false);
            card.setAlpha(0.6f);
        }
        if (currentSelectedCard != null) currentSelectedCard.setAlpha(1.0f);
    }

    private void stopRecordingProcess() {
        dataToSave = sensorRecorder.stop();

        binding.btnRecord.setText(R.string.dc_btn_start);
        binding.btnRecord
                .setBackgroundTintList(ContextCompat
                        .getColorStateList(this, R.color.color_record));

        for (MaterialCardView card : cardsMap.keySet()) {
            card.setEnabled(true);
            card.setAlpha(1.0f);
        }

        openSaveFileDialog();
    }

    private void openSaveFileDialog() {
        String fileName = selectedAction.getLabel()
                + "_" + System.currentTimeMillis() + ".csv";
        createDocumentLauncher.launch(fileName);
    }

    private void writeFileContent(Uri uri) {
        try {
            ParcelFileDescriptor pfd = getContentResolver().openFileDescriptor(uri, "w");

            if (pfd != null) {
                FileOutputStream fos = new FileOutputStream(pfd.getFileDescriptor());
                StringBuilder sb = new StringBuilder();

                for (String line : dataToSave) {
                    sb.append(line).append("\n");
                }

                fos.write(sb.toString().getBytes());
                fos.close();
                pfd.close();

                Toast.makeText(this,
                        R.string.dc_save_success,
                        Toast.LENGTH_SHORT).show();
                updateStatusText(R.string.dc_status_selected,
                        getString(selectedAction.getNameResId()));
            }
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this,
                    getString(R.string.dc_save_error, e.getMessage()),
                    Toast.LENGTH_SHORT).show();
            updateStatusText(R.string.dc_status_selected,
                    getString(selectedAction.getNameResId()));
        }
    }

    private void updateStatusText(int resId, String arg) {
        binding.tvStatus.setText(getString(resId, arg));
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round((float) dp * density);
    }
}