package com.vietglass.tv.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.vietglass.tv.R;
import com.vietglass.tv.data.VietnamProvinces;
import com.vietglass.tv.data.WeatherClient;
import com.vietglass.tv.glass.LiquidGlassDrawable;

import java.util.List;

/**
 * Hộp chọn nhanh 63 tỉnh / thành phố Việt Nam bằng D-pad, kèm tìm kiếm & tự động theo IP.
 */
public final class CityPickerOverlay extends FrameLayout {
    public interface Listener {
        void onCitySelected(VietnamProvinces.Province province);
        void onDismiss();
    }

    private final LinearLayout listContainer;
    private final TextView statusText;
    private final int qualityMode;
    private final Listener listener;
    private final View initialFocusView;

    public CityPickerOverlay(
            final Context ctx,
            final WeatherClient weatherClient,
            int qualityMode,
            final Listener listener) {
        super(ctx);
        this.qualityMode = qualityMode;
        this.listener = listener;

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
        panel.setPadding(UiUtil.dp(ctx, 24), UiUtil.dp(ctx, 20), UiUtil.dp(ctx, 24), UiUtil.dp(ctx, 20));
        panel.setClickable(true);

        panel.addView(UiUtil.makeText(ctx, ctx.getString(R.string.city_picker_title), 19f, 0xFFFFFFFF, true));

        // Hàng tự động theo IP + Đóng
        LinearLayout topRow = new LinearLayout(ctx);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        trLp.topMargin = UiUtil.dp(ctx, 12);

        TextView autoBtn = UiUtil.makeGlassButton(ctx, ctx.getString(R.string.city_auto_ip), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    statusText.setText(ctx.getString(R.string.city_ip_detecting));
                    statusText.setVisibility(VISIBLE);
                    weatherClient.detectLocationByIp(new WeatherClient.Callback<VietnamProvinces.Province>() {
                        @Override
                        public void onSuccess(VietnamProvinces.Province data) {
                            listener.onCitySelected(data);
                        }

                        @Override
                        public void onError(Exception error) {
                            statusText.setText(ctx.getString(R.string.city_ip_failed));
                        }
                    });
                }
            });
        topRow.addView(autoBtn, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView closeBtn = UiUtil.makeGlassButton(ctx, ctx.getString(R.string.btn_close), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onDismiss();
                }
            });
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cLp.leftMargin = UiUtil.dp(ctx, 10);
        topRow.addView(closeBtn, cLp);
        panel.addView(topRow, trLp);

        // Thanh tìm kiếm địa điểm
        LinearLayout searchRow = new LinearLayout(ctx);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        srLp.topMargin = UiUtil.dp(ctx, 10);

        final EditText searchInput = new EditText(ctx);
        searchInput.setHint(ctx.getString(R.string.city_search_hint));
        searchInput.setHintTextColor(0x99CBD5E1);
        searchInput.setTextColor(0xFFFFFFFF);
        searchInput.setSingleLine(true);
        LiquidGlassDrawable inputBg = new LiquidGlassDrawable(UiUtil.dpf(ctx, 12), d);
        inputBg.setQualityMode(qualityMode);
        searchInput.setBackground(inputBg);
        searchInput.setPadding(UiUtil.dp(ctx, 14), UiUtil.dp(ctx, 10), UiUtil.dp(ctx, 14), UiUtil.dp(ctx, 10));
        searchRow.addView(searchInput, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView searchBtn = UiUtil.makeGlassButton(ctx, ctx.getString(R.string.city_search_btn), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    String q = searchInput.getText().toString().trim();
                    if (q.isEmpty()) {
                        populateProvinces(VietnamProvinces.ALL);
                        statusText.setVisibility(GONE);
                        return;
                    }
                    statusText.setText(ctx.getString(R.string.city_searching));
                    statusText.setVisibility(VISIBLE);
                    weatherClient.searchCity(q, new WeatherClient.Callback<List<VietnamProvinces.Province>>() {
                        @Override
                        public void onSuccess(List<VietnamProvinces.Province> data) {
                            if (data.isEmpty()) {
                                statusText.setText(ctx.getString(R.string.city_not_found));
                            } else {
                                statusText.setVisibility(GONE);
                                populateProvinces(data.toArray(new VietnamProvinces.Province[0]));
                            }
                        }

                        @Override
                        public void onError(Exception error) {
                            statusText.setText(ctx.getString(R.string.weather_error_network));
                        }
                    });
                }
            });
        LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sbLp.leftMargin = UiUtil.dp(ctx, 10);
        searchRow.addView(searchBtn, sbLp);
        panel.addView(searchRow, srLp);

        statusText = UiUtil.makeText(ctx, "", 12.5f, 0xFF7DD3FC, false);
        statusText.setVisibility(GONE);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        stLp.topMargin = UiUtil.dp(ctx, 8);
        panel.addView(statusText, stLp);

        ScrollView scroll = new ScrollView(ctx);
        listContainer = new LinearLayout(ctx);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listContainer);
        LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, UiUtil.dp(ctx, 300));
        scLp.topMargin = UiUtil.dp(ctx, 12);
        panel.addView(scroll, scLp);

        populateProvinces(VietnamProvinces.ALL);

        addView(panel, new LayoutParams(UiUtil.dp(ctx, 480), LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        this.initialFocusView = autoBtn;
    }

    public View getInitialFocusView() {
        return initialFocusView;
    }

    private void populateProvinces(VietnamProvinces.Province[] items) {
        listContainer.removeAllViews();
        Context ctx = getContext();
        for (final VietnamProvinces.Province p : items) {
            TextView row = UiUtil.makeGlassButton(ctx, p.name, qualityMode, new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onCitySelected(p);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = UiUtil.dp(ctx, 6);
            listContainer.addView(row, lp);
        }
    }
}
