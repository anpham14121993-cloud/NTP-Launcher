package com.vietglass.tv.data;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Phân tích & lưu đệm JSON từ Open-Meteo bằng org.json sẵn có của Android.
 */
public final class WeatherParser {
    private WeatherParser() {
    }

    public static WeatherModels.WeatherData parseOpenMeteoForecast(
            String jsonStr, String locationName, long nowMs) throws JSONException {
        JSONObject root = new JSONObject(jsonStr);
        JSONObject current = root.getJSONObject("current");
        double tempC = current.optDouble("temperature_2m", 0.0);
        double feelsLikeC = current.optDouble("apparent_temperature", tempC);
        int humidity = current.optInt("relative_humidity_2m", 0);
        double windKmh = current.optDouble("wind_speed_10m", 0.0);
        int weatherCode = current.optInt("weather_code", 0);
        boolean isDay = current.optInt("is_day", 1) == 1;

        List<WeatherModels.DailyForecast> dailyList = new ArrayList<WeatherModels.DailyForecast>();
        JSONObject daily = root.optJSONObject("daily");
        if (daily != null) {
            JSONArray times = daily.optJSONArray("time");
            JSONArray codes = daily.optJSONArray("weather_code");
            JSONArray maxArr = daily.optJSONArray("temperature_2m_max");
            JSONArray minArr = daily.optJSONArray("temperature_2m_min");
            if (times != null && codes != null && maxArr != null && minArr != null) {
                int count = Math.min(5, times.length());
                for (int i = 0; i < count; i++) {
                    dailyList.add(new WeatherModels.DailyForecast(
                        times.optString(i, ""),
                        codes.optInt(i, 0),
                        minArr.optDouble(i, 0.0),
                        maxArr.optDouble(i, 0.0)
                    ));
                }
            }
        }
        return new WeatherModels.WeatherData(
            locationName, tempC, feelsLikeC, humidity, windKmh, weatherCode, isDay, nowMs, dailyList
        );
    }

    public static List<VietnamProvinces.Province> parseGeocoding(String jsonStr) throws JSONException {
        List<VietnamProvinces.Province> out = new ArrayList<VietnamProvinces.Province>();
        JSONObject root = new JSONObject(jsonStr);
        JSONArray results = root.optJSONArray("results");
        if (results == null) {
            return out;
        }
        for (int i = 0; i < results.length(); i++) {
            JSONObject item = results.optJSONObject(i);
            if (item == null) {
                continue;
            }
            String name = item.optString("name", "").trim();
            if (name.isEmpty()) {
                continue;
            }
            String admin = item.optString("admin1", "").trim();
            String country = item.optString("country", "").trim();
            StringBuilder label = new StringBuilder(name);
            if (!admin.isEmpty() && !admin.equalsIgnoreCase(name)) {
                label.append(", ").append(admin);
            } else if (!country.isEmpty()) {
                label.append(", ").append(country);
            }
            double lat = item.optDouble("latitude", Double.NaN);
            double lon = item.optDouble("longitude", Double.NaN);
            if (!Double.isNaN(lat) && !Double.isNaN(lon)) {
                out.add(new VietnamProvinces.Province(label.toString(), lat, lon));
            }
        }
        return out;
    }

    public static VietnamProvinces.Province parseGeoIp(String jsonStr) throws JSONException {
        JSONObject obj = new JSONObject(jsonStr);
        double lat = Double.parseDouble(obj.getString("latitude"));
        double lon = Double.parseDouble(obj.getString("longitude"));
        String city = obj.optString("city", "").trim();
        String region = obj.optString("region", "").trim();
        String name = !city.isEmpty() ? city : (!region.isEmpty() ? region : VietnamProvinces.DEFAULT.name);
        return new VietnamProvinces.Province(name, lat, lon);
    }

    public static String toCacheJson(WeatherModels.WeatherData d) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("loc", d.locationName);
            obj.put("t", d.tempC);
            obj.put("f", d.feelsLikeC);
            obj.put("h", d.humidity);
            obj.put("w", d.windKmh);
            obj.put("c", d.weatherCode);
            obj.put("d", d.isDay);
            obj.put("ts", d.updatedAtMs);
            JSONArray arr = new JSONArray();
            for (WeatherModels.DailyForecast f : d.daily) {
                JSONObject item = new JSONObject();
                item.put("dt", f.dateIso);
                item.put("c", f.weatherCode);
                item.put("mn", f.minC);
                item.put("mx", f.maxC);
                arr.put(item);
            }
            obj.put("daily", arr);
            return obj.toString();
        } catch (JSONException e) {
            return "";
        }
    }

    public static WeatherModels.WeatherData fromCacheJson(String jsonStr) {
        if (jsonStr == null || jsonStr.trim().isEmpty()) {
            return null;
        }
        try {
            JSONObject obj = new JSONObject(jsonStr);
            List<WeatherModels.DailyForecast> daily = new ArrayList<WeatherModels.DailyForecast>();
            JSONArray arr = obj.optJSONArray("daily");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject item = arr.optJSONObject(i);
                    if (item != null) {
                        daily.add(new WeatherModels.DailyForecast(
                            item.optString("dt", ""),
                            item.optInt("c", 0),
                            item.optDouble("mn", 0.0),
                            item.optDouble("mx", 0.0)
                        ));
                    }
                }
            }
            return new WeatherModels.WeatherData(
                obj.optString("loc", VietnamProvinces.DEFAULT.name),
                obj.optDouble("t", 0.0),
                obj.optDouble("f", 0.0),
                obj.optInt("h", 0),
                obj.optDouble("w", 0.0),
                obj.optInt("c", 0),
                obj.optBoolean("d", true),
                obj.optLong("ts", 0L),
                daily
            );
        } catch (JSONException e) {
            return null;
        }
    }
}
