package com.vietglass.tv;

import com.vietglass.tv.util.VietnameseLunarCalendar;
import com.vietglass.tv.util.VietnameseLunarCalendar.LunarDate;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class VietnameseLunarCalendarTest {
    @Test
    public void tet2025_isAtTy() {
        LunarDate d = VietnameseLunarCalendar.convertSolarToLunar(29, 1, 2025);
        assertEquals(1, d.day);
        assertEquals(1, d.month);
        assertEquals(2025, d.year);
        assertFalse(d.isLeapMonth);
        assertEquals("Ất Tỵ", VietnameseLunarCalendar.yearCanChi(d.year));
    }

    @Test
    public void tet2026_isBinhNgo() {
        LunarDate d = VietnameseLunarCalendar.convertSolarToLunar(17, 2, 2026);
        assertEquals(1, d.day);
        assertEquals(1, d.month);
        assertEquals(2026, d.year);
        assertFalse(d.isLeapMonth);
        assertEquals("Bính Ngọ", VietnameseLunarCalendar.yearCanChi(d.year));
    }

    @Test
    public void leapMonth2025_month6() {
        LunarDate d = VietnameseLunarCalendar.convertSolarToLunar(25, 7, 2025);
        assertEquals(1, d.day);
        assertEquals(6, d.month);
        assertTrue(d.isLeapMonth);
        assertEquals("1/6N", d.shortLabel());
    }

    @Test
    public void fullLabelContainsVietnamesePrefix() {
        LunarDate d = VietnameseLunarCalendar.convertSolarToLunar(17, 2, 2026);
        assertEquals("Âm lịch: Mùng 1 tháng Giêng, năm Bính Ngọ", d.fullVietnameseLabel());
    }
}
