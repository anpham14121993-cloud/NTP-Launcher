package com.vietglass.tv.util;

import java.util.Calendar;
import java.util.Locale;

/**
 * Định dạng ngày/giờ hoàn toàn bằng tiếng Việt, không phụ thuộc ngôn ngữ hệ thống.
 */
public final class ViDateFormatter {
    public static final Locale VI_LOCALE = new Locale("vi", "VN");

    private static final String[] WEEKDAYS_FULL = {
        "Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy"
    };

    private static final String[] WEEKDAYS_SHORT = {
        "CN", "T2", "T3", "T4", "T5", "T6", "T7"
    };

    private ViDateFormatter() {
    }

    public static String formatTime(Calendar cal, boolean use24h) {
        int minute = cal.get(Calendar.MINUTE);
        if (use24h) {
            int hour24 = cal.get(Calendar.HOUR_OF_DAY);
            return twoDigits(hour24) + ":" + twoDigits(minute);
        }
        int hour12 = cal.get(Calendar.HOUR);
        if (hour12 == 0) {
            hour12 = 12;
        }
        boolean isPm = cal.get(Calendar.AM_PM) == Calendar.PM;
        return twoDigits(hour12) + ":" + twoDigits(minute) + (isPm ? " CH" : " SA");
    }

    public static String formatFullDate(Calendar cal) {
        int dow = cal.get(Calendar.DAY_OF_WEEK);
        int day = cal.get(Calendar.DAY_OF_MONTH);
        int month = cal.get(Calendar.MONTH) + 1;
        int year = cal.get(Calendar.YEAR);
        String weekday = (dow >= 1 && dow <= 7) ? WEEKDAYS_FULL[dow - 1] : "";
        return weekday + ", " + day + " tháng " + month + ", " + year;
    }

    public static String formatLunarDate(Calendar cal) {
        int day = cal.get(Calendar.DAY_OF_MONTH);
        int month = cal.get(Calendar.MONTH) + 1;
        int year = cal.get(Calendar.YEAR);
        return VietnameseLunarCalendar.convertSolarToLunar(day, month, year).fullVietnameseLabel();
    }

    public static String formatClockFromMillis(long timeMs) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(timeMs);
        return formatTime(cal, true);
    }

    /**
     * Chuyển chuỗi ngày ISO "YYYY-MM-DD" thành nhãn ngắn tiếng Việt (Hôm nay / T2..CN + dd/MM).
     */
    public static String formatForecastDayShort(String dateIso, int dayIndex) {
        if (dayIndex == 0) {
            return "Hôm nay";
        }
        if (dateIso == null || dateIso.length() < 10) {
            return "";
        }
        try {
            int y = Integer.parseInt(dateIso.substring(0, 4));
            int m = Integer.parseInt(dateIso.substring(5, 7));
            int d = Integer.parseInt(dateIso.substring(8, 10));
            Calendar cal = Calendar.getInstance();
            cal.clear();
            cal.set(y, m - 1, d);
            int dow = cal.get(Calendar.DAY_OF_WEEK);
            String label = (dow >= 1 && dow <= 7) ? WEEKDAYS_SHORT[dow - 1] : "";
            return label + " " + d + "/" + m;
        } catch (NumberFormatException ignored) {
            return dateIso;
        }
    }

    private static String twoDigits(int n) {
        return (n < 10 ? "0" : "") + n;
    }
}
