package com.vietglass.tv.glass;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import com.vietglass.tv.data.PrefsStore;
import com.vietglass.tv.data.WmoWeatherVi;

import java.io.InputStream;
import java.util.Calendar;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Hình nền Liquid Glass động 0 KB (vẽ bằng Gradient + làm mờ 1 lần duy nhất ra Bitmap nhỏ 160×90).
 * Tốn 0% CPU mỗi khung hình khi di chuyển D-pad!
 */
public final class AmbientBackdropView extends View {
    private static final int BACKDROP_W = 192;
    private static final int BACKDROP_H = 108;

    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
    private final Paint dimPaint = new Paint();
    private final Rect srcRect = new Rect();
    private final Rect dstRect = new Rect();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private Bitmap blurredBitmap;
    private int currentPreset = PrefsStore.WALLPAPER_AUTO;
    private int currentWeatherCode = 0;
    private int currentQuality = PrefsStore.GLASS_AUTO;
    private String customUri = "";
    private int requestSeq = 0;

    public AmbientBackdropView(Context context) {
        super(context);
        dimPaint.setColor(0x28040A16);
        setWillNotDraw(false);
        regenerateBackdrop();
    }

    public void configure(int preset, String customUri, int weatherCode, int qualityMode) {
        boolean uriChanged = customUri != null && !customUri.equals(this.customUri);
        if (preset == this.currentPreset
                && !uriChanged
                && weatherCode == this.currentWeatherCode
                && qualityMode == this.currentQuality
                && blurredBitmap != null) {
            return;
        }
        this.currentPreset = preset;
        this.customUri = customUri == null ? "" : customUri;
        this.currentWeatherCode = weatherCode;
        this.currentQuality = qualityMode;

        // Tầng 2 (Android 12+) có thể bật RenderEffect nhẹ trên nền khi không ở chế độ Siêu mượt
        if (Build.VERSION.SDK_INT >= 31) {
            Api31Helper.applyBlur(this, qualityMode == PrefsStore.GLASS_SMOOTH ? 0f : 6f);
        }
        regenerateBackdrop();
    }

    private void regenerateBackdrop() {
        final int seq = ++requestSeq;
        final int preset = currentPreset;
        final String uriStr = customUri;
        final int weatherCode = currentWeatherCode;
        final int quality = currentQuality;
        final Context ctx = getContext().getApplicationContext();

        executor.execute(new Runnable() {
            @Override
            public void run() {
                Bitmap result = null;
                if (preset == PrefsStore.WALLPAPER_CUSTOM && !uriStr.isEmpty()) {
                    result = loadCustomWallpaper(ctx, uriStr, quality != PrefsStore.GLASS_SMOOTH);
                }
                if (result == null) {
                    result = renderProceduralBackdrop(preset, weatherCode, quality != PrefsStore.GLASS_SMOOTH);
                }
                final Bitmap finalBmp = result;
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (seq != requestSeq) {
                            if (finalBmp != null && !finalBmp.isRecycled()) {
                                finalBmp.recycle();
                            }
                            return;
                        }
                        Bitmap old = blurredBitmap;
                        blurredBitmap = finalBmp;
                        if (old != null && old != finalBmp && !old.isRecycled()) {
                            old.recycle();
                        }
                        invalidate();
                    }
                });
            }
        });
    }

    private Bitmap loadCustomWallpaper(Context ctx, String uriStr, boolean blur) {
        InputStream in = null;
        try {
            Uri uri = Uri.parse(uriStr);
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            in = ctx.getContentResolver().openInputStream(uri);
            if (in == null) return null;
            BitmapFactory.decodeStream(in, null, opts);
            in.close();
            in = null;

            int targetW = blur ? 320 : 1280;
            int targetH = blur ? 180 : 720;
            int sample = 1;
            while ((opts.outWidth / sample) > targetW * 2 && (opts.outHeight / sample) > targetH * 2) {
                sample *= 2;
            }
            BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
            decodeOpts.inSampleSize = sample;
            decodeOpts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            in = ctx.getContentResolver().openInputStream(uri);
            if (in == null) return null;
            Bitmap decoded = BitmapFactory.decodeStream(in, null, decodeOpts);
            if (decoded == null) return null;

            Bitmap scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true);
            if (scaled != decoded) {
                decoded.recycle();
            }
            if (blur) {
                Bitmap blurred = StackBlur.blur(scaled, 10);
                if (blurred != scaled) {
                    scaled.recycle();
                }
                return blurred;
            }
            return scaled;
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private Bitmap renderProceduralBackdrop(int preset, int weatherCode, boolean softBlur) {
        Bitmap bmp = Bitmap.createBitmap(BACKDROP_W, BACKDROP_H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        int[] palette = resolvePalette(preset, weatherCode);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        p.setShader(new LinearGradient(
            0f, 0f, BACKDROP_W, BACKDROP_H,
            new int[]{palette[0], palette[1]},
            null,
            Shader.TileMode.CLAMP
        ));
        c.drawRect(0f, 0f, BACKDROP_W, BACKDROP_H, p);

        // Các đốm cực quang (Liquid mesh orbs)
        p.setShader(new RadialGradient(
            BACKDROP_W * 0.20f, BACKDROP_H * 0.22f, BACKDROP_W * 0.58f,
            palette[2], Color.TRANSPARENT, Shader.TileMode.CLAMP
        ));
        c.drawRect(0f, 0f, BACKDROP_W, BACKDROP_H, p);

        p.setShader(new RadialGradient(
            BACKDROP_W * 0.84f, BACKDROP_H * 0.30f, BACKDROP_W * 0.52f,
            palette[3], Color.TRANSPARENT, Shader.TileMode.CLAMP
        ));
        c.drawRect(0f, 0f, BACKDROP_W, BACKDROP_H, p);

        p.setShader(new RadialGradient(
            BACKDROP_W * 0.52f, BACKDROP_H * 0.90f, BACKDROP_W * 0.62f,
            palette[4], Color.TRANSPARENT, Shader.TileMode.CLAMP
        ));
        c.drawRect(0f, 0f, BACKDROP_W, BACKDROP_H, p);

        if (softBlur) {
            Bitmap blurred = StackBlur.blur(bmp, 16);
            if (blurred != bmp) {
                bmp.recycle();
            }
            return blurred;
        }
        return bmp;
    }

    private int[] resolvePalette(int preset, int weatherCode) {
        int chosen = preset;
        if (chosen == PrefsStore.WALLPAPER_AUTO) {
            if (WmoWeatherVi.isRainy(weatherCode)) {
                return new int[]{0xFF071324, 0xFF0B1E36, 0xAA0EA5E9, 0x99475569, 0x88312E81};
            }
            int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            if (hour >= 5 && hour < 10) {
                chosen = PrefsStore.WALLPAPER_AURORA;
            } else if (hour >= 16 && hour < 19) {
                chosen = PrefsStore.WALLPAPER_SUNSET;
            } else {
                chosen = PrefsStore.WALLPAPER_OCEAN;
            }
        }
        switch (chosen) {
            case PrefsStore.WALLPAPER_AURORA:
                return new int[]{0xFF051822, 0xFF092334, 0xAA14B8A6, 0xAA38BDF8, 0x886366F1};
            case PrefsStore.WALLPAPER_SUNSET:
                return new int[]{0xFF1A0F28, 0xFF0B1630, 0xAAFB7185, 0xAAF59E0B, 0x996366F1};
            case PrefsStore.WALLPAPER_GRAPHITE:
                return new int[]{0xFF0B0F18, 0xFF141B29, 0x8864748B, 0x7738BDF8, 0x77475569};
            case PrefsStore.WALLPAPER_OCEAN:
            default:
                return new int[]{0xFF061020, 0xFF091B38, 0xAA0EA5E9, 0x996366F1, 0x8814B8A6};
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (blurredBitmap != null && !blurredBitmap.isRecycled()) {
            srcRect.set(0, 0, blurredBitmap.getWidth(), blurredBitmap.getHeight());
            dstRect.set(0, 0, getWidth(), getHeight());
            canvas.drawBitmap(blurredBitmap, srcRect, dstRect, paint);
            canvas.drawRect(dstRect, dimPaint);
        } else {
            canvas.drawColor(0xFF07101F);
        }
    }

    public void shutdown() {
        executor.shutdownNow();
        if (blurredBitmap != null && !blurredBitmap.isRecycled()) {
            blurredBitmap.recycle();
            blurredBitmap = null;
        }
    }

    private static final class Api31Helper {
        static void applyBlur(View v, float radius) {
            try {
                if (radius > 0f) {
                    v.setRenderEffect(RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP));
                } else {
                    v.setRenderEffect(null);
                }
            } catch (Throwable ignored) {
            }
        }
    }
}
