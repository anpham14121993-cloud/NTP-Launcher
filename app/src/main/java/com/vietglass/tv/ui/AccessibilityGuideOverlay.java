package com.vietglass.tv.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.vietglass.tv.R;
import com.vietglass.tv.glass.LiquidGlassDrawable;

/**
 * Hướng dẫn bật Dịch vụ Hỗ trợ tiếp cận cho nút Home (100% tiếng Việt).
 */
public final class AccessibilityGuideOverlay extends FrameLayout {
    public interface Listener {
        void onOpenAccessibilitySettings();
        void onDismissLater();
    }

    private final View initialFocusView;

    public AccessibilityGuideOverlay(
            Context ctx,
            boolean isEnabled,
            int qualityMode,
            final Listener listener) {
        super(ctx);
        setBackgroundColor(0xA8020612);
        setClickable(true);
        setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onDismissLater();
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

        panel.addView(UiUtil.makeText(ctx, ctx.getString(R.string.a11y_guide_title), 20f, 0xFFFFFFFF, true));

        TextView status = UiUtil.makeText(
            ctx,
            ctx.getString(isEnabled ? R.string.a11y_guide_status_on : R.string.a11y_guide_status_off),
            13.5f,
            isEnabled ? 0xFF4ADE80 : 0xFFFDE047,
            true
        );
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sLp.topMargin = UiUtil.dp(ctx, 8);
        panel.addView(status, sLp);

        TextView intro = UiUtil.makeText(ctx, ctx.getString(R.string.a11y_guide_intro), 14f, 0xFFE2E8F0, false);
        intro.setLineSpacing(UiUtil.dpf(ctx, 3), 1f);
        LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        iLp.topMargin = UiUtil.dp(ctx, 12);
        panel.addView(intro, iLp);

        LiquidGlassDrawable stepsBg = new LiquidGlassDrawable(UiUtil.dpf(ctx, 14), d);
        stepsBg.setQualityMode(qualityMode);
        TextView steps = UiUtil.makeText(ctx, ctx.getString(R.string.a11y_guide_steps), 13.5f, 0xFFBAE6FD, false);
        steps.setLineSpacing(UiUtil.dpf(ctx, 5), 1f);
        steps.setBackground(stepsBg);
        steps.setPadding(UiUtil.dp(ctx, 16), UiUtil.dp(ctx, 14), UiUtil.dp(ctx, 16), UiUtil.dp(ctx, 14));
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        stLp.topMargin = UiUtil.dp(ctx, 14);
        stLp.bottomMargin = UiUtil.dp(ctx, 18);
        panel.addView(steps, stLp);

        LinearLayout actions = new LinearLayout(ctx);
        actions.setOrientation(LinearLayout.HORIZONTAL);

        TextView openBtn = UiUtil.makeGlassButton(ctx, ctx.getString(R.string.a11y_open_settings), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onOpenAccessibilitySettings();
                }
            });
        LinearLayout.LayoutParams obLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        obLp.rightMargin = UiUtil.dp(ctx, 12);
        actions.addView(openBtn, obLp);

        TextView laterBtn = UiUtil.makeGlassButton(ctx, ctx.getString(R.string.btn_later), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onDismissLater();
                }
            });
        actions.addView(laterBtn);
        panel.addView(actions);

        addView(panel, new LayoutParams(UiUtil.dp(ctx, 540), LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        this.initialFocusView = openBtn;
    }

    public View getInitialFocusView() {
        return initialFocusView;
    }
}
