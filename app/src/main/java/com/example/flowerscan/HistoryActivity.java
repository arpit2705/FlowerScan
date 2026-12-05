
package com.example.flowerscan;

import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class HistoryActivity extends AppCompatActivity {

    private ListView historyList;
    private TextView emptyHistoryText;
    private FlowerDatabaseHelper databaseHelper;

    private ArrayList<String> flowerRecords;
    private ArrayList<Long> flowerIds;

    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        historyList = findViewById(R.id.historyList);
        emptyHistoryText = findViewById(R.id.emptyHistoryText);

        // Back button
        TextView historyBackButton = findViewById(R.id.historyBackButton);
        historyBackButton.setOnClickListener(v -> finish());

        databaseHelper = new FlowerDatabaseHelper(this);

        flowerRecords = new ArrayList<>();
        flowerIds = new ArrayList<>();

        adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                flowerRecords
        );

        historyList.setAdapter(adapter);

        // Long press to delete a record
        historyList.setOnItemLongClickListener((parent, view, position, id) -> {
            long flowerId = flowerIds.get(position);

            new AlertDialog.Builder(this)
                    .setTitle("Delete Identification")
                    .setMessage("Are you sure you want to delete this record?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        databaseHelper.deleteFlower(flowerId);
                        loadHistory();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();

            return true;
        });

        loadHistory();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadHistory();
    }

    private void loadHistory() {
        flowerRecords.clear();
        flowerIds.clear();

        Cursor cursor = databaseHelper.getAllFlowers();

        if (cursor != null) {
            while (cursor.moveToNext()) {

                long id = cursor.getLong(cursor.getColumnIndexOrThrow("id"));

                String name = cursor.getString(
                        cursor.getColumnIndexOrThrow("flower_name"));

                String scientificName = cursor.getString(
                        cursor.getColumnIndexOrThrow("scientific_name"));

                String family = cursor.getString(
                        cursor.getColumnIndexOrThrow("family"));

                double confidence = cursor.getDouble(
                        cursor.getColumnIndexOrThrow("confidence"));

                String date = cursor.getString(
                        cursor.getColumnIndexOrThrow("identified_at"));

                flowerIds.add(id);

                String record =
                        "🌸 " + name +
                                "\nScientific name: " + scientificName +
                                "\nFamily: " + family +
                                "\nConfidence: " + String.format("%.2f%%", confidence) +
                                "\nIdentified on: " + date +
                                "\n\n(Long press to delete)";

                flowerRecords.add(record);
            }

            cursor.close();
        }

        adapter.notifyDataSetChanged();

        if (flowerRecords.isEmpty()) {
            emptyHistoryText.setVisibility(View.VISIBLE);
            historyList.setVisibility(View.GONE);
        } else {
            emptyHistoryText.setVisibility(View.GONE);
            historyList.setVisibility(View.VISIBLE);
        }
    }
}
