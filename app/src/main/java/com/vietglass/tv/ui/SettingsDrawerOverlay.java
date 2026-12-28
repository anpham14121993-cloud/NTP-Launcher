package com.vietglass.tv.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.vietglass.tv.R;
import com.vietglass.tv.data.AppInfo;
import com.vietglass.tv.data.PrefsStore;
import com.vietglass.tv.glass.LiquidGlassDrawable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ngăn Cài đặt Liquid Glass trượt bên phải với 5 nhóm chức năng 100% tiếng Việt.
 * Cập nhật giá trị tại chỗ (in-place) để tuyệt đối không bị nhảy focus hay reset vị trí cuộn.
 */
public final class SettingsDrawerOverlay extends FrameLayout {
    public interface Listener {
        void onOpenA11yGuide();
        void onToggleHomeOverride();
        void onCycleHomeDouble();
        void onOpenStockLauncher();
        void onCycleWallpaper();
        void onPickCustomWallpaper();
        void onCycleGlassQuality();
        void onCycleColumns();
        void onToggleLabels();
        void onToggleMergeSideload();
        void onOpenCityPicker();
        void onToggleTempUnit();
        void onToggleClock24h();
        void onToggleLunar();
        void onToggleShowSideload();
        void onUnhideApp(AppInfo app);
        void onReloadApps();
        void onOpenTvSettings();
        void onDismiss();
    }

    private final LiquidGlassDrawable drawerBg;
    private final TextView closeBtn;
    private final List<UiUtil.SettingRow> allRows = new ArrayList<UiUtil.SettingRow>();
    private final List<View> baseFocusOrder = new ArrayList<View>();
    private final Map<String, View> hiddenRowMap = new LinkedHashMap<String, View>();

    private final UiUtil.SettingRow rowA11y;
    private final UiUtil.SettingRow rowHomeOverride;
    private final UiUtil.SettingRow rowHomeDouble;
    private final UiUtil.SettingRow rowWallpaper;
    private final UiUtil.SettingRow rowGlassQuality;
    private final UiUtil.SettingRow rowColumns;
    private final UiUtil.SettingRow rowShowLabels;
    private final UiUtil.SettingRow rowMergeSideload;
    private final UiUtil.SettingRow rowCity;
    private final UiUtil.SettingRow rowTempUnit;
    private final UiUtil.SettingRow rowClock24h;
    private final UiUtil.SettingRow rowLunar;
    private final UiUtil.SettingRow rowShowSideload;

    private final TextView hiddenHeader;
    private final LinearLayout hiddenContainer;
    private final TextView hiddenEmptyView;
    private final UiUtil.SettingRow rowOpenTvSettings;

    private final View initialFocusView;

    public SettingsDrawerOverlay(
            Context ctx,
            PrefsStore prefs,
            boolean a11yEnabled,
            List<AppInfo> hiddenApps,
            final Listener listener) {
        super(ctx);
        int qualityMode = prefs.getGlassQuality();
        float d = ctx.getResources().getDisplayMetrics().density;

        setBackgroundColor(0xA0020612);
        setClickable(true);
        setFocusable(false);
        setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onDismiss();
            }
        });

        drawerBg = new LiquidGlassDrawable(UiUtil.dpf(ctx, 22), d);
        drawerBg.setElevatedPanel(true);
        drawerBg.setQualityMode(qualityMode);

        LinearLayout drawer = new LinearLayout(ctx);
        drawer.setOrientation(LinearLayout.VERTICAL);
        drawer.setBackground(drawerBg);
        drawer.setPadding(UiUtil.dp(ctx, 22), UiUtil.dp(ctx, 20), UiUtil.dp(ctx, 22), UiUtil.dp(ctx, 20));
        drawer.setClickable(true);

        // Tiêu đề + Đóng
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(UiUtil.makeText(ctx, ctx.getString(R.string.settings_title), 18.5f, 0xFFFFFFFF, true),
            new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        closeBtn = UiUtil.makeGlassButton(ctx, ctx.getString(R.string.btn_close), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onDismiss();
                }
            });
        closeBtn.setId(View.generateViewId());
        header.addView(closeBtn);
        drawer.addView(header);

        ScrollView scroll = new ScrollView(ctx);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout content = new LinearLayout(ctx);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setClipChildren(false);
        content.setClipToPadding(false);
        int sidePad = UiUtil.dp(ctx, 4);
        content.setPadding(sidePad, UiUtil.dp(ctx, 2), sidePad, UiUtil.dp(ctx, 10));

        // 1. Nút Home & Hỗ trợ tiếp cận
        addSectionHeader(ctx, content, ctx.getString(R.string.settings_sec_home));
        rowA11y = addRow(ctx, content, ctx.getString(R.string.pref_a11y_status),
            ctx.getString(a11yEnabled ? R.string.state_on : R.string.state_off), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onOpenA11yGuide();
                }
            });
        rowHomeOverride = addRow(ctx, content, ctx.getString(R.string.pref_home_override),
            ctx.getString(prefs.isHomeOverrideEnabled() ? R.string.state_on : R.string.state_off), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onToggleHomeOverride();
                }
            });
        rowHomeDouble = addRow(ctx, content, ctx.getString(R.string.pref_home_double),
            homeDoubleLabel(ctx, prefs.getHomeDoubleAction()), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onCycleHomeDouble();
                }
            });
        addRow(ctx, content, ctx.getString(R.string.pref_open_stock_launcher), "", qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onOpenStockLauncher();
                }
            });

        // 2. Giao diện & Hiệu ứng kính
        addSectionHeader(ctx, content, ctx.getString(R.string.settings_sec_appearance));
        rowWallpaper = addRow(ctx, content, ctx.getString(R.string.pref_wallpaper),
            wallpaperLabel(ctx, prefs.getWallpaperPreset()), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onCycleWallpaper();
                }
            });
        addRow(ctx, content, ctx.getString(R.string.pref_pick_wallpaper), "", qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onPickCustomWallpaper();
                }
            });
        rowGlassQuality = addRow(ctx, content, ctx.getString(R.string.pref_glass_quality),
            glassLabel(ctx, prefs.getGlassQuality()), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onCycleGlassQuality();
                }
            });
        rowColumns = addRow(ctx, content, ctx.getString(R.string.pref_columns),
            ctx.getString(R.string.pref_columns_val, prefs.getGridColumns()), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onCycleColumns();
                }
            });
        rowShowLabels = addRow(ctx, content, ctx.getString(R.string.pref_show_labels),
            ctx.getString(prefs.isShowLabels() ? R.string.state_on : R.string.state_off), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onToggleLabels();
                }
            });
        rowMergeSideload = addRow(ctx, content, ctx.getString(R.string.pref_merge_sideload),
            ctx.getString(prefs.isMergeSideload() ? R.string.state_on : R.string.state_off), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onToggleMergeSideload();
                }
            });

        // 3. Ngày giờ & Thời tiết
        addSectionHeader(ctx, content, ctx.getString(R.string.settings_sec_datetime_weather));
        rowCity = addRow(ctx, content, ctx.getString(R.string.pref_city),
            prefs.getSelectedCity().name, qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onOpenCityPicker();
                }
            });
        rowTempUnit = addRow(ctx, content, ctx.getString(R.string.pref_temp_unit),
            prefs.isUseFahrenheit() ? "°F" : "°C", qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onToggleTempUnit();
                }
            });
        rowClock24h = addRow(ctx, content, ctx.getString(R.string.pref_clock_24h),
            ctx.getString(prefs.isClock24h() ? R.string.clock_24h : R.string.clock_12h), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onToggleClock24h();
                }
            });
        rowLunar = addRow(ctx, content, ctx.getString(R.string.pref_lunar),
            ctx.getString(prefs.isShowLunar() ? R.string.state_on : R.string.state_off), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onToggleLunar();
                }
            });

        // 4. Quản lý ứng dụng
        addSectionHeader(ctx, content, ctx.getString(R.string.settings_sec_apps));
        rowShowSideload = addRow(ctx, content, ctx.getString(R.string.pref_show_sideload),
            ctx.getString(prefs.isShowSideload() ? R.string.state_on : R.string.state_off), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onToggleShowSideload();
                }
            });
        addRow(ctx, content, ctx.getString(R.string.pref_reload_apps), "", qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onReloadApps();
                }
            });

        hiddenHeader = addSectionHeader(ctx, content, ctx.getString(R.string.pref_hidden_apps, hiddenApps.size()));
        hiddenContainer = new LinearLayout(ctx);
        hiddenContainer.setOrientation(LinearLayout.VERTICAL);
        hiddenContainer.setClipChildren(false);
        hiddenContainer.setClipToPadding(false);
        content.addView(hiddenContainer, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        hiddenEmptyView = UiUtil.makeText(ctx, ctx.getString(R.string.hidden_apps_empty), 13f, 0xFF94A3B8, false);
        hiddenEmptyView.setPadding(UiUtil.dp(ctx, 4), UiUtil.dp(ctx, 4), 0, UiUtil.dp(ctx, 6));
        hiddenContainer.addView(hiddenEmptyView);

        for (final AppInfo app : hiddenApps) {
            UiUtil.SettingRow r = UiUtil.makeSettingRow(ctx, app.label, "Hiện lại", qualityMode,
                new OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        listener.onUnhideApp(app);
                    }
                });
            r.view.setId(View.generateViewId());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = UiUtil.dp(ctx, 6);
            hiddenContainer.addView(r.view, lp);
            allRows.add(r);
            hiddenRowMap.put(app.packageName, r.view);
        }
        hiddenEmptyView.setVisibility(hiddenApps.isEmpty() ? VISIBLE : GONE);

        // 5. Hệ thống & Thông tin
        addSectionHeader(ctx, content, ctx.getString(R.string.settings_sec_system));
        rowOpenTvSettings = addRow(ctx, content, ctx.getString(R.string.pref_open_tv_settings), "", qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onOpenTvSettings();
                }
            });
        TextView info = UiUtil.makeText(ctx, ctx.getString(R.string.pref_app_info), 12f, 0xFF94A3B8, false);
        info.setLineSpacing(UiUtil.dpf(ctx, 3), 1f);
        info.setPadding(UiUtil.dp(ctx, 4), UiUtil.dp(ctx, 14), 0, UiUtil.dp(ctx, 10));
        content.addView(info);

        scroll.addView(content);
        LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        scLp.topMargin = UiUtil.dp(ctx, 12);
        drawer.addView(scroll, scLp);

        LayoutParams dLp = new LayoutParams(UiUtil.dp(ctx, 400), LayoutParams.MATCH_PARENT, Gravity.END);
        dLp.setMargins(0, UiUtil.dp(ctx, 18), UiUtil.dp(ctx, 18), UiUtil.dp(ctx, 18));
        addView(drawer, dLp);

        rewireFocusChain();

        // Hiệu ứng trượt kính mượt khi mới mở
        drawer.setTranslationX(UiUtil.dpf(ctx, 42));
        drawer.setAlpha(0f);
        drawer.animate().translationX(0f).alpha(1f).setDuration(190).start();

        this.initialFocusView = rowA11y.view;
    }

    public View getInitialFocusView() {
        return initialFocusView;
    }

    /**
     * Cập nhật toàn bộ nhãn giá trị và chất lượng kính ngay tại chỗ — giữ nguyên focus & vị trí cuộn.
     */
    public void refreshValues(PrefsStore prefs, boolean a11yEnabled) {
        Context ctx = getContext();
        int qualityMode = prefs.getGlassQuality();
        drawerBg.setQualityMode(qualityMode);
        for (UiUtil.SettingRow r : allRows) {
            r.bg.setQualityMode(qualityMode);
        }

        rowA11y.setValue(ctx.getString(a11yEnabled ? R.string.state_on : R.string.state_off));
        rowHomeOverride.setValue(ctx.getString(prefs.isHomeOverrideEnabled() ? R.string.state_on : R.string.state_off));
        rowHomeDouble.setValue(homeDoubleLabel(ctx, prefs.getHomeDoubleAction()));
        rowWallpaper.setValue(wallpaperLabel(ctx, prefs.getWallpaperPreset()));
        rowGlassQuality.setValue(glassLabel(ctx, qualityMode));
        rowColumns.setValue(ctx.getString(R.string.pref_columns_val, prefs.getGridColumns()));
        rowShowLabels.setValue(ctx.getString(prefs.isShowLabels() ? R.string.state_on : R.string.state_off));
        rowMergeSideload.setValue(ctx.getString(prefs.isMergeSideload() ? R.string.state_on : R.string.state_off));
        rowCity.setValue(prefs.getSelectedCity().name);
        rowTempUnit.setValue(prefs.isUseFahrenheit() ? "°F" : "°C");
        rowClock24h.setValue(ctx.getString(prefs.isClock24h() ? R.string.clock_24h : R.string.clock_12h));
        rowLunar.setValue(ctx.getString(prefs.isShowLunar() ? R.string.state_on : R.string.state_off));
        rowShowSideload.setValue(ctx.getString(prefs.isShowSideload() ? R.string.state_on : R.string.state_off));
    }

    /**
     * Xóa 1 dòng ứng dụng đã hiện lại và chuyển focus mượt sang dòng kế cận.
     */
    public void removeHiddenApp(String packageName) {
        View removed = hiddenRowMap.remove(packageName);
        if (removed == null) {
            return;
        }
        int idxInHidden = hiddenContainer.indexOfChild(removed);
        hiddenContainer.removeView(removed);
        hiddenHeader.setText(getContext().getString(R.string.pref_hidden_apps, hiddenRowMap.size()));
        hiddenEmptyView.setVisibility(hiddenRowMap.isEmpty() ? VISIBLE : GONE);
        rewireFocusChain();

        // Chuyển focus sang dòng kế cận thay vì nhảy về đầu menu
        if (!hiddenRowMap.isEmpty()) {
            View next = null;
            for (int i = idxInHidden; i < hiddenContainer.getChildCount(); i++) {
                View c = hiddenContainer.getChildAt(i);
                if (c != hiddenEmptyView && c.isFocusable()) {
                    next = c;
                    break;
                }
            }
            if (next == null) {
                for (int i = hiddenContainer.getChildCount() - 1; i >= 0; i--) {
                    View c = hiddenContainer.getChildAt(i);
                    if (c != hiddenEmptyView && c.isFocusable()) {
                        next = c;
                        break;
                    }
                }
            }
            if (next != null) {
                next.requestFocus();
                return;
            }
        }
        rowOpenTvSettings.view.requestFocus();
    }

    private void rewireFocusChain() {
        List<View> chain = new ArrayList<View>();
        chain.add(closeBtn);
        for (View v : baseFocusOrder) {
            if (v != rowOpenTvSettings.view) {
                chain.add(v);
            }
        }
        for (View v : hiddenRowMap.values()) {
            chain.add(v);
        }
        chain.add(rowOpenTvSettings.view);

        int n = chain.size();
        for (int i = 0; i < n; i++) {
            View cur = chain.get(i);
            View up = (i == 0) ? cur : chain.get(i - 1);
            View down = (i == n - 1) ? cur : chain.get(i + 1);
            cur.setNextFocusUpId(up.getId());
            cur.setNextFocusDownId(down.getId());
            cur.setNextFocusLeftId(cur.getId());
            cur.setNextFocusRightId(cur.getId());
        }
    }

    private TextView addSectionHeader(Context ctx, LinearLayout parent, String title) {
        TextView tv = UiUtil.makeText(ctx, title, 12.5f, 0xFF7DD3FC, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = UiUtil.dp(ctx, 14);
        lp.bottomMargin = UiUtil.dp(ctx, 4);
        parent.addView(tv, lp);
        return tv;
    }

    private UiUtil.SettingRow addRow(
            Context ctx, LinearLayout parent, String title, String value, int q, OnClickListener l) {
        UiUtil.SettingRow row = UiUtil.makeSettingRow(ctx, title, value, q, l);
        row.view.setId(View.generateViewId());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = UiUtil.dp(ctx, 6);
        parent.addView(row.view, lp);
        allRows.add(row);
        baseFocusOrder.add(row.view);
        return row;
    }

    private static String homeDoubleLabel(Context ctx, int mode) {
        if (mode == PrefsStore.HOME_DOUBLE_SETTINGS) return ctx.getString(R.string.pref_home_double_settings);
        if (mode == PrefsStore.HOME_DOUBLE_TV_SETTINGS) return ctx.getString(R.string.pref_home_double_tv_settings);
        return ctx.getString(R.string.pref_home_double_off);
    }

    private static String wallpaperLabel(Context ctx, int preset) {
        switch (preset) {
            case PrefsStore.WALLPAPER_OCEAN: return ctx.getString(R.string.wallpaper_ocean);
            case PrefsStore.WALLPAPER_AURORA: return ctx.getString(R.string.wallpaper_aurora);
            case PrefsStore.WALLPAPER_SUNSET: return ctx.getString(R.string.wallpaper_sunset);
            case PrefsStore.WALLPAPER_GRAPHITE: return ctx.getString(R.string.wallpaper_graphite);
            case PrefsStore.WALLPAPER_CUSTOM: return ctx.getString(R.string.wallpaper_custom);
            default: return ctx.getString(R.string.wallpaper_auto);
        }
    }

    private static String glassLabel(Context ctx, int quality) {
        if (quality == PrefsStore.GLASS_HIGH) return ctx.getString(R.string.glass_high);
        if (quality == PrefsStore.GLASS_SMOOTH) return ctx.getString(R.string.glass_smooth);
        return ctx.getString(R.string.glass_auto);
    }
}
