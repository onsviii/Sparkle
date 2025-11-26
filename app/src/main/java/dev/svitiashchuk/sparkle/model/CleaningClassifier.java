package dev.svitiashchuk.sparkle.model;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import org.tensorflow.lite.Interpreter;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.List;
import dev.svitiashchuk.sparkle.R;

public class CleaningClassifier {
    private Interpreter interpreter;
    private static final String MODEL_FILE = "cleaning_model_final.tflite";
    private static final int INPUT_ROWS = 150;
    private static final int INPUT_COLS = 11;
    private static final int OUTPUT_CLASSES = CleaningAction.values().length;
    private final float[][][] inputBuffer = new float[1][INPUT_ROWS][INPUT_COLS];
    private final float[][] outputBuffer = new float[1][OUTPUT_CLASSES];

    public CleaningClassifier(Context context) {
        try {
            Interpreter.Options options = new Interpreter.Options();
            options.setNumThreads(4);
            interpreter = new Interpreter(loadModelFile(context), options);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public Prediction predict(List<float[]> rawData) {
        if (interpreter == null || rawData.size() != INPUT_ROWS) {
            return new Prediction("Not Ready", R.string.status_waiting, 0f);
        }

        float sumX = 0, sumY = 0, sumZ = 0;

        for (float[] sample : rawData) {
            sumX += sample[0]; sumY += sample[1]; sumZ += sample[2];
        }
        float gravityX = sumX / INPUT_ROWS;
        float gravityY = sumY / INPUT_ROWS;
        float gravityZ = sumZ / INPUT_ROWS;

        for (int i = 0; i < INPUT_ROWS; i++) {
            float[] sensors = rawData.get(i);
            float ax = sensors[0]; float ay = sensors[1]; float az = sensors[2];
            float gx = sensors[3]; float gy = sensors[4]; float gz = sensors[5];

            inputBuffer[0][i][0] = ax;
            inputBuffer[0][i][1] = ay;
            inputBuffer[0][i][2] = az;
            inputBuffer[0][i][3] = gx;
            inputBuffer[0][i][4] = gy;
            inputBuffer[0][i][5] = gz;
            inputBuffer[0][i][6] = (float) Math.sqrt(ax*ax + ay*ay + az*az);
            inputBuffer[0][i][7] = (float) Math.sqrt(gx*gx + gy*gy + gz*gz);
            inputBuffer[0][i][8] = ax - gravityX;
            inputBuffer[0][i][9] = ay - gravityY;
            inputBuffer[0][i][10] = az - gravityZ;
        }

        interpreter.run(inputBuffer, outputBuffer);

        return getBestResult(outputBuffer[0]);
    }

    private Prediction getBestResult(float[] probabilities) {
        int bestIndex = -1;
        float bestProb = 0.0f;
        for (int i = 0; i < probabilities.length; i++) {
            if (probabilities[i] > bestProb) {
                bestProb = probabilities[i];
                bestIndex = i;
            }
        }
        if (bestIndex != -1 && bestIndex < OUTPUT_CLASSES) {
            CleaningAction action = CleaningAction.fromId(bestIndex);
            return new Prediction(action.getLabel(), action.getNameResId(), bestProb);
        }
        return new Prediction("unspecified", R.string.action_unspecified, 0f);
    }

    private MappedByteBuffer loadModelFile(Context context) throws IOException {
        try(AssetFileDescriptor fileDescriptor =
                    context.getAssets().openFd(MODEL_FILE);
            FileInputStream inputStream =
                    new FileInputStream(fileDescriptor.getFileDescriptor())) {
            FileChannel fileChannel = inputStream.getChannel();

            return fileChannel.map(FileChannel.MapMode.READ_ONLY,
                    fileDescriptor.getStartOffset(),
                    fileDescriptor.getDeclaredLength());
        }
    }

    public static class Prediction {
        public String label;
        public int displayNameId;
        public float confidence;
        public Prediction(String label, int displayNameId, float confidence) {
            this.label = label;
            this.displayNameId = displayNameId;
            this.confidence = confidence;
        }
    }
}