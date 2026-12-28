package com.vietglass.tv.ui;

import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.vietglass.tv.R;
import com.vietglass.tv.data.WeatherModels;
import com.vietglass.tv.data.WmoWeatherVi;
import com.vietglass.tv.glass.GlassIconView;
import com.vietglass.tv.glass.LiquidGlassDrawable;
import com.vietglass.tv.glass.WeatherIconView;
import com.vietglass.tv.util.ViDateFormatter;

import java.util.Calendar;

/**
 * Thanh Liquid Glass trên cùng: Đồng hồ lớn, Ngày/Thứ tiếng Việt (+ Âm lịch tùy chọn),
 * thẻ Thời tiết, trạng thái mạng và các nút Cài đặt.
 */
public final class TopGlassBar extends LinearLayout {
    public interface Listener {
        void onWeatherClicked();
        void onNetworkClicked();
        void onTvSettingsClicked();
        void onLauncherSettingsClicked();
    }

    private final TextView clockView;
    private final TextView dateView;
    private final TextView lunarView;
    private final WeatherIconView weatherIcon;
    private final TextView weatherTempView;
    private final TextView weatherSubView;
    private final GlassIconView netIcon;
    private final TextView netLabel;

    private final LiquidGlassDrawable clockBg;
    private final LiquidGlassDrawable weatherBg;
    private final LiquidGlassDrawable netBg;
    private final LiquidGlassDrawable tvSettingsBg;
    private final LiquidGlassDrawable settingsBg;

    private final LinearLayout weatherPill;

    public TopGlassBar(Context context, int qualityMode, final Listener listener) {
        super(context);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setClipChildren(false);
        setClipToPadding(false);

        float d = context.getResources().getDisplayMetrics().density;
        float r = UiUtil.dpf(context, 18);

        // 1. Cụm đồng hồ & ngày tiếng Việt
        clockBg = new LiquidGlassDrawable(r, d);
        clockBg.setQualityMode(qualityMode);
        LinearLayout clockPill = new LinearLayout(context);
        clockPill.setOrientation(HORIZONTAL);
        clockPill.setGravity(Gravity.CENTER_VERTICAL);
        clockPill.setBackground(clockBg);
        clockPill.setPadding(UiUtil.dp(context, 20), UiUtil.dp(context, 10), UiUtil.dp(context, 22), UiUtil.dp(context, 10));

        clockView = UiUtil.makeText(context, "--:--", 30f, 0xFFFFFFFF, true);
        clockPill.addView(clockView);

        View divider = new View(context);
        divider.setBackgroundColor(0x44FFFFFF);
        LayoutParams divLp = new LayoutParams(Math.max(1, UiUtil.dp(context, 1)), UiUtil.dp(context, 30));
        divLp.leftMargin = UiUtil.dp(context, 14);
        divLp.rightMargin = UiUtil.dp(context, 14);
        clockPill.addView(divider, divLp);

        LinearLayout dateCol = new LinearLayout(context);
        dateCol.setOrientation(VERTICAL);
        dateView = UiUtil.makeText(context, "", 13.5f, 0xFFF1F5F9, true);
        lunarView = UiUtil.makeText(context, "", 11.5f, 0xFFBAE6FD, false);
        dateCol.addView(dateView);
        LayoutParams lunarLp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        lunarLp.topMargin = UiUtil.dp(context, 3);
        dateCol.addView(lunarView, lunarLp);
        clockPill.addView(dateCol);

        addView(clockPill);

        // Khoảng trống đẩy nhóm phải ra mép phải
        View spacer = new View(context);
        addView(spacer, new LayoutParams(0, 1, 1f));

        // 2. Thẻ thời tiết (focusable)
        weatherBg = new LiquidGlassDrawable(r, d);
        weatherBg.setQualityMode(qualityMode);
        weatherPill = new LinearLayout(context);
        weatherPill.setOrientation(HORIZONTAL);
        weatherPill.setGravity(Gravity.CENTER_VERTICAL);
        weatherPill.setBackground(weatherBg);
        weatherPill.setPadding(UiUtil.dp(context, 14), UiUtil.dp(context, 8), UiUtil.dp(context, 18), UiUtil.dp(context, 8));
        weatherPill.setFocusable(true);
        weatherPill.setClickable(true);
        weatherPill.setContentDescription(context.getString(R.string.cd_weather));
        weatherPill.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onWeatherClicked();
            }
        });
        weatherPill.setOnFocusChangeListener(new OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                weatherBg.setFocusedState(hasFocus);
                UiUtil.animateFocus(v, hasFocus, 1.06f);
            }
        });

        weatherIcon = new WeatherIconView(context);
        LayoutParams wIconLp = new LayoutParams(UiUtil.dp(context, 32), UiUtil.dp(context, 32));
        wIconLp.rightMargin = UiUtil.dp(context, 10);
        weatherPill.addView(weatherIcon, wIconLp);

        LinearLayout wTextCol = new LinearLayout(context);
        wTextCol.setOrientation(VERTICAL);
        weatherTempView = UiUtil.makeText(context, "--°C", 17f, 0xFFFFFFFF, true);
        weatherSubView = UiUtil.makeText(context, context.getString(R.string.weather_loading), 11.5f, 0xFFCBD5E1, false);
        weatherSubView.setMaxWidth(UiUtil.dp(context, 175));
        weatherSubView.setSingleLine(true);
        weatherSubView.setEllipsize(TextUtils.TruncateAt.END);
        wTextCol.addView(weatherTempView);
        LayoutParams subLp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        subLp.topMargin = UiUtil.dp(context, 2);
        wTextCol.addView(weatherSubView, subLp);
        weatherPill.addView(wTextCol);

        LayoutParams wpLp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        wpLp.rightMargin = UiUtil.dp(context, 10);
        addView(weatherPill, wpLp);

        // 3. Nút trạng thái mạng
        netBg = new LiquidGlassDrawable(r, d);
        netBg.setQualityMode(qualityMode);
        netIcon = new GlassIconView(context, GlassIconView.Icon.WIFI);
        netLabel = UiUtil.makeText(context, context.getString(R.string.net_wifi), 12.5f, 0xFFF1F5F9, true);
        LinearLayout netPill = makeIconPill(context, netBg, netIcon, netLabel, context.getString(R.string.cd_network),
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onNetworkClicked();
                }
            });
        LayoutParams netLp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        netLp.rightMargin = UiUtil.dp(context, 10);
        addView(netPill, netLp);

        // 4. Nút Cài đặt TV
        tvSettingsBg = new LiquidGlassDrawable(r, d);
        tvSettingsBg.setQualityMode(qualityMode);
        GlassIconView tvIcon = new GlassIconView(context, GlassIconView.Icon.TV_SETTINGS);
        LinearLayout tvPill = makeIconPill(context, tvSettingsBg, tvIcon,
            UiUtil.makeText(context, context.getString(R.string.settings_tv_short), 12.5f, 0xFFF1F5F9, true),
            context.getString(R.string.cd_tv_settings),
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onTvSettingsClicked();
                }
            });
        LayoutParams tvLp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        tvLp.rightMargin = UiUtil.dp(context, 10);
        addView(tvPill, tvLp);

        // 5. Nút Cài đặt Việt Glass TV
        settingsBg = new LiquidGlassDrawable(r, d);
        settingsBg.setQualityMode(qualityMode);
        GlassIconView gearIcon = new GlassIconView(context, GlassIconView.Icon.GEAR);
        LinearLayout settingsPill = makeIconPill(context, settingsBg, gearIcon,
            UiUtil.makeText(context, context.getString(R.string.settings_short), 12.5f, 0xFFF1F5F9, true),
            context.getString(R.string.cd_launcher_settings),
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onLauncherSettingsClicked();
                }
            });
        addView(settingsPill);
    }

    private LinearLayout makeIconPill(
            Context ctx,
            final LiquidGlassDrawable bg,
            GlassIconView icon,
            TextView label,
            String contentDesc,
            OnClickListener listener) {
        LinearLayout pill = new LinearLayout(ctx);
        pill.setOrientation(HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setBackground(bg);
        pill.setPadding(UiUtil.dp(ctx, 13), UiUtil.dp(ctx, 12), UiUtil.dp(ctx, 14), UiUtil.dp(ctx, 12));
        pill.setFocusable(true);
        pill.setClickable(true);
        pill.setContentDescription(contentDesc);
        pill.setOnClickListener(listener);
        pill.setOnFocusChangeListener(new OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                bg.setFocusedState(hasFocus);
                UiUtil.animateFocus(v, hasFocus, 1.07f);
            }
        });
        LayoutParams icLp = new LayoutParams(UiUtil.dp(ctx, 18), UiUtil.dp(ctx, 18));
        icLp.rightMargin = UiUtil.dp(ctx, 6);
        pill.addView(icon, icLp);
        pill.addView(label);
        return pill;
    }

    public void updateClock(boolean use24h, boolean showLunar) {
        Calendar cal = Calendar.getInstance();
        clockView.setText(ViDateFormatter.formatTime(cal, use24h));
        dateView.setText(ViDateFormatter.formatFullDate(cal));
        if (showLunar) {
            lunarView.setText(ViDateFormatter.formatLunarDate(cal));
            lunarView.setVisibility(VISIBLE);
        } else {
            lunarView.setVisibility(GONE);
        }
    }

    public void updateWeather(WeatherModels.WeatherData data, boolean useFahrenheit, String cityFallback) {
        if (data == null) {
            weatherTempView.setText("--" + (useFahrenheit ? "°F" : "°C"));
            weatherSubView.setText(cityFallback);
            weatherIcon.setIconType(WmoWeatherVi.IconType.PARTLY_CLOUDY_DAY);
            return;
        }
        weatherTempView.setText(WeatherModels.WeatherData.formatTemp(data.tempC, useFahrenheit));
        weatherSubView.setText(WmoWeatherVi.describe(data.weatherCode) + " · " + data.locationName);
        weatherIcon.setIconType(WmoWeatherVi.iconFor(data.weatherCode, data.isDay));
    }

    public void updateNetwork(GlassIconView.Icon icon, String label, int iconColor) {
        netIcon.setIcon(icon);
        netIcon.setIconColor(iconColor);
        netLabel.setText(label);
    }

    public void setQualityMode(int qualityMode) {
        clockBg.setQualityMode(qualityMode);
        weatherBg.setQualityMode(qualityMode);
        netBg.setQualityMode(qualityMode);
        tvSettingsBg.setQualityMode(qualityMode);
        settingsBg.setQualityMode(qualityMode);
    }

    public View getWeatherButton() {
        return weatherPill;
    }
}
