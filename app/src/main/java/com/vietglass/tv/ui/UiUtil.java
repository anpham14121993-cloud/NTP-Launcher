package com.vietglass.tv.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.vietglass.tv.glass.LiquidGlassDrawable;

/**
 * Tiện ích tạo nút kính Liquid Glass, quy đổi dp & hiệu ứng phóng focus 60fps.
 */
public final class UiUtil {
    private static final OvershootInterpolator FOCUS_INTERP = new OvershootInterpolator(1.1f);

    private UiUtil() {
    }

    public static int dp(Context ctx, float value) {
        return Math.round(value * ctx.getResources().getDisplayMetrics().density);
    }

    public static float dpf(Context ctx, float value) {
        return value * ctx.getResources().getDisplayMetrics().density;
    }

    public static void animateFocus(View view, boolean focused, float targetScale) {
        float s = focused ? targetScale : 1.0f;
        view.animate()
            .scaleX(s)
            .scaleY(s)
            .setDuration(focused ? 165 : 130)
            .setInterpolator(FOCUS_INTERP)
            .withLayer()
            .start();
    }

    public static TextView makeText(Context ctx, String text, float sizeSp, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        tv.setTextColor(color);
        tv.setTypeface(Typeface.SANS_SERIF, bold ? Typeface.BOLD : Typeface.NORMAL);
        tv.setIncludeFontPadding(false);
        return tv;
    }

    public static TextView makeGlassButton(
            Context ctx, String label, int qualityMode, final View.OnClickListener listener) {
        final LiquidGlassDrawable bg = new LiquidGlassDrawable(dpf(ctx, 14), ctx.getResources().getDisplayMetrics().density);
        bg.setQualityMode(qualityMode);

        final TextView btn = makeText(ctx, label, 15f, 0xFFF8FAFC, true);
        btn.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        int ph = dp(ctx, 18);
        int pv = dp(ctx, 12);
        btn.setPadding(ph, pv, ph, pv);
        btn.setBackground(bg);
        btn.setFocusable(true);
        btn.setClickable(true);
        btn.setOnClickListener(listener);
        btn.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                bg.setFocusedState(hasFocus);
                animateFocus(v, hasFocus, 1.035f);
            }
        });
        return btn;
    }

    public static LinearLayout makeGlassRowButton(
            Context ctx, String title, String value, int qualityMode, View.OnClickListener listener) {
        final LiquidGlassDrawable bg = new LiquidGlassDrawable(dpf(ctx, 14), ctx.getResources().getDisplayMetrics().density);
        bg.setQualityMode(qualityMode);

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int ph = dp(ctx, 16);
        int pv = dp(ctx, 12);
        row.setPadding(ph, pv, ph, pv);
        row.setBackground(bg);
        row.setFocusable(true);
        row.setClickable(true);
        row.setOnClickListener(listener);
        row.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                bg.setFocusedState(hasFocus);
                animateFocus(v, hasFocus, 1.03f);
            }
        });

        TextView t = makeText(ctx, title, 14.5f, 0xFFF1F5F9, false);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(t, tLp);

        if (value != null && !value.isEmpty()) {
            TextView v = makeText(ctx, value, 13.5f, 0xFF7DD3FC, true);
            v.setPadding(dp(ctx, 10), 0, 0, 0);
            row.addView(v);
        }
        return row;
    }
}
