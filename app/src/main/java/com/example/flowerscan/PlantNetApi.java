
package com.example.flowerscan;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class PlantNetApi {

    private static final String TAG = "FlowerScanAPI";

    private static final String SERVER_URL =
            "http://127.0.0.1:5000/api/identify";

    public interface Callback {
        void onSuccess(JSONObject result);
        void onError(String error);
    }

    public static void identify(Bitmap bitmap, Callback callback) {

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                Log.d(TAG, "Connecting to backend: " + SERVER_URL);

                URL url = new URL(SERVER_URL);

                connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("POST");
                connection.setDoOutput(true);
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(60000);
                connection.setUseCaches(false);

                String boundary = "FlowerScanBoundary123";

                connection.setRequestProperty(
                        "Content-Type",
                        "multipart/form-data; boundary=" + boundary
                );

                connection.setRequestProperty(
                        "Accept",
                        "application/json"
                );

                // Convert Bitmap to JPEG
                ByteArrayOutputStream imageBytes =
                        new ByteArrayOutputStream();

                boolean compressed = bitmap.compress(
                        Bitmap.CompressFormat.JPEG,
                        90,
                        imageBytes
                );

                if (!compressed) {
                    throw new Exception("Image compression failed");
                }

                byte[] imageData = imageBytes.toByteArray();

                Log.d(TAG, "Image size: " + imageData.length + " bytes");

                // Send multipart request
                DataOutputStream output =
                        new DataOutputStream(connection.getOutputStream());

                output.writeBytes("--" + boundary + "\r\n");

                output.writeBytes(
                        "Content-Disposition: form-data; " +
                                "name=\"image\"; filename=\"flower.jpg\"\r\n"
                );

                output.writeBytes(
                        "Content-Type: image/jpeg\r\n\r\n"
                );

                output.write(imageData);

                output.writeBytes("\r\n");
                output.writeBytes("--" + boundary + "--\r\n");

                output.flush();
                output.close();

                Log.d(TAG, "Image uploaded. Waiting for response...");

                // Get server response
                int responseCode = connection.getResponseCode();

                Log.d(TAG, "HTTP response code: " + responseCode);

                InputStream inputStream;

                if (responseCode >= 200 && responseCode < 300) {
                    inputStream = connection.getInputStream();
                } else {
                    inputStream = connection.getErrorStream();
                }

                ByteArrayOutputStream responseBytes =
                        new ByteArrayOutputStream();

                if (inputStream != null) {

                    byte[] buffer = new byte[4096];
                    int length;

                    while ((length = inputStream.read(buffer)) != -1) {
                        responseBytes.write(buffer, 0, length);
                    }

                    inputStream.close();
                }

                String response =
                        responseBytes.toString("UTF-8");

                Log.d(TAG, "Server response: " + response);

                Handler handler = new Handler(Looper.getMainLooper());

                if (responseCode >= 200 && responseCode < 300) {

                    JSONObject json = new JSONObject(response);

                    handler.post(() ->
                            callback.onSuccess(json)
                    );

                } else {

                    String errorMessage =
                            "HTTP " + responseCode + "\n" + response;

                    handler.post(() ->
                            callback.onError(errorMessage)
                    );
                }

            } catch (Exception e) {

                Log.e(TAG, "Connection failed", e);

                String errorMessage =
                        e.getClass().getSimpleName() +
                                ": " + e.getMessage();

                new Handler(Looper.getMainLooper()).post(() ->
                        callback.onError(errorMessage)
                );

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }
}
