package com.vietglass.tv.data;

import android.os.Handler;
import android.os.Looper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Tải thời tiết Open-Meteo (miễn phí, không cần API key) bằng HttpURLConnection thuần.
 */
public final class WeatherClient {
    public interface Callback<T> {
        void onSuccess(T data);
        void onError(Exception error);
    }

    private static final int TIMEOUT_MS = 8000;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public void fetchWeather(final String cityName, final double lat, final double lon,
                             final Callback<WeatherModels.WeatherData> callback) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    String url = String.format(
                        Locale.US,
                        "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f"
                            + "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m"
                            + "&daily=weather_code,temperature_2m_max,temperature_2m_min"
                            + "&timezone=auto&forecast_days=5",
                        lat, lon
                    );
                    String body = httpGet(url);
                    final WeatherModels.WeatherData data =
                        WeatherParser.parseOpenMeteoForecast(body, cityName, System.currentTimeMillis());
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onSuccess(data);
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onError(e);
                        }
                    });
                }
            }
        });
    }

    public void searchCity(final String query, final Callback<List<VietnamProvinces.Province>> callback) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    String encoded = URLEncoder.encode(query.trim(), "UTF-8");
                    String url = "https://geocoding-api.open-meteo.com/v1/search?name="
                        + encoded + "&count=8&language=vi&format=json";
                    String body = httpGet(url);
                    final List<VietnamProvinces.Province> list = WeatherParser.parseGeocoding(body);
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onSuccess(list);
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onError(e);
                        }
                    });
                }
            }
        });
    }

    public void detectLocationByIp(final Callback<VietnamProvinces.Province> callback) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    String body = httpGet("https://get.geojs.io/v1/ip/geo.json");
                    final VietnamProvinces.Province p = WeatherParser.parseGeoIp(body);
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onSuccess(p);
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onError(e);
                        }
                    });
                }
            }
        });
    }

    public void shutdown() {
        executor.shutdownNow();
    }

    private static String httpGet(String urlStr) throws IOException {
        HttpURLConnection conn = null;
        InputStream in = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setRequestProperty("Accept", "application/json");
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new IOException("HTTP " + code);
            }
            in = conn.getInputStream();
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (IOException ignored) {
                }
            }
            if (conn != null) {
                conn.disconnect();
            }
        }
    }
}
