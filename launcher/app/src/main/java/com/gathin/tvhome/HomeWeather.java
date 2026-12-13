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
    static final long REFRESH_MS = 30 * 60_000L;
    private static final String CACHE = "weather_cache";
    private static volatile Reading cached;

    private HomeWeather() {}

    static String city(Context context) {
        return preferences(context).getString(CITY, "");
    }

    static void setCity(Context context, String city) {
        preferences(context).edit().putString(CITY, city).apply();
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE);
    }

    static Reading cached(Context context, String city) {
        Reading memory = cached;
        if (memory != null && memory.city.equals(city)) return memory;
        String raw = preferences(context).getString(CACHE, "");
        if (raw.isEmpty()) return null;
        try {
            JSONObject data = new JSONObject(raw);
            if (!city.equals(data.getString("city"))) return null;
            Reading saved = new Reading(city, data.getLong("timestamp"), data.getJSONObject("report"));
            cached = saved;
            return saved;
        } catch (org.json.JSONException | java.time.DateTimeException ignored) {
            return null;
        }
    }

    static Reading forecast(Context context, String city) throws Exception {
        Reading previous = cached(context, city);
        double latitude;
        double longitude;
        if (previous != null) {
            latitude = previous.latitude;
            longitude = previous.longitude;
        } else {
            String query = URLEncoder.encode(city, "UTF-8");
            JSONObject places = json("https://geocoding-api.open-meteo.com/v1/search?count=1&name=" + query);
            JSONArray results = places.optJSONArray("results");
            if (results == null || results.length() == 0) return null;
            JSONObject location = results.getJSONObject(0);
            latitude = location.getDouble("latitude");
            longitude = location.getDouble("longitude");
        }
        JSONObject report = json("https://api.open-meteo.com/v1/forecast?current=temperature_2m,weather_code,is_day,cloud_cover,wind_speed_10m,wind_direction_10m,rain,snowfall,showers"
                + "&daily=temperature_2m_max,temperature_2m_min&forecast_days=3&timezone=auto"
                + "&latitude=" + latitude + "&longitude=" + longitude);
        report.put("latitude", latitude).put("longitude", longitude);
        long timestamp = System.currentTimeMillis();
        Reading reading = new Reading(city, timestamp, report);
        if (city.equals(city(context))) {
            cached = reading;
            JSONObject data = new JSONObject().put("city", city).put("timestamp", timestamp).put("report", report);
            preferences(context).edit().putString(CACHE, data.toString()).apply();
        }
        return reading;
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

    static final class Reading {
        final String city;
        final double latitude;
        final double longitude;
        final String temperature;
        final int weatherCode;
        final int isDay;
        final String timezone;
        final double cloudCover,windSpeed,windDirection,rain,snowfall,showers;
        final long timestamp;
        final java.time.LocalDate[] days;
        final String[] highs;
        final String[] lows;

        Reading(String city, long timestamp, JSONObject report) throws org.json.JSONException {
            this.city = city;
            this.timestamp = timestamp;
            timezone=report.optString("timezone", "");
            latitude = report.getDouble("latitude");
            longitude = report.getDouble("longitude");
            JSONObject current = report.getJSONObject("current");
            temperature = degrees(current.getDouble("temperature_2m"));
            weatherCode = current.optInt("weather_code", -1);
            Object day=current.opt("is_day");
            double flag=day instanceof Number?((Number)day).doubleValue():-1;
            isDay=flag==0?0:flag==1?1:-1;
            cloudCover=optionalNumber(current,"cloud_cover");
            windSpeed=optionalNumber(current,"wind_speed_10m");
            windDirection=optionalNumber(current,"wind_direction_10m");
            rain=optionalNumber(current,"rain");
            snowfall=optionalNumber(current,"snowfall");
            showers=optionalNumber(current,"showers");
            JSONObject daily = report.getJSONObject("daily");
            JSONArray dates = daily.getJSONArray("time");
            JSONArray high = daily.getJSONArray("temperature_2m_max");
            JSONArray low = daily.getJSONArray("temperature_2m_min");
            int count = Math.min(3, Math.min(dates.length(), Math.min(high.length(), low.length())));
            days = new java.time.LocalDate[count];
            highs = new String[count];
            lows = new String[count];
            for (int i = 0; i < count; i++) {
                days[i] = java.time.LocalDate.parse(dates.getString(i));
                highs[i] = degrees(high.getDouble(i));
                lows[i] = degrees(low.getDouble(i));
            }
        }

        private static double optionalNumber(JSONObject object,String key){
            Object value=object.opt(key);
            return value instanceof Number?((Number)value).doubleValue():Double.NaN;
        }

        long age() {
            long age = System.currentTimeMillis() - timestamp;
            return age < 0 ? REFRESH_MS : age;
        }

        private static String degrees(double value) throws org.json.JSONException {
            if (!Double.isFinite(value)) throw new org.json.JSONException("Missing temperature");
            long rounded = Math.round(value);
            return (rounded > 0 ? "+" : "") + rounded + "°";
        }
    }
}
