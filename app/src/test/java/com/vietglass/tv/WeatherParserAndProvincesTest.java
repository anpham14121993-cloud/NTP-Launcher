package com.vietglass.tv;

import com.vietglass.tv.data.VietnamProvinces;
import com.vietglass.tv.data.WeatherModels;
import com.vietglass.tv.data.WeatherParser;
import com.vietglass.tv.data.WmoWeatherVi;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class WeatherParserAndProvincesTest {
    private static final String SAMPLE_JSON = "{"
        + "\"current\":{\"temperature_2m\":26.4,\"relative_humidity_2m\":74,\"apparent_temperature\":28.1,\"is_day\":1,\"weather_code\":2,\"wind_speed_10m\":11.2},"
        + "\"daily\":{\"time\":[\"2026-12-28\",\"2026-12-29\"],\"weather_code\":[2,61],\"temperature_2m_max\":[28.0,25.0],\"temperature_2m_min\":[20.0,19.0]}"
        + "}";

    @Test
    public void parsesForecastAndRoundTripsCache() throws Exception {
        WeatherModels.WeatherData d = WeatherParser.parseOpenMeteoForecast(SAMPLE_JSON, "Hà Nội", 123456L);
        assertEquals("Hà Nội", d.locationName);
        assertEquals(26.4, d.tempC, 0.01);
        assertEquals(74, d.humidity);
        assertEquals(2, d.daily.size());
        assertEquals("26°C", WeatherModels.WeatherData.formatTemp(d.tempC, false));

        String cached = WeatherParser.toCacheJson(d);
        WeatherModels.WeatherData restored = WeatherParser.fromCacheJson(cached);
        assertNotNull(restored);
        assertEquals(d.locationName, restored.locationName);
        assertEquals(d.tempC, restored.tempC, 0.01);
        assertEquals(2, restored.daily.size());
    }

    @Test
    public void vietnamProvincesHasAll63UniqueEntries() {
        assertEquals(63, VietnamProvinces.ALL.length);
        Set<String> names = new HashSet<String>();
        for (VietnamProvinces.Province p : VietnamProvinces.ALL) {
            assertTrue("Tên tỉnh rỗng", p.name != null && !p.name.trim().isEmpty());
            assertTrue("Vĩ độ không hợp lệ: " + p.name, p.lat >= 8.0 && p.lat <= 24.0);
            assertTrue("Kinh độ không hợp lệ: " + p.name, p.lon >= 102.0 && p.lon <= 110.0);
            assertTrue("Trùng tỉnh: " + p.name, names.add(p.name));
        }
    }

    @Test
    public void wmoDescriptionsAreVietnamese() {
        assertEquals("Trời quang", WmoWeatherVi.describe(0));
        assertEquals("Dông có sấm sét", WmoWeatherVi.describe(95));
        assertTrue(WmoWeatherVi.isRainy(61));
    }
}
