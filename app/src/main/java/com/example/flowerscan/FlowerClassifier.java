
package com.example.flowerscan;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;

import org.json.JSONArray;
import org.tensorflow.lite.Interpreter;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

public class FlowerClassifier {

    private static final int INPUT_SIZE = 224;
    private static final int NUM_CLASSES = 102;

    private Interpreter interpreter;
    private List<String> classNames;

    public FlowerClassifier(Context context) throws Exception {

        // Load TensorFlow Lite model
        Interpreter.Options options = new Interpreter.Options();
        options.setNumThreads(4);

        interpreter = new Interpreter(
                loadModelFile(context.getAssets()),
                options
        );

        // Load flower class names
        classNames = loadClassNames(context.getAssets());
    }

    // Load model from assets
    private ByteBuffer loadModelFile(AssetManager assets)
            throws Exception {

        InputStream inputStream =
                assets.open("flowerscan_model.tflite");

        byte[] modelBytes = new byte[inputStream.available()];

        int offset = 0;

        while (offset < modelBytes.length) {

            int count = inputStream.read(
                    modelBytes,
                    offset,
                    modelBytes.length - offset
            );

            if (count == -1) {
                throw new IllegalStateException(
                        "Unable to read model"
                );
            }

            offset += count;
        }

        inputStream.close();

        ByteBuffer buffer = ByteBuffer.allocateDirect(
                modelBytes.length
        );

        buffer.order(ByteOrder.nativeOrder());
        buffer.put(modelBytes);
        buffer.rewind();

        return buffer;
    }

    // Load 102 flower names
    private List<String> loadClassNames(AssetManager assets)
            throws Exception {

        List<String> names = new ArrayList<>();

        InputStream inputStream =
                assets.open("class_names.json");

        BufferedReader reader = new BufferedReader(
                new InputStreamReader(inputStream)
        );

        StringBuilder json = new StringBuilder();
        String line;

        while ((line = reader.readLine()) != null) {
            json.append(line);
        }

        reader.close();

        JSONArray array = new JSONArray(json.toString());

        for (int i = 0; i < array.length(); i++) {
            names.add(array.getString(i));
        }

        if (names.size() != NUM_CLASSES) {
            throw new IllegalStateException(
                    "Expected 102 flower names, found "
                            + names.size()
            );
        }

        return names;
    }

    // Predict flower from bitmap
    public List<Prediction> classify(Bitmap bitmap) {

        // Resize image exactly as in the original preprocessing
        Bitmap resized = Bitmap.createScaledBitmap(
                bitmap,
                INPUT_SIZE,
                INPUT_SIZE,
                true
        );

        // Allocate input buffer for FLOAT32 RGB values
        ByteBuffer inputBuffer = ByteBuffer.allocateDirect(
                4 * INPUT_SIZE * INPUT_SIZE * 3
        );

        inputBuffer.order(ByteOrder.nativeOrder());

        int[] pixels = new int[INPUT_SIZE * INPUT_SIZE];

        resized.getPixels(
                pixels,
                0,
                INPUT_SIZE,
                0,
                0,
                INPUT_SIZE,
                INPUT_SIZE
        );

        // Convert pixels into RGB float values
        for (int pixel : pixels) {

            float red = (pixel >> 16) & 0xFF;
            float green = (pixel >> 8) & 0xFF;
            float blue = pixel & 0xFF;

            // Model Rescaling layer handles normalization.
            // Keep input values between 0 and 255.
            inputBuffer.putFloat(red);
            inputBuffer.putFloat(green);
            inputBuffer.putFloat(blue);
        }

        inputBuffer.rewind();

        // Model output
        float[][] output = new float[1][NUM_CLASSES];

        interpreter.run(inputBuffer, output);

        // Find Top 3 predictions
        List<Prediction> predictions = new ArrayList<>();

        boolean[] selected = new boolean[NUM_CLASSES];

        for (int rank = 0; rank < 3; rank++) {

            int bestIndex = -1;
            float bestConfidence = -1;

            for (int i = 0; i < NUM_CLASSES; i++) {

                if (!selected[i] &&
                        output[0][i] > bestConfidence) {

                    bestConfidence = output[0][i];
                    bestIndex = i;
                }
            }

            if (bestIndex == -1) {
                break;
            }

            selected[bestIndex] = true;

            predictions.add(
                    new Prediction(
                            classNames.get(bestIndex),
                            bestConfidence * 100
                    )
            );
        }

        // Release resized bitmap
        if (resized != bitmap) {
            resized.recycle();
        }

        return predictions;
    }

    // Close interpreter
    public void close() {

        if (interpreter != null) {
            interpreter.close();
            interpreter = null;
        }
    }

    // Prediction result class
    public static class Prediction {

        public String flowerName;
        public float confidence;

        public Prediction(String flowerName, float confidence) {
            this.flowerName = flowerName;
            this.confidence = confidence;
        }
    }
}
