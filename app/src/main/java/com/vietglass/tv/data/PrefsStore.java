package com.vietglass.tv.data;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Lưu trữ cài đặt siêu nhẹ bằng SharedPreferences sẵn có của Android.
 */
public final class PrefsStore {
    private static final String PREF_NAME = "vietglass_prefs";

    private static final String KEY_FAVORITES = "favorites";
    private static final String KEY_HIDDEN = "hidden";
    private static final String KEY_HOME_OVERRIDE = "home_override";
    private static final String KEY_HOME_DOUBLE = "home_double";
    private static final String KEY_A11Y_DISMISSED = "a11y_dismissed";
    private static final String KEY_WALLPAPER_PRESET = "wallpaper_preset";
    private static final String KEY_WALLPAPER_URI = "wallpaper_uri";
    private static final String KEY_GLASS_QUALITY = "glass_quality";
    private static final String KEY_COLUMNS = "columns";
    private static final String KEY_SHOW_LABELS = "show_labels";
    private static final String KEY_SHOW_SIDELOAD = "show_sideload";
    private static final String KEY_MERGE_SIDELOAD = "merge_sideload";
    private static final String KEY_CLOCK_24H = "clock_24h";
    private static final String KEY_SHOW_LUNAR = "show_lunar";
    private static final String KEY_USE_FAHRENHEIT = "use_fahrenheit";
    private static final String KEY_CITY_NAME = "city_name";
    private static final String KEY_CITY_LAT = "city_lat";
    private static final String KEY_CITY_LON = "city_lon";
    private static final String KEY_WEATHER_CACHE = "weather_cache";

    public static final int HOME_DOUBLE_OFF = 0;
    public static final int HOME_DOUBLE_SETTINGS = 1;
    public static final int HOME_DOUBLE_TV_SETTINGS = 2;

    public static final int WALLPAPER_AUTO = 0;
    public static final int WALLPAPER_OCEAN = 1;
    public static final int WALLPAPER_AURORA = 2;
    public static final int WALLPAPER_SUNSET = 3;
    public static final int WALLPAPER_GRAPHITE = 4;
    public static final int WALLPAPER_CUSTOM = 5;

    public static final int GLASS_AUTO = 0;
    public static final int GLASS_HIGH = 1;
    public static final int GLASS_SMOOTH = 2;

    private final SharedPreferences sp;

    public PrefsStore(Context context) {
        this.sp = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public List<String> getFavorites() {
        String raw = sp.getString(KEY_FAVORITES, "");
        List<String> out = new ArrayList<String>();
        if (raw != null && !raw.trim().isEmpty()) {
            for (String s : raw.split(",")) {
                String t = s.trim();
                if (!t.isEmpty() && !out.contains(t)) {
                    out.add(t);
                }
            }
        }
        return out;
    }

    public void setFavorites(List<String> pkgs) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < pkgs.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(pkgs.get(i));
        }
        sp.edit().putString(KEY_FAVORITES, sb.toString()).apply();
    }

    public Set<String> getHidden() {
        Set<String> stored = sp.getStringSet(KEY_HIDDEN, null);
        return stored == null ? new HashSet<String>() : new HashSet<String>(stored);
    }

    public void setHidden(Set<String> pkgs) {
        sp.edit().putStringSet(KEY_HIDDEN, new HashSet<String>(pkgs)).apply();
    }

    public boolean isHomeOverrideEnabled() {
        return sp.getBoolean(KEY_HOME_OVERRIDE, true);
    }

    public void setHomeOverrideEnabled(boolean enabled) {
        sp.edit().putBoolean(KEY_HOME_OVERRIDE, enabled).apply();
    }

    public int getHomeDoubleAction() {
        return sp.getInt(KEY_HOME_DOUBLE, HOME_DOUBLE_SETTINGS);
    }

    public void setHomeDoubleAction(int action) {
        sp.edit().putInt(KEY_HOME_DOUBLE, action).apply();
    }

    public boolean isA11yBannerDismissed() {
        return sp.getBoolean(KEY_A11Y_DISMISSED, false);
    }

    public void setA11yBannerDismissed(boolean dismissed) {
        sp.edit().putBoolean(KEY_A11Y_DISMISSED, dismissed).apply();
    }

    public int getWallpaperPreset() {
        return sp.getInt(KEY_WALLPAPER_PRESET, WALLPAPER_AUTO);
    }

    public void setWallpaperPreset(int preset) {
        sp.edit().putInt(KEY_WALLPAPER_PRESET, preset).apply();
    }

    public String getCustomWallpaperUri() {
        return sp.getString(KEY_WALLPAPER_URI, "");
    }

    public void setCustomWallpaperUri(String uri) {
        sp.edit().putString(KEY_WALLPAPER_URI, uri == null ? "" : uri)
            .putInt(KEY_WALLPAPER_PRESET, WALLPAPER_CUSTOM).apply();
    }

    public int getGlassQuality() {
        return sp.getInt(KEY_GLASS_QUALITY, GLASS_AUTO);
    }

    public void setGlassQuality(int q) {
        sp.edit().putInt(KEY_GLASS_QUALITY, q).apply();
    }

    public int getGridColumns() {
        int cols = sp.getInt(KEY_COLUMNS, 5);
        return (cols < 4 || cols > 6) ? 5 : cols;
    }

    public void setGridColumns(int cols) {
        sp.edit().putInt(KEY_COLUMNS, cols).apply();
    }

    public boolean isShowLabels() {
        return sp.getBoolean(KEY_SHOW_LABELS, true);
    }

    public void setShowLabels(boolean show) {
        sp.edit().putBoolean(KEY_SHOW_LABELS, show).apply();
    }

    public boolean isShowSideload() {
        return sp.getBoolean(KEY_SHOW_SIDELOAD, true);
    }

    public void setShowSideload(boolean show) {
        sp.edit().putBoolean(KEY_SHOW_SIDELOAD, show).apply();
    }

    public boolean isMergeSideload() {
        return sp.getBoolean(KEY_MERGE_SIDELOAD, false);
    }

    public void setMergeSideload(boolean merge) {
        sp.edit().putBoolean(KEY_MERGE_SIDELOAD, merge).apply();
    }

    public boolean isClock24h() {
        return sp.getBoolean(KEY_CLOCK_24H, true);
    }

    public void setClock24h(boolean use24h) {
        sp.edit().putBoolean(KEY_CLOCK_24H, use24h).apply();
    }

    public boolean isShowLunar() {
        return sp.getBoolean(KEY_SHOW_LUNAR, true);
    }

    public void setShowLunar(boolean show) {
        sp.edit().putBoolean(KEY_SHOW_LUNAR, show).apply();
    }

    public boolean isUseFahrenheit() {
        return sp.getBoolean(KEY_USE_FAHRENHEIT, false);
    }

    public void setUseFahrenheit(boolean f) {
        sp.edit().putBoolean(KEY_USE_FAHRENHEIT, f).apply();
    }

    public VietnamProvinces.Province getSelectedCity() {
        String name = sp.getString(KEY_CITY_NAME, VietnamProvinces.DEFAULT.name);
        double lat = Double.longBitsToDouble(
            sp.getLong(KEY_CITY_LAT, Double.doubleToRawLongBits(VietnamProvinces.DEFAULT.lat)));
        double lon = Double.longBitsToDouble(
            sp.getLong(KEY_CITY_LON, Double.doubleToRawLongBits(VietnamProvinces.DEFAULT.lon)));
        return new VietnamProvinces.Province(name, lat, lon);
    }

    public void setSelectedCity(VietnamProvinces.Province p) {
        sp.edit()
            .putString(KEY_CITY_NAME, p.name)
            .putLong(KEY_CITY_LAT, Double.doubleToRawLongBits(p.lat))
            .putLong(KEY_CITY_LON, Double.doubleToRawLongBits(p.lon))
            .apply();
    }

    public String getWeatherCacheJson() {
        return sp.getString(KEY_WEATHER_CACHE, "");
    }

    public void setWeatherCacheJson(String json) {
        sp.edit().putString(KEY_WEATHER_CACHE, json == null ? "" : json).apply();
    }

    public static List<String> defaultSuggestedFavorites() {
        return Arrays.asList(
            "com.google.android.youtube.tv",
            "com.netflix.ninja",
            "com.fpt.play",
            "com.vtv.vtvgo"
        );
    }
}
