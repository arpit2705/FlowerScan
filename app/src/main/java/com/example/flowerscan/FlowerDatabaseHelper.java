
package com.example.flowerscan;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class FlowerDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "FlowerScanDB.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_FLOWERS = "FlowerHistory";

    public static final String COL_ID = "id";
    public static final String COL_FLOWER_NAME = "flower_name";
    public static final String COL_SCIENTIFIC_NAME = "scientific_name";
    public static final String COL_FAMILY = "family";
    public static final String COL_COMMON_NAMES = "common_names";
    public static final String COL_DESCRIPTION = "description";
    public static final String COL_CONFIDENCE = "confidence";
    public static final String COL_IMAGE_URI = "image_uri";
    public static final String COL_IDENTIFIED_AT = "identified_at";

    public FlowerDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        String createTable = "CREATE TABLE " + TABLE_FLOWERS + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_FLOWER_NAME + " TEXT, " +
                COL_SCIENTIFIC_NAME + " TEXT, " +
                COL_FAMILY + " TEXT, " +
                COL_COMMON_NAMES + " TEXT, " +
                COL_DESCRIPTION + " TEXT, " +
                COL_CONFIDENCE + " REAL, " +
                COL_IMAGE_URI + " TEXT, " +
                COL_IDENTIFIED_AT + " DATETIME DEFAULT CURRENT_TIMESTAMP" +
                ")";

        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db,
                          int oldVersion,
                          int newVersion) {

        // Database upgrade logic will be added when needed.
    }

    // Save flower identification
    public long insertFlower(
            String flowerName,
            String scientificName,
            String family,
            String commonNames,
            String description,
            double confidence,
            String imageUri) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put(COL_FLOWER_NAME, flowerName);
        values.put(COL_SCIENTIFIC_NAME, scientificName);
        values.put(COL_FAMILY, family);
        values.put(COL_COMMON_NAMES, commonNames);
        values.put(COL_DESCRIPTION, description);
        values.put(COL_CONFIDENCE, confidence);
        values.put(COL_IMAGE_URI, imageUri);

        return db.insert(TABLE_FLOWERS, null, values);
    }

    // Retrieve all saved flowers, newest first
    public Cursor getAllFlowers() {

        SQLiteDatabase db = getReadableDatabase();

        return db.query(
                TABLE_FLOWERS,
                null,
                null,
                null,
                null,
                null,
                COL_IDENTIFIED_AT + " DESC"
        );
    }

    // Delete a saved flower
    public int deleteFlower(long id) {

        SQLiteDatabase db = getWritableDatabase();

        return db.delete(
                TABLE_FLOWERS,
                COL_ID + "=?",
                new String[]{String.valueOf(id)}
        );
    }
}
