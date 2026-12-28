package com.vietglass.tv.data;

import java.util.Collections;
import java.util.List;

/**
 * Mô hình dữ liệu thời tiết gọn nhẹ.
 */
public final class WeatherModels {
    private WeatherModels() {
    }

    public static final class DailyForecast {
        public final String dateIso;
        public final int weatherCode;
        public final double minC;
        public final double maxC;

        public DailyForecast(String dateIso, int weatherCode, double minC, double maxC) {
            this.dateIso = dateIso;
            this.weatherCode = weatherCode;
            this.minC = minC;
            this.maxC = maxC;
        }
    }

    public static final class WeatherData {
        public final String locationName;
        public final double tempC;
        public final double feelsLikeC;
        public final int humidity;
        public final double windKmh;
        public final int weatherCode;
        public final boolean isDay;
        public final long updatedAtMs;
        public final List<DailyForecast> daily;

        public WeatherData(
                String locationName,
                double tempC,
                double feelsLikeC,
                int humidity,
                double windKmh,
                int weatherCode,
                boolean isDay,
                long updatedAtMs,
                List<DailyForecast> daily) {
            this.locationName = locationName;
            this.tempC = tempC;
            this.feelsLikeC = feelsLikeC;
            this.humidity = humidity;
            this.windKmh = windKmh;
            this.weatherCode = weatherCode;
            this.isDay = isDay;
            this.updatedAtMs = updatedAtMs;
            this.daily = daily == null ? Collections.<DailyForecast>emptyList() : daily;
        }

        public static String formatTemp(double tempC, boolean useFahrenheit) {
            double val = useFahrenheit ? (tempC * 9.0 / 5.0 + 32.0) : tempC;
            return Math.round(val) + (useFahrenheit ? "°F" : "°C");
        }
    }
}
