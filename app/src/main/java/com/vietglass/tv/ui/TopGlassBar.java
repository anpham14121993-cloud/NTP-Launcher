package com.vietglass.tv.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.vietglass.tv.R;
import com.vietglass.tv.data.WeatherModels;
import com.vietglass.tv.data.WmoWeatherVi;
import com.vietglass.tv.glass.GlassIconView;
import com.vietglass.tv.glass.WeatherIconView;
import com.vietglass.tv.util.ViDateFormatter;

import java.util.Calendar;

/**
 * Thanh trên cùng tối giản, không khung nền và không viền:
 * Đồng hồ lớn, Ngày/Thứ tiếng Việt (+ Âm lịch tùy chọn), thời tiết, trạng thái mạng và các nút Cài đặt.
 * Khi focus chỉ hiện lớp nền mềm mờ không viền để biết đang chọn mục nào.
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

    private final LinearLayout weatherPill;
    private int defaultNetIconColor = 0xFFE2E8F0;

    public TopGlassBar(Context context, int qualityMode, final Listener listener) {
        super(context);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setClipChildren(false);
        setClipToPadding(false);

        // 1. Cụm đồng hồ & ngày tiếng Việt (hoàn toàn không khung, không viền)
        LinearLayout clockGroup = new LinearLayout(context);
        clockGroup.setOrientation(HORIZONTAL);
        clockGroup.setGravity(Gravity.CENTER_VERTICAL);
        clockGroup.setPadding(UiUtil.dp(context, 4), UiUtil.dp(context, 6), UiUtil.dp(context, 8), UiUtil.dp(context, 6));

        clockView = UiUtil.makeText(context, "--:--", 34f, 0xFFFFFFFF, true);
        applyTextShadow(clockView);
        clockGroup.addView(clockView);

        View divider = new View(context);
        divider.setBackgroundColor(0x55FFFFFF);
        LayoutParams divLp = new LayoutParams(Math.max(1, UiUtil.dp(context, 1)), UiUtil.dp(context, 32));
        divLp.leftMargin = UiUtil.dp(context, 14);
        divLp.rightMargin = UiUtil.dp(context, 14);
        clockGroup.addView(divider, divLp);

        LinearLayout dateCol = new LinearLayout(context);
        dateCol.setOrientation(VERTICAL);
        dateView = UiUtil.makeText(context, "", 14f, 0xFFF1F5F9, true);
        applyTextShadow(dateView);
        lunarView = UiUtil.makeText(context, "", 12f, 0xFFCBD5E1, false);
        applyTextShadow(lunarView);
        dateCol.addView(dateView);
        LayoutParams lunarLp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        lunarLp.topMargin = UiUtil.dp(context, 3);
        dateCol.addView(lunarView, lunarLp);
        clockGroup.addView(dateCol);

        addView(clockGroup);

        // Khoảng trống đẩy nhóm phải ra mép phải
        View spacer = new View(context);
        addView(spacer, new LayoutParams(0, 1, 1f));

        // 2. Thời tiết (không khung, không viền)
        weatherPill = new LinearLayout(context);
        weatherPill.setOrientation(HORIZONTAL);
        weatherPill.setGravity(Gravity.CENTER_VERTICAL);
        weatherPill.setBackground(null);
        weatherPill.setPadding(UiUtil.dp(context, 12), UiUtil.dp(context, 8), UiUtil.dp(context, 14), UiUtil.dp(context, 8));
        weatherPill.setFocusable(true);
        weatherPill.setClickable(true);
        weatherPill.setContentDescription(context.getString(R.string.cd_weather));
        weatherPill.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onWeatherClicked();
            }
        });

        weatherIcon = new WeatherIconView(context);
        LayoutParams wIconLp = new LayoutParams(UiUtil.dp(context, 32), UiUtil.dp(context, 32));
        wIconLp.rightMargin = UiUtil.dp(context, 9);
        weatherPill.addView(weatherIcon, wIconLp);

        LinearLayout wTextCol = new LinearLayout(context);
        wTextCol.setOrientation(VERTICAL);
        weatherTempView = UiUtil.makeText(context, "--°C", 18f, 0xFFF1F5F9, true);
        applyTextShadow(weatherTempView);
        weatherSubView = UiUtil.makeText(context, context.getString(R.string.weather_loading), 11.5f, 0xFFCBD5E1, false);
        applyTextShadow(weatherSubView);
        weatherSubView.setMaxWidth(UiUtil.dp(context, 180));
        weatherSubView.setSingleLine(true);
        weatherSubView.setEllipsize(TextUtils.TruncateAt.END);
        wTextCol.addView(weatherTempView);
        LayoutParams subLp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        subLp.topMargin = UiUtil.dp(context, 2);
        wTextCol.addView(weatherSubView, subLp);
        weatherPill.addView(wTextCol);

        final GradientDrawable weatherFocusBg = makeSoftFocusBg(context);
        weatherPill.setOnFocusChangeListener(new OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                v.setBackground(hasFocus ? weatherFocusBg : null);
                weatherTempView.setTextColor(hasFocus ? 0xFFFFFFFF : 0xFFF1F5F9);
                weatherSubView.setTextColor(hasFocus ? 0xFFE2E8F0 : 0xFFCBD5E1);
                UiUtil.animateFocus(v, hasFocus, 1.07f);
            }
        });

        LayoutParams wpLp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        wpLp.rightMargin = UiUtil.dp(context, 6);
        addView(weatherPill, wpLp);

        // 3. Trạng thái mạng (icon trắng đồng bộ, không khung, không viền)
        netIcon = new GlassIconView(context, GlassIconView.Icon.WIFI);
        netIcon.setIconColor(defaultNetIconColor);
        netLabel = UiUtil.makeText(context, context.getString(R.string.net_wifi), 13f, 0xFFE2E8F0, true);
        applyTextShadow(netLabel);
        LinearLayout netItem = makeFramelessAction(context, netIcon, netLabel, context.getString(R.string.cd_network),
            true, new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onNetworkClicked();
                }
            });
        LayoutParams netLp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        netLp.rightMargin = UiUtil.dp(context, 6);
        addView(netItem, netLp);

        // 4. Cài đặt TV (không khung, không viền)
        GlassIconView tvIcon = new GlassIconView(context, GlassIconView.Icon.TV_SETTINGS);
        tvIcon.setIconColor(0xFFE2E8F0);
        TextView tvLabel = UiUtil.makeText(context, context.getString(R.string.settings_tv_short), 13f, 0xFFE2E8F0, true);
        applyTextShadow(tvLabel);
        LinearLayout tvItem = makeFramelessAction(context, tvIcon, tvLabel, context.getString(R.string.cd_tv_settings),
            false, new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onTvSettingsClicked();
                }
            });
        LayoutParams tvLp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        tvLp.rightMargin = UiUtil.dp(context, 6);
        addView(tvItem, tvLp);

        // 5. Cài đặt NTP Launcher (không khung, không viền)
        GlassIconView gearIcon = new GlassIconView(context, GlassIconView.Icon.GEAR);
        gearIcon.setIconColor(0xFFE2E8F0);
        TextView gearLabel = UiUtil.makeText(context, context.getString(R.string.settings_short), 13f, 0xFFE2E8F0, true);
        applyTextShadow(gearLabel);
        LinearLayout settingsItem = makeFramelessAction(context, gearIcon, gearLabel, context.getString(R.string.cd_launcher_settings),
            false, new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onLauncherSettingsClicked();
                }
            });
        addView(settingsItem);
    }

    private LinearLayout makeFramelessAction(
            Context ctx,
            final GlassIconView icon,
            final TextView label,
            String contentDesc,
            final boolean isNetIcon,
            OnClickListener listener) {
        LinearLayout item = new LinearLayout(ctx);
        item.setOrientation(HORIZONTAL);
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setBackground(null);
        item.setPadding(UiUtil.dp(ctx, 12), UiUtil.dp(ctx, 10), UiUtil.dp(ctx, 12), UiUtil.dp(ctx, 10));
        item.setFocusable(true);
        item.setClickable(true);
        item.setContentDescription(contentDesc);
        item.setOnClickListener(listener);

        final GradientDrawable focusBg = makeSoftFocusBg(ctx);
        item.setOnFocusChangeListener(new OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                v.setBackground(hasFocus ? focusBg : null);
                label.setTextColor(hasFocus ? 0xFFFFFFFF : 0xFFE2E8F0);
                icon.setIconColor(hasFocus ? 0xFFFFFFFF : (isNetIcon ? defaultNetIconColor : 0xFFE2E8F0));
                UiUtil.animateFocus(v, hasFocus, 1.07f);
            }
        });

        LayoutParams icLp = new LayoutParams(UiUtil.dp(ctx, 18), UiUtil.dp(ctx, 18));
        icLp.rightMargin = UiUtil.dp(ctx, 6);
        item.addView(icon, icLp);
        item.addView(label);
        return item;
    }

    private static GradientDrawable makeSoftFocusBg(Context ctx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(0x2EFFFFFF);
        d.setCornerRadius(UiUtil.dpf(ctx, 14));
        return d;
    }

    private static void applyTextShadow(TextView tv) {
        tv.setShadowLayer(4f, 0f, 1.5f, 0x80000000);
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
        this.defaultNetIconColor = iconColor;
        netIcon.setIcon(icon);
        netIcon.setIconColor(iconColor);
        netLabel.setText(label);
    }

    public void setQualityMode(int qualityMode) {
        // Thanh trên cùng tối giản không khung nền nên không cần cập nhật shader
    }

    public View getWeatherButton() {
        return weatherPill;
    }
}
