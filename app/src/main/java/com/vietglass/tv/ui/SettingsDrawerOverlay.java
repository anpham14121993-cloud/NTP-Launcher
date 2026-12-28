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

import java.util.List;

/**
 * Ngăn Cài đặt Liquid Glass trượt bên phải với 5 nhóm chức năng 100% tiếng Việt.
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

    public SettingsDrawerOverlay(
            Context ctx,
            PrefsStore prefs,
            boolean a11yEnabled,
            List<AppInfo> hiddenApps,
            final Listener listener) {
        super(ctx);
        int qualityMode = prefs.getGlassQuality();
        float d = ctx.getResources().getDisplayMetrics().density;

        setBackgroundColor(0x70030814);
        setClickable(true);
        setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onDismiss();
            }
        });

        LiquidGlassDrawable drawerBg = new LiquidGlassDrawable(UiUtil.dpf(ctx, 22), d);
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
        TextView closeBtn = UiUtil.makeGlassButton(ctx, ctx.getString(R.string.btn_close), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onDismiss();
                }
            });
        header.addView(closeBtn);
        drawer.addView(header);

        ScrollView scroll = new ScrollView(ctx);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout content = new LinearLayout(ctx);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setClipChildren(false);
        content.setClipToPadding(false);

        // 1. Nút Home & Hỗ trợ tiếp cận
        addSectionHeader(ctx, content, ctx.getString(R.string.settings_sec_home));
        View firstFocus = addRow(ctx, content, ctx.getString(R.string.pref_a11y_status),
            ctx.getString(a11yEnabled ? R.string.state_on : R.string.state_off), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onOpenA11yGuide();
                }
            });
        addRow(ctx, content, ctx.getString(R.string.pref_home_override),
            ctx.getString(prefs.isHomeOverrideEnabled() ? R.string.state_on : R.string.state_off), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onToggleHomeOverride();
                }
            });
        addRow(ctx, content, ctx.getString(R.string.pref_home_double),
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
        addRow(ctx, content, ctx.getString(R.string.pref_wallpaper),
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
        addRow(ctx, content, ctx.getString(R.string.pref_glass_quality),
            glassLabel(ctx, prefs.getGlassQuality()), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onCycleGlassQuality();
                }
            });
        addRow(ctx, content, ctx.getString(R.string.pref_columns),
            ctx.getString(R.string.pref_columns_val, prefs.getGridColumns()), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onCycleColumns();
                }
            });
        addRow(ctx, content, ctx.getString(R.string.pref_show_labels),
            ctx.getString(prefs.isShowLabels() ? R.string.state_on : R.string.state_off), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onToggleLabels();
                }
            });
        addRow(ctx, content, ctx.getString(R.string.pref_merge_sideload),
            ctx.getString(prefs.isMergeSideload() ? R.string.state_on : R.string.state_off), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onToggleMergeSideload();
                }
            });

        // 3. Ngày giờ & Thời tiết
        addSectionHeader(ctx, content, ctx.getString(R.string.settings_sec_datetime_weather));
        addRow(ctx, content, ctx.getString(R.string.pref_city),
            prefs.getSelectedCity().name, qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onOpenCityPicker();
                }
            });
        addRow(ctx, content, ctx.getString(R.string.pref_temp_unit),
            prefs.isUseFahrenheit() ? "°F" : "°C", qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onToggleTempUnit();
                }
            });
        addRow(ctx, content, ctx.getString(R.string.pref_clock_24h),
            ctx.getString(prefs.isClock24h() ? R.string.clock_24h : R.string.clock_12h), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onToggleClock24h();
                }
            });
        addRow(ctx, content, ctx.getString(R.string.pref_lunar),
            ctx.getString(prefs.isShowLunar() ? R.string.state_on : R.string.state_off), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onToggleLunar();
                }
            });

        // 4. Quản lý ứng dụng
        addSectionHeader(ctx, content, ctx.getString(R.string.settings_sec_apps));
        addRow(ctx, content, ctx.getString(R.string.pref_show_sideload),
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
        addSectionHeader(ctx, content, ctx.getString(R.string.pref_hidden_apps, hiddenApps.size()));
        if (hiddenApps.isEmpty()) {
            TextView none = UiUtil.makeText(ctx, ctx.getString(R.string.hidden_apps_empty), 13f, 0xFF94A3B8, false);
            none.setPadding(UiUtil.dp(ctx, 4), UiUtil.dp(ctx, 4), 0, UiUtil.dp(ctx, 6));
            content.addView(none);
        } else {
            for (final AppInfo app : hiddenApps) {
                addRow(ctx, content, app.label, "Hiện lại", qualityMode, new OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        listener.onUnhideApp(app);
                    }
                });
            }
        }

        // 5. Hệ thống & Thông tin
        addSectionHeader(ctx, content, ctx.getString(R.string.settings_sec_system));
        addRow(ctx, content, ctx.getString(R.string.pref_open_tv_settings), "", qualityMode,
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

        // Hiệu ứng trượt kính mượt
        drawer.setTranslationX(UiUtil.dpf(ctx, 42));
        drawer.setAlpha(0f);
        drawer.animate().translationX(0f).alpha(1f).setDuration(190).start();

        firstFocus.requestFocus();
    }

    private void addSectionHeader(Context ctx, LinearLayout parent, String title) {
        TextView tv = UiUtil.makeText(ctx, title, 12.5f, 0xFF7DD3FC, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = UiUtil.dp(ctx, 14);
        lp.bottomMargin = UiUtil.dp(ctx, 4);
        parent.addView(tv, lp);
    }

    private View addRow(Context ctx, LinearLayout parent, String title, String value, int q, OnClickListener l) {
        LinearLayout row = UiUtil.makeGlassRowButton(ctx, title, value, q, l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = UiUtil.dp(ctx, 6);
        parent.addView(row, lp);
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
