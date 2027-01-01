package com.vietglass.tv.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Outline;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.vietglass.tv.data.AppInfo;
import com.vietglass.tv.glass.LiquidGlassDrawable;

/**
 * Thẻ ứng dụng TV 16:9 hai lớp tách biệt:
 * - Lớp 1 (contentClipFrame): Bo góc cắt nội dung banner / icon / chữ cái dự phòng.
 * - Lớp 2 (borderOverlayView): Viền kính Liquid Glass vẽ ĐÈ LÊN TRÊN, không bị clipOut -> liền nét 100%.
 */
public final class AppCardView extends LinearLayout {
    public interface Listener {
        void onAppClicked(AppInfo app);
        void onAppLongPressed(AppInfo app, AppCardView card);
        void onAppFocused(AppCardView card);
        boolean onReorderKey(AppInfo app, int keyCode);
    }

    private final AppInfo appInfo;
    private final FrameLayout cardFrame;
    private final ImageView bannerView;
    private final ImageView iconView;
    private final TextView monogramView;
    private final LiquidGlassDrawable fillGlassBg;
    private final LiquidGlassDrawable borderGlassBg;
    private final TextView labelView;
    private boolean reorderActive = false;

    public AppCardView(
            Context context,
            final AppInfo appInfo,
            int cardWidthPx,
            boolean showLabel,
            int qualityMode,
            final Listener listener) {
        super(context);
        this.appInfo = appInfo;

        setOrientation(VERTICAL);
        setClipChildren(false);
        setClipToPadding(false);

        int cardHeightPx = Math.round(cardWidthPx * 9f / 16f);
        float density = context.getResources().getDisplayMetrics().density;
        final float outerRadius = UiUtil.dpf(context, 16);
        final int innerInset = UiUtil.dp(context, 2);
        final float innerRadius = Math.max(0f, outerRadius - innerInset);

        this.cardFrame = new FrameLayout(context);
        this.cardFrame.setFocusable(true);
        this.cardFrame.setClickable(true);
        this.cardFrame.setLongClickable(true);
        this.cardFrame.setClipChildren(false);
        this.cardFrame.setClipToPadding(false);

        // Lớp 1: Nội dung bo góc (không vẽ viền ở đây để tránh bị clipOut làm đứt nét)
        this.fillGlassBg = new LiquidGlassDrawable(innerRadius, density);
        this.fillGlassBg.setFillOnly(true);
        this.fillGlassBg.setQualityMode(qualityMode);

        FrameLayout contentClipFrame = new FrameLayout(context);
        contentClipFrame.setBackground(fillGlassBg);
        contentClipFrame.setClipToOutline(true);
        contentClipFrame.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), innerRadius);
            }
        });

        this.bannerView = new ImageView(context);
        this.bannerView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        this.bannerView.setVisibility(GONE);
        contentClipFrame.addView(bannerView, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ));

        int iconSize = Math.max(UiUtil.dp(context, 44), Math.round(cardHeightPx * 0.54f));
        this.iconView = new ImageView(context);
        this.iconView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        this.iconView.setVisibility(GONE);
        contentClipFrame.addView(iconView, new FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER));

        // Chữ cái đầu làm placeholder trong lúc tải & dự phòng nếu ứng dụng không có icon hợp lệ
        String initial = extractInitial(appInfo.label);
        this.monogramView = UiUtil.makeText(context, initial, 20f, 0xFFFFFFFF, true);
        this.monogramView.setGravity(Gravity.CENTER);
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setShape(GradientDrawable.OVAL);
        badgeBg.setColor(0x5538BDF8);
        this.monogramView.setBackground(badgeBg);
        int monoSize = Math.max(UiUtil.dp(context, 42), Math.round(cardHeightPx * 0.48f));
        contentClipFrame.addView(monogramView, new FrameLayout.LayoutParams(monoSize, monoSize, Gravity.CENTER));

        FrameLayout.LayoutParams contentLp = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        );
        contentLp.setMargins(innerInset, innerInset, innerInset, innerInset);
        this.cardFrame.addView(contentClipFrame, contentLp);

        // Lớp 2: Viền kính Liquid Glass vẽ ĐÈ LÊN TRÊN, không bị cắt góc ở bất kỳ DPI nào
        this.borderGlassBg = new LiquidGlassDrawable(outerRadius, density);
        this.borderGlassBg.setBorderOnly(true);
        this.borderGlassBg.setQualityMode(qualityMode);

        View borderOverlay = new View(context);
        borderOverlay.setBackground(borderGlassBg);
        borderOverlay.setClickable(false);
        borderOverlay.setFocusable(false);
        this.cardFrame.addView(borderOverlay, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ));

        addView(cardFrame, new LayoutParams(cardWidthPx, cardHeightPx));

        this.labelView = UiUtil.makeText(context, appInfo.label, 12.5f, 0xFFE2E8F0, false);
        this.labelView.setGravity(Gravity.CENTER);
        this.labelView.setSingleLine(true);
        this.labelView.setEllipsize(TextUtils.TruncateAt.END);
        LayoutParams labelLp = new LayoutParams(cardWidthPx, LayoutParams.WRAP_CONTENT);
        labelLp.topMargin = UiUtil.dp(context, 6);
        this.labelView.setVisibility(showLabel ? VISIBLE : GONE);
        addView(labelView, labelLp);

        this.cardFrame.setOnFocusChangeListener(new OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                fillGlassBg.setFocusedState(hasFocus);
                borderGlassBg.setFocusedState(hasFocus);
                UiUtil.animateFocus(AppCardView.this, hasFocus, 1.075f);
                labelView.setTextColor(hasFocus ? 0xFFFFFFFF : 0xFFE2E8F0);
                setTranslationZ(hasFocus ? UiUtil.dpf(getContext(), 6) : 0f);
                if (hasFocus) {
                    listener.onAppFocused(AppCardView.this);
                }
            }
        });

        this.cardFrame.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (reorderActive) {
                    listener.onReorderKey(appInfo, KeyEvent.KEYCODE_DPAD_CENTER);
                } else {
                    listener.onAppClicked(appInfo);
                }
            }
        });

        this.cardFrame.setOnLongClickListener(new OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                listener.onAppLongPressed(appInfo, AppCardView.this);
                return true;
            }
        });

        this.cardFrame.setOnKeyListener(new OnKeyListener() {
            @Override
            public boolean onKey(View v, int keyCode, KeyEvent event) {
                if (event.getAction() != KeyEvent.ACTION_DOWN) {
                    return false;
                }
                if (keyCode == KeyEvent.KEYCODE_MENU) {
                    listener.onAppLongPressed(appInfo, AppCardView.this);
                    return true;
                }
                if (reorderActive && (keyCode == KeyEvent.KEYCODE_DPAD_LEFT
                        || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
                        || keyCode == KeyEvent.KEYCODE_BACK)) {
                    return listener.onReorderKey(appInfo, keyCode);
                }
                return false;
            }
        });
    }

    public AppInfo getAppInfo() {
        return appInfo;
    }

    public View getFocusableView() {
        return cardFrame;
    }

    public void setArtwork(Bitmap bmp, boolean isBanner, int accentColor) {
        if (bmp == null || bmp.isRecycled()) {
            bannerView.setVisibility(GONE);
            iconView.setVisibility(GONE);
            monogramView.setVisibility(VISIBLE);
            fillGlassBg.setAccentColor(accentColor != 0 ? accentColor : 0xFF0EA5E9);
            return;
        }
        monogramView.setVisibility(GONE);
        if (isBanner) {
            bannerView.setImageBitmap(bmp);
            bannerView.setVisibility(VISIBLE);
            iconView.setVisibility(GONE);
            fillGlassBg.setAccentColor(0);
        } else {
            bannerView.setVisibility(GONE);
            iconView.setImageBitmap(bmp);
            iconView.setVisibility(VISIBLE);
            fillGlassBg.setAccentColor(accentColor);
        }
    }

    public void setReorderActive(boolean active) {
        this.reorderActive = active;
        this.fillGlassBg.setHighlighted(active);
        this.borderGlassBg.setHighlighted(active);
    }

    private static String extractInitial(String label) {
        if (label == null) return "?";
        String trimmed = label.trim();
        if (trimmed.isEmpty()) return "?";
        return trimmed.substring(0, 1).toUpperCase();
    }
}
