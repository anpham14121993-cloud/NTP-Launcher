package com.vietglass.tv;

import com.vietglass.tv.util.ViDateFormatter;

import org.junit.Test;

import java.util.Calendar;
import java.util.Locale;

import static org.junit.Assert.assertEquals;

public class ViDateFormatterTest {
    @Test
    public void formatsVietnameseRegardlessOfJvmLocale() {
        Locale prev = Locale.getDefault();
        try {
            Locale.setDefault(Locale.US);
            Calendar cal = Calendar.getInstance();
            cal.clear();
            cal.set(2026, Calendar.DECEMBER, 28, 18, 15, 0);

            assertEquals("18:15", ViDateFormatter.formatTime(cal, true));
            assertEquals("06:15 CH", ViDateFormatter.formatTime(cal, false));
            assertEquals("Thứ Hai, 28 tháng 12, 2026", ViDateFormatter.formatFullDate(cal));
        } finally {
            Locale.setDefault(prev);
        }
    }

    @Test
    public void formatsForecastDayShort() {
        assertEquals("Hôm nay", ViDateFormatter.formatForecastDayShort("2026-12-28", 0));
        assertEquals("T3 29/12", ViDateFormatter.formatForecastDayShort("2026-12-29", 1));
    }
}
