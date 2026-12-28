package com.vietglass.tv.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.vietglass.tv.R;
import com.vietglass.tv.data.AppInfo;
import com.vietglass.tv.glass.LiquidGlassDrawable;

/**
 * Menu kính nổi khi nhấn giữ OK hoặc phím Menu trên ứng dụng.
 */
public final class AppContextMenuOverlay extends FrameLayout {
    public interface Listener {
        void onOpen(AppInfo app);
        void onToggleFavorite(AppInfo app);
        void onStartMove(AppInfo app);
        void onHide(AppInfo app);
        void onAppInfo(AppInfo app);
        void onUninstall(AppInfo app);
        void onDismiss();
    }

    public AppContextMenuOverlay(
            Context ctx,
            final AppInfo app,
            boolean isFavorite,
            int qualityMode,
            final Listener listener) {
        super(ctx);
        setBackgroundColor(0x88030814);
        setClickable(true);
        setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onDismiss();
            }
        });

        float d = ctx.getResources().getDisplayMetrics().density;
        LiquidGlassDrawable panelBg = new LiquidGlassDrawable(UiUtil.dpf(ctx, 22), d);
        panelBg.setElevatedPanel(true);
        panelBg.setQualityMode(qualityMode);

        LinearLayout panel = new LinearLayout(ctx);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(panelBg);
        panel.setPadding(UiUtil.dp(ctx, 24), UiUtil.dp(ctx, 20), UiUtil.dp(ctx, 24), UiUtil.dp(ctx, 20));
        panel.setClickable(true);

        TextView title = UiUtil.makeText(ctx, app.label, 19f, 0xFFFFFFFF, true);
        panel.addView(title);
        TextView pkg = UiUtil.makeText(ctx, app.packageName, 11.5f, 0xFF94A3B8, false);
        LinearLayout.LayoutParams pkgLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pkgLp.topMargin = UiUtil.dp(ctx, 3);
        pkgLp.bottomMargin = UiUtil.dp(ctx, 14);
        panel.addView(pkg, pkgLp);

        View firstBtn = addAction(ctx, panel, ctx.getString(R.string.menu_open), qualityMode, new OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onOpen(app);
            }
        });
        addAction(ctx, panel, ctx.getString(isFavorite ? R.string.menu_unpin : R.string.menu_pin), qualityMode,
            new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onToggleFavorite(app);
                }
            });
        if (isFavorite) {
            addAction(ctx, panel, ctx.getString(R.string.menu_move), qualityMode, new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onStartMove(app);
                }
            });
        }
        addAction(ctx, panel, ctx.getString(R.string.menu_hide), qualityMode, new OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onHide(app);
            }
        });
        addAction(ctx, panel, ctx.getString(R.string.menu_info), qualityMode, new OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onAppInfo(app);
            }
        });
        if (!app.isSystemApp) {
            addAction(ctx, panel, ctx.getString(R.string.menu_uninstall), qualityMode, new OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onUninstall(app);
                }
            });
        }

        LayoutParams panelLp = new LayoutParams(UiUtil.dp(ctx, 340), LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        addView(panel, panelLp);

        firstBtn.requestFocus();
    }

    private View addAction(Context ctx, LinearLayout parent, String label, int qualityMode, OnClickListener listener) {
        TextView btn = UiUtil.makeGlassButton(ctx, label, qualityMode, listener);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = UiUtil.dp(ctx, 7);
        parent.addView(btn, lp);
        return btn;
    }
}
