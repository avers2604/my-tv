package com.gathin.tvhome;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

final class HomeWeather {
    static final String CITY = "weather_city";
    private static volatile Reading cached;
    private static final long REFRESH_MS = 30 * 60_000L;

    private HomeWeather() {}

    static String city(Context context) {
        return context.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE).getString(CITY, "");
    }

    static void setCity(Context context, String city) {
        SharedPreferences settings = context.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE);
        settings.edit().putString(CITY, city).apply();
    }

    static String temperature(String city) throws Exception {
        Reading previous = cached;
        if (previous != null && previous.city.equals(city)
                && android.os.SystemClock.elapsedRealtime() - previous.timestamp < REFRESH_MS) {
            return previous.temperature;
        }
        String query = URLEncoder.encode(city, "UTF-8");
        JSONObject places = json("https://geocoding-api.open-meteo.com/v1/search?count=1&name=" + query);
        JSONArray results = places.optJSONArray("results");
        if (results == null || results.length() == 0) return null;
        JSONObject location = results.getJSONObject(0);
        JSONObject report = json("https://api.open-meteo.com/v1/forecast?current=temperature_2m&latitude="
                + location.getDouble("latitude") + "&longitude=" + location.getDouble("longitude"));
        double value = report.getJSONObject("current").getDouble("temperature_2m");
        if (!Double.isFinite(value)) return null;
        long rounded = Math.round(value);
        String display = (rounded > 0 ? "+" : "") + rounded + "°";
        cached = new Reading(city, display, android.os.SystemClock.elapsedRealtime());
        return display;
    }

    static JSONObject json(String url) throws Exception {
        return new JSONObject(new String(download(url, 512 * 1024), StandardCharsets.UTF_8));
    }

    static byte[] download(String url, int limit) throws IOException {
        URL address = new URL(url);
        if (!"https".equals(address.getProtocol())) throw new IOException("HTTPS required");
        HttpURLConnection connection = (HttpURLConnection) address.openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(3500);
        connection.setReadTimeout(3500);
        try {
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) throw new IOException("Unexpected response");
            try (InputStream input = connection.getInputStream();
                 ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                byte[] chunk = new byte[8192];
                int count;
                while ((count = input.read(chunk)) != -1) {
                    if (Thread.currentThread().isInterrupted() || count > limit - output.size())
                        throw new IOException("Download interrupted or too large");
                    output.write(chunk, 0, count);
                }
                return output.toByteArray();
            }
        } finally {
            connection.disconnect();
        }
    }

    private static final class Reading {
        final String city;
        final String temperature;
        final long timestamp;

        Reading(String city, String temperature, long timestamp) {
            this.city = city;
            this.temperature = temperature;
            this.timestamp = timestamp;
        }
    }
}
