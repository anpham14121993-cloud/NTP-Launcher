package com.vietglass.tv.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.vietglass.tv.R;
import com.vietglass.tv.data.WeatherModels;
import com.vietglass.tv.data.WmoWeatherVi;
import com.vietglass.tv.glass.LiquidGlassDrawable;
import com.vietglass.tv.glass.WeatherIconView;
import com.vietglass.tv.util.ViDateFormatter;

/**
 * Hộp thoại Liquid Glass chi tiết thời tiết & dự báo 5 ngày bằng tiếng Việt.
 */
public final class WeatherOverlay extends FrameLayout {
    public interface Listener {
        void onChangeCity();
        void onRefresh();
        void onDismiss();
    }

    private final View initialFocusView;

    public WeatherOverlay(
            Context ctx,
            WeatherModels.WeatherData data,
            String cityName,
            boolean useFahrenheit,
            int qualityMode,
            final Listener listener) {
        super(ctx);
        setBackgroundColor(0xA8020612);
        setClickable(true);
        setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onDismiss();
            }
        });

        float d = ctx.getResources().getDisplayMetrics().density;
        LiquidGlassDrawable panelBg = new LiquidGlassDrawable(UiUtil.dpf(ctx, 24), d);
        panelBg.setElevatedPanel(true);
        panelBg.setQualityMode(qualityMode);

        LinearLayout panel = new LinearLayout(ctx);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(panelBg);
        panel.setPadding(UiUtil.dp(ctx, 28), UiUtil.dp(ctx, 22), UiUtil.dp(ctx, 28), UiUtil.dp(ctx, 22));
        panel.setClickable(true);

        // Tiêu đề
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = UiUtil.makeText(ctx,
            data != null ? data.locationName : cityName, 21f, 0xFFFFFFFF, true);
        header.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        if (data != null && data.updatedAtMs > 0) {
            String upd = ctx.getString(R.string.weather_updated_at, ViDateFormatter.formatClockFromMillis(data.updatedAtMs));
            header.addView(UiUtil.makeText(ctx, upd, 12f, 0xFF94A3B8, false));
        }
        panel.addView(header);

        if (data == null) {
            TextView empty = UiUtil.makeText(ctx, ctx.getString(R.string.weather_no_data), 16f, 0xFFCBD5E1, false);
            LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            eLp.topMargin = UiUtil.dp(ctx, 20);
            eLp.bottomMargin = UiUtil.dp(ctx, 20);
            panel.addView(empty, eLp);
        } else {
            // Thông tin hiện tại
            LinearLayout currentRow = new LinearLayout(ctx);
            currentRow.setOrientation(LinearLayout.HORIZONTAL);
            currentRow.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams crLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            crLp.topMargin = UiUtil.dp(ctx, 16);
            crLp.bottomMargin = UiUtil.dp(ctx, 18);

            WeatherIconView bigIcon = new WeatherIconView(ctx);
            bigIcon.setIconType(WmoWeatherVi.iconFor(data.weatherCode, data.isDay));
            LinearLayout.LayoutParams biLp = new LinearLayout.LayoutParams(UiUtil.dp(ctx, 68), UiUtil.dp(ctx, 68));
            biLp.rightMargin = UiUtil.dp(ctx, 16);
            currentRow.addView(bigIcon, biLp);

            LinearLayout tempCol = new LinearLayout(ctx);
            tempCol.setOrientation(LinearLayout.VERTICAL);
            tempCol.addView(UiUtil.makeText(ctx,
                WeatherModels.WeatherData.formatTemp(data.tempC, useFahrenheit), 38f, 0xFFFFFFFF, true));
            tempCol.addView(UiUtil.makeText(ctx,
                WmoWeatherVi.describe(data.weatherCode), 15f, 0xFFBAE6FD, false));
            currentRow.addView(tempCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            // 3 chỉ số phụ
            LinearLayout statsCol = new LinearLayout(ctx);
            statsCol.setOrientation(LinearLayout.VERTICAL);
            statsCol.addView(UiUtil.makeText(ctx,
                ctx.getString(R.string.weather_feels_like) + ": "
                    + WeatherModels.WeatherData.formatTemp(data.feelsLikeC, useFahrenheit),
                13.5f, 0xFFE2E8F0, false));
            TextView humTv = UiUtil.makeText(ctx,
                ctx.getString(R.string.weather_humidity) + ": " + data.humidity + "%",
                13.5f, 0xFFE2E8F0, false);
            humTv.setPadding(0, UiUtil.dp(ctx, 6), 0, UiUtil.dp(ctx, 6));
            statsCol.addView(humTv);
            statsCol.addView(UiUtil.makeText(ctx,
                ctx.getString(R.string.weather_wind) + ": " + Math.round(data.windKmh) + " km/h",
                13.5f, 0xFFE2E8F0, false));
            currentRow.addView(statsCol);
            panel.addView(currentRow, crLp);

            // Dự báo 5 ngày
            if (!data.daily.isEmpty()) {
                panel.addView(UiUtil.makeText(ctx, ctx.getString(R.string.weather_forecast_5d), 13.5f, 0xFF7DD3FC, true));
                LinearLayout strip = new LinearLayout(ctx);
                strip.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams stripLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                stripLp.topMargin = UiUtil.dp(ctx, 10);
                stripLp.bottomMargin = UiUtil.dp(ctx, 18);

                for (int i = 0; i < data.daily.size(); i++) {
                    WeatherModels.DailyForecast f = data.daily.get(i);
                    LiquidGlassDrawable dayBg = new LiquidGlassDrawable(UiUtil.dpf(ctx, 14), d);
                    dayBg.setQualityMode(qualityMode);
                    LinearLayout dayCard = new LinearLayout(ctx);
                    dayCard.setOrientation(LinearLayout.VERTICAL);
                    dayCard.setGravity(Gravity.CENTER_HORIZONTAL);
                    dayCard.setBackground(dayBg);
                    dayCard.setPadding(UiUtil.dp(ctx, 10), UiUtil.dp(ctx, 10), UiUtil.dp(ctx, 10), UiUtil.dp(ctx, 10));

                    dayCard.addView(UiUtil.makeText(ctx,
                        ViDateFormatter.formatForecastDayShort(f.dateIso, i), 12f, 0xFFF1F5F9, true));

                    WeatherIconView dIcon = new WeatherIconView(ctx);
                    dIcon.setIconType(WmoWeatherVi.iconFor(f.weatherCode, true));
                    LinearLayout.LayoutParams diLp = new LinearLayout.LayoutParams(UiUtil.dp(ctx, 30), UiUtil.dp(ctx, 30));
                    diLp.topMargin = UiUtil.dp(ctx, 6);
                    diLp.bottomMargin = UiUtil.dp(ctx, 6);
                    dayCard.addView(dIcon, diLp);

                    String hiLo = WeatherModels.WeatherData.formatTemp(f.maxC, useFahrenheit)
                        + " / " + WeatherModels.WeatherData.formatTemp(f.minC, useFahrenheit);
                    dayCard.addView(UiUtil.makeText(ctx, hiLo, 11.5f, 0xFFBAE6FD, false));

                    LinearLayout.LayoutParams dcLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                    if (i > 0) dcLp.leftMargin = UiUtil.dp(ctx, 8);
                    strip.addView(dayCard, dcLp);
                }
                panel.addView(strip, stripLp);
            }
        }

        // Hàng nút hành động
        LinearLayout actions = new LinearLayout(ctx);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        TextView btnCity = UiUtil.makeGlassButton(ctx, ctx.getString(R.string.weather_change_city), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onChangeCity();
                }
            });
        TextView btnRefresh = UiUtil.makeGlassButton(ctx, ctx.getString(R.string.weather_refresh), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onRefresh();
                }
            });
        TextView btnClose = UiUtil.makeGlassButton(ctx, ctx.getString(R.string.btn_close), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onDismiss();
                }
            });

        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bLp.rightMargin = UiUtil.dp(ctx, 10);
        actions.addView(btnCity, bLp);

        LinearLayout.LayoutParams bLp2 = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bLp2.rightMargin = UiUtil.dp(ctx, 10);
        actions.addView(btnRefresh, bLp2);
        actions.addView(btnClose);

        panel.addView(actions);
        addView(panel, new LayoutParams(UiUtil.dp(ctx, 640), LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        this.initialFocusView = btnCity;
    }

    public View getInitialFocusView() {
        return initialFocusView;
    }
}
