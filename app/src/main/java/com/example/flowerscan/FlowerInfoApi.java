package com.example.flowerscan;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class FlowerInfoApi {

    public interface Callback {
        void onSuccess(String title, String description, String url);
        void onError(String message);
    }

    public static void fetchFlowerInfo(
            String scientificName,
            String commonName,
            Callback callback) {

        new Thread(() -> {

            try {

                JSONObject article = searchAndFetch(scientificName);

                // If scientific name search fails, try common name
                if (article == null && commonName != null
                        && !commonName.trim().isEmpty()) {

                    article = searchAndFetch(commonName);
                }

                if (article == null) {
                    throw new Exception("No suitable Wikipedia article found.");
                }

                String title = article.optString("title", "Flower information");

                String description = article.optString(
                        "extract",
                        "No description is available."
                );

                String articleUrl = "";

                JSONObject contentUrls = article.optJSONObject("content_urls");

                if (contentUrls != null) {

                    JSONObject desktop = contentUrls.optJSONObject("desktop");

                    if (desktop != null) {
                        articleUrl = desktop.optString("page", "");
                    }
                }

                String finalTitle = title;
                String finalDescription = description;
                String finalUrl = articleUrl;

                new Handler(Looper.getMainLooper()).post(() ->
                        callback.onSuccess(
                                finalTitle,
                                finalDescription,
                                finalUrl
                        )
                );

            } catch (Exception e) {

                new Handler(Looper.getMainLooper()).post(() ->
                        callback.onError(e.getMessage())
                );
            }

        }).start();
    }

    private static JSONObject searchAndFetch(String searchTerm)
            throws Exception {

        if (searchTerm == null || searchTerm.trim().isEmpty()) {
            return null;
        }

        String encodedQuery = URLEncoder.encode(
                searchTerm.trim(),
                StandardCharsets.UTF_8.name()
        );

        // Search Wikipedia
        String searchUrl =
                "https://en.wikipedia.org/w/rest.php/v1/search/page"
                        + "?q=" + encodedQuery
                        + "&limit=5";

        JSONObject searchResponse = getJson(searchUrl);

        JSONArray pages = searchResponse.optJSONArray("pages");

        if (pages == null || pages.length() == 0) {
            return null;
        }

        // Try the first search result
        for (int i = 0; i < pages.length(); i++) {

            JSONObject page = pages.optJSONObject(i);

            if (page == null) {
                continue;
            }

            String title = page.optString("title", "");

            if (title.isEmpty()) {
                continue;
            }

            try {

                String encodedTitle = URLEncoder.encode(
                        title,
                        StandardCharsets.UTF_8.name()
                ).replace("+", "%20");

                String summaryUrl =
                        "https://en.wikipedia.org/api/rest_v1/page/summary/"
                                + encodedTitle;

                JSONObject summary = getJson(summaryUrl);

                // Avoid showing disambiguation pages
                if ("standard".equals(summary.optString("type", "standard"))) {
                    return summary;
                }

            } catch (Exception ignored) {
                // Try the next search result
            }
        }

        return null;
    }

    private static JSONObject getJson(String urlString)
            throws Exception {

        HttpURLConnection connection = null;

        try {

            URL url = new URL(urlString);
            connection = (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("GET");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);

            connection.setRequestProperty(
                    "Accept",
                    "application/json"
            );

            connection.setRequestProperty(
                    "User-Agent",
                    "FlowerScan Android App"
            );

            int responseCode = connection.getResponseCode();

            if (responseCode != 200) {
                throw new Exception("HTTP " + responseCode);
            }

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(
                            connection.getInputStream(),
                            StandardCharsets.UTF_8
                    )
            );

            StringBuilder response = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                response.append(line);
            }

            reader.close();

            return new JSONObject(response.toString());

        } finally {

            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}