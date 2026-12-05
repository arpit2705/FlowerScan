
package com.example.flowerscan;
import android.widget.LinearLayout;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;

public class MainActivity extends AppCompatActivity {

    // Image views
    private ImageView flowerImage;
    private LinearLayout flowerPlaceholder;
    private Button selectImageButton;
    private Button historyButton;

    // Identification result views
    private View resultCard;
    private TextView flowerName;
    private TextView scientificName;
    private ProgressBar confidenceBar;
    private TextView confidenceText;
    private TextView confidenceWarning;
    private TextView familyText;
    private TextView commonNamesText;

    // Flower information views
    private View flowerInfoCard;
    private TextView flowerInfoTitle;
    private TextView flowerInfoDescription;
    private TextView flowerInfoLink;

    // Wikipedia URL
    private String wikipediaUrl = "";

    // Database
    private FlowerDatabaseHelper databaseHelper;

    // Current flower data
    private String currentImageUri = "";
    private String currentFlowerName = "";
    private String currentScientificName = "";
    private String currentFamily = "";
    private String currentCommonNames = "";
    private double currentConfidence = 0;

    // Image picker
    private ActivityResultLauncher<String> imagePicker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize database
        databaseHelper = new FlowerDatabaseHelper(this);

        // Initialize image views
        flowerImage = findViewById(R.id.flowerImage);
        flowerPlaceholder = findViewById(R.id.flowerPlaceholder);
        selectImageButton = findViewById(R.id.selectImageButton);
        historyButton = findViewById(R.id.historyButton);

        // Initialize result views
        resultCard = findViewById(R.id.resultCard);
        flowerName = findViewById(R.id.flowerName);
        scientificName = findViewById(R.id.scientificName);
        confidenceBar = findViewById(R.id.confidenceBar);
        confidenceText = findViewById(R.id.confidenceText);
        confidenceWarning = findViewById(R.id.confidenceWarning);
        familyText = findViewById(R.id.familyText);
        commonNamesText = findViewById(R.id.commonNamesText);

        // Initialize information views
        flowerInfoCard = findViewById(R.id.flowerInfoCard);
        flowerInfoTitle = findViewById(R.id.flowerInfoTitle);
        flowerInfoDescription = findViewById(R.id.flowerInfoDescription);
        flowerInfoLink = findViewById(R.id.flowerInfoLink);

        // Image picker
        imagePicker = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        identifyFlower(uri);
                    }
                }
        );

        // Select image button
        selectImageButton.setOnClickListener(v ->
                imagePicker.launch("image/*")
        );

        // History button
        historyButton.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    HistoryActivity.class
            );
            startActivity(intent);
        });

        // Wikipedia link
        flowerInfoLink.setOnClickListener(v -> {
            if (wikipediaUrl != null && !wikipediaUrl.isEmpty()) {

                Intent intent = new Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse(wikipediaUrl)
                );

                startActivity(intent);
            }
        });
    }

    // Select and identify flower
    private void identifyFlower(Uri imageUri) {

        currentImageUri = imageUri.toString();

        flowerImage.setImageURI(imageUri);
        flowerImage.setVisibility(View.VISIBLE);
        flowerPlaceholder.setVisibility(View.GONE);

        resultCard.setVisibility(View.VISIBLE);
        flowerInfoCard.setVisibility(View.GONE);

        flowerName.setText("Identifying...");
        scientificName.setText("");
        confidenceText.setText("");
        familyText.setText("");
        commonNamesText.setText("");
        confidenceWarning.setVisibility(View.GONE);
        wikipediaUrl = "";

        Bitmap bitmap = null;

        try (InputStream inputStream =
                     getContentResolver().openInputStream(imageUri)) {

            if (inputStream != null) {
                bitmap = BitmapFactory.decodeStream(inputStream);
            }

        } catch (Exception e) {
            showError("Unable to load the selected image.");
            e.printStackTrace();
            return;
        }

        if (bitmap == null) {
            showError("Unable to decode the selected image.");
            return;
        }

        PlantNetApi.identify(bitmap, new PlantNetApi.Callback() {

            @Override
            public void onSuccess(JSONObject result) {
                displayPlantNetResult(result);
            }

            @Override
            public void onError(String message) {
                showError(message);
            }
        });
    }

    // Process PlantNet result
    private void displayPlantNetResult(JSONObject result) {

        try {

            JSONArray results = result.optJSONArray("results");

            if (results == null || results.length() == 0) {
                showError("No flower identification result found.");
                return;
            }

            JSONObject firstResult = results.optJSONObject(0);

            if (firstResult == null) {
                showError("Invalid identification response.");
                return;
            }

            double score = firstResult.optDouble("score", 0);

            JSONObject species = firstResult.optJSONObject("species");

            if (species == null) {
                showError("Flower information was not found.");
                return;
            }

            // Scientific name
            String scientific = species.optString(
                    "scientificNameWithoutAuthor",
                    species.optString("scientificName", "Unknown")
            );

            // Common names
            JSONArray commonNames = species.optJSONArray("commonNames");

            String displayName = scientific;

            if (commonNames != null && commonNames.length() > 0) {
                displayName = commonNames.optString(0, scientific);
            }

            // Family
            JSONObject familyObject = species.optJSONObject("family");

            String family = "Unknown";

            if (familyObject != null) {
                family = familyObject.optString(
                        "scientificName",
                        "Unknown"
                );
            }

            // Prepare common names
            StringBuilder commonNamesBuilder = new StringBuilder();

            if (commonNames != null) {

                for (int i = 0; i < commonNames.length(); i++) {

                    commonNamesBuilder.append(commonNames.optString(i));

                    if (i < commonNames.length() - 1) {
                        commonNamesBuilder.append(", ");
                    }
                }
            }

            // Store current flower information
            currentFlowerName = displayName;
            currentScientificName = scientific;
            currentFamily = family;
            currentCommonNames = commonNamesBuilder.toString();
            currentConfidence = score * 100;

            // Display flower name
            flowerName.setText(displayName);

            // Display scientific name
            scientificName.setText(scientific);

            // Display family
            familyText.setText("Family: " + family);

            // Display confidence
            int confidencePercentage = (int) (score * 100);

            confidenceBar.setProgress(confidencePercentage);

            confidenceText.setText(
                    String.format("Confidence: %.2f%%", score * 100)
            );

            // Confidence warning
            if (score < 0.50) {

                confidenceWarning.setVisibility(View.VISIBLE);

                confidenceWarning.setText(
                        "Low confidence identification. " +
                                "Try uploading a clearer image."
                );

            } else {
                confidenceWarning.setVisibility(View.GONE);
            }

            // Display common names
            commonNamesText.setText(
                    "Common names: " + currentCommonNames
            );

            // Fetch information from Wikipedia
            fetchFlowerInformation(scientific, displayName);

        } catch (Exception e) {

            showError("Error processing identification result.");
            e.printStackTrace();
        }
    }

    // Fetch flower description from Wikipedia
    private void fetchFlowerInformation(
            String scientific,
            String commonName
    ) {

        flowerInfoCard.setVisibility(View.VISIBLE);
        flowerInfoTitle.setText("Flower Information");
        flowerInfoDescription.setText("Fetching flower information...");
        flowerInfoLink.setVisibility(View.GONE);

        FlowerInfoApi.fetchFlowerInfo(
                scientific,
                commonName,
                new FlowerInfoApi.Callback() {

                    @Override
                    public void onSuccess(
                            String title,
                            String description,
                            String url
                    ) {

                        flowerInfoTitle.setText(title);
                        flowerInfoDescription.setText(description);

                        wikipediaUrl = url;

                        flowerInfoLink.setVisibility(View.VISIBLE);

                        // Save flower information to SQLite
                        long savedId = databaseHelper.insertFlower(
                                currentFlowerName,
                                currentScientificName,
                                currentFamily,
                                currentCommonNames,
                                description,
                                currentConfidence,
                                currentImageUri
                        );

                        if (savedId != -1) {

                            android.util.Log.d(
                                    "FlowerScanDB",
                                    "Flower saved successfully. ID: " + savedId
                            );

                        } else {

                            android.util.Log.e(
                                    "FlowerScanDB",
                                    "Failed to save flower"
                            );
                        }
                    }

                    @Override
                    public void onError(String message) {

                        flowerInfoTitle.setText("Flower Information");

                        flowerInfoDescription.setText(
                                "Detailed information is unavailable for this flower."
                        );

                        flowerInfoLink.setVisibility(View.GONE);
                    }
                }
        );
    }

    // Display errors
    private void showError(String message) {

        resultCard.setVisibility(View.VISIBLE);

        flowerName.setText("Identification Failed");
        scientificName.setText(message);

        flowerInfoCard.setVisibility(View.GONE);
        confidenceWarning.setVisibility(View.GONE);
    }
}
