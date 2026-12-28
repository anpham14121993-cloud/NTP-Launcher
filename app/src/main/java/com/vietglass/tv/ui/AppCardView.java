package com.vietglass.tv.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Outline;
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
import com.vietglass.tv.glass.GlassIconView;
import com.vietglass.tv.glass.LiquidGlassDrawable;

/**
 * Thẻ ứng dụng Liquid Glass chuẩn TV 16:9:
 * - Tự hiển thị banner 16:9 cho ứng dụng TV.
 * - Tự bọc thẻ kính pha màu đặc trưng cho ứng dụng cài ngoài (Sideload) không có banner.
 * - Hỗ trợ nhấn OK mở app, nhấn giữ OK / Menu mở tùy chọn, Trái/Phải khi đang di chuyển vị trí.
 */
public final class AppCardView extends LinearLayout {
    public interface Listener {
        void onAppClicked(AppInfo app);
        void onAppLongPressed(AppInfo app, AppCardView card);
        boolean onReorderKey(AppInfo app, int keyCode);
    }

    private final AppInfo appInfo;
    private final Listener listener;
    private final FrameLayout cardFrame;
    private final ImageView bannerView;
    private final ImageView iconView;
    private final LiquidGlassDrawable glassBg;
    private final GlassIconView pinBadge;
    private final TextView labelView;
    private boolean reorderActive = false;

    public AppCardView(
            Context context,
            final AppInfo appInfo,
            int cardWidthPx,
            boolean showLabel,
            boolean isFavorite,
            int qualityMode,
            final Listener listener) {
        super(context);
        this.appInfo = appInfo;
        this.listener = listener;

        setOrientation(VERTICAL);
        setClipChildren(false);
        setClipToPadding(false);

        int cardHeightPx = Math.round(cardWidthPx * 9f / 16f);
        final float radius = UiUtil.dpf(context, 16);

        this.glassBg = new LiquidGlassDrawable(radius, context.getResources().getDisplayMetrics().density);
        this.glassBg.setQualityMode(qualityMode);

        this.cardFrame = new FrameLayout(context);
        this.cardFrame.setBackground(glassBg);
        this.cardFrame.setFocusable(true);
        this.cardFrame.setClickable(true);
        this.cardFrame.setLongClickable(true);
        this.cardFrame.setClipToOutline(true);
        this.cardFrame.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        });

        this.bannerView = new ImageView(context);
        this.bannerView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        this.bannerView.setVisibility(GONE);
        this.cardFrame.addView(bannerView, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ));

        int iconSize = Math.max(UiUtil.dp(context, 42), Math.round(cardHeightPx * 0.50f));
        this.iconView = new ImageView(context);
        this.iconView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        FrameLayout.LayoutParams iconLp = new FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER);
        this.cardFrame.addView(iconView, iconLp);

        this.pinBadge = new GlassIconView(context, GlassIconView.Icon.STAR);
        this.pinBadge.setIconColor(0xFFFDE047);
        int badgeSize = UiUtil.dp(context, 14);
        FrameLayout.LayoutParams badgeLp = new FrameLayout.LayoutParams(badgeSize, badgeSize, Gravity.TOP | Gravity.END);
        badgeLp.setMargins(0, UiUtil.dp(context, 8), UiUtil.dp(context, 8), 0);
        this.pinBadge.setVisibility(isFavorite ? VISIBLE : GONE);
        this.cardFrame.addView(pinBadge, badgeLp);

        // Chừa viền mỏng bên ngoài cho vầng kính phản quang
        int pad = UiUtil.dp(context, 2);
        this.cardFrame.setPadding(pad, pad, pad, pad);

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
                glassBg.setFocusedState(hasFocus);
                UiUtil.animateFocus(AppCardView.this, hasFocus, 1.075f);
                labelView.setTextColor(hasFocus ? 0xFFFFFFFF : 0xFFE2E8F0);
                if (hasFocus) {
                    setTranslationZ(UiUtil.dpf(getContext(), 6));
                } else {
                    setTranslationZ(0f);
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
            return;
        }
        if (isBanner) {
            bannerView.setImageBitmap(bmp);
            bannerView.setVisibility(VISIBLE);
            iconView.setVisibility(GONE);
            glassBg.setAccentColor(0);
        } else {
            bannerView.setVisibility(GONE);
            iconView.setImageBitmap(bmp);
            iconView.setVisibility(VISIBLE);
            glassBg.setAccentColor(accentColor);
        }
    }

    public void setReorderActive(boolean active) {
        this.reorderActive = active;
        this.glassBg.setHighlighted(active);
    }

    public void setFavoriteBadge(boolean favorite) {
        this.pinBadge.setVisibility(favorite ? VISIBLE : GONE);
    }
}
