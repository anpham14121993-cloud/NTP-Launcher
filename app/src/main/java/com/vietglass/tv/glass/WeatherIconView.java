package com.vietglass.tv.glass;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

import com.vietglass.tv.data.WmoWeatherVi;

/**
 * Biểu tượng thời tiết vẽ trực tiếp bằng Canvas/Path (0 KB ảnh, sắc nét ở mọi độ phân giải 1080p/4K).
 */
public final class WeatherIconView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF oval = new RectF();
    private WmoWeatherVi.IconType iconType = WmoWeatherVi.IconType.PARTLY_CLOUDY_DAY;

    public WeatherIconView(Context context) {
        super(context);
    }

    public void setIconType(WmoWeatherVi.IconType type) {
        if (type != null && type != this.iconType) {
            this.iconType = type;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth();
        float h = getHeight();
        float s = Math.min(w, h);
        float cx = w * 0.5f;
        float cy = h * 0.5f;

        switch (iconType) {
            case CLEAR_DAY:
                drawSun(c, cx, cy, s * 0.24f, s * 0.40f);
                break;
            case CLEAR_NIGHT:
                drawMoon(c, cx, cy, s * 0.28f);
                break;
            case PARTLY_CLOUDY_DAY:
                drawSun(c, cx - s * 0.14f, cy - s * 0.14f, s * 0.16f, s * 0.27f);
                drawCloud(c, cx + s * 0.04f, cy + s * 0.12f, s * 0.68f, 0xFFF1F5F9);
                break;
            case PARTLY_CLOUDY_NIGHT:
                drawMoon(c, cx - s * 0.14f, cy - s * 0.14f, s * 0.18f);
                drawCloud(c, cx + s * 0.04f, cy + s * 0.12f, s * 0.68f, 0xFFE2E8F0);
                break;
            case CLOUDY:
                drawCloud(c, cx, cy + s * 0.04f, s * 0.80f, 0xFFE2E8F0);
                break;
            case FOG:
                drawCloud(c, cx, cy - s * 0.08f, s * 0.72f, 0xFFCBD5E1);
                drawFogLines(c, cx, cy + s * 0.24f, s * 0.68f, s * 0.06f);
                break;
            case DRIZZLE:
                drawCloud(c, cx, cy - s * 0.08f, s * 0.74f, 0xFFCBD5E1);
                drawRainDrops(c, cx, cy + s * 0.20f, s * 0.46f, 2, 0xFF7DD3FC, s * 0.055f);
                break;
            case RAIN:
                drawCloud(c, cx, cy - s * 0.10f, s * 0.76f, 0xFFCBD5E1);
                drawRainDrops(c, cx, cy + s * 0.20f, s * 0.50f, 3, 0xFF38BDF8, s * 0.065f);
                break;
            case HEAVY_RAIN:
                drawCloud(c, cx, cy - s * 0.10f, s * 0.78f, 0xFF94A3B8);
                drawRainDrops(c, cx, cy + s * 0.20f, s * 0.56f, 4, 0xFF0EA5E9, s * 0.075f);
                break;
            case THUNDERSTORM:
                drawCloud(c, cx, cy - s * 0.12f, s * 0.76f, 0xFF94A3B8);
                drawLightning(c, cx, cy + s * 0.08f, s * 0.34f);
                break;
            case SNOW:
                drawCloud(c, cx, cy - s * 0.10f, s * 0.74f, 0xFFE2E8F0);
                drawSnowFlakes(c, cx, cy + s * 0.24f, s * 0.48f, s * 0.05f);
                break;
        }
    }

    private void drawSun(Canvas c, float cx, float cy, float r, float rayOut) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(Math.max(1.5f, r * 0.24f));
        paint.setColor(0xFFFDE047);
        for (int i = 0; i < 8; i++) {
            double ang = i * Math.PI / 4.0;
            float x1 = cx + (float) Math.cos(ang) * (r * 1.28f);
            float y1 = cy + (float) Math.sin(ang) * (r * 1.28f);
            float x2 = cx + (float) Math.cos(ang) * rayOut;
            float y2 = cy + (float) Math.sin(ang) * rayOut;
            c.drawLine(x1, y1, x2, y2, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFFACC15);
        c.drawCircle(cx, cy, r, paint);
    }

    private void drawMoon(Canvas c, float cx, float cy, float r) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFFEF08A);
        c.drawCircle(cx, cy, r, paint);
        paint.setColor(0xFF0A1A32);
        c.drawCircle(cx + r * 0.42f, cy - r * 0.28f, r * 0.85f, paint);
    }

    private void drawCloud(Canvas c, float cx, float cy, float size, int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        float r1 = size * 0.22f;
        float r2 = size * 0.28f;
        float r3 = size * 0.20f;
        c.drawCircle(cx - size * 0.24f, cy + size * 0.04f, r1, paint);
        c.drawCircle(cx - size * 0.02f, cy - size * 0.08f, r2, paint);
        c.drawCircle(cx + size * 0.24f, cy + size * 0.05f, r3, paint);
        oval.set(cx - size * 0.42f, cy - size * 0.02f, cx + size * 0.42f, cy + size * 0.26f);
        c.drawRoundRect(oval, size * 0.14f, size * 0.14f, paint);
    }

    private void drawRainDrops(Canvas c, float cx, float cy, float width, int count, int color, float stroke) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(Math.max(1.5f, stroke));
        paint.setColor(color);
        float startX = cx - width * 0.5f;
        float step = count > 1 ? width / (count - 1) : 0f;
        for (int i = 0; i < count; i++) {
            float x = startX + i * step;
            float y = cy + (i % 2 == 0 ? 0f : stroke * 0.8f);
            c.drawLine(x + stroke * 0.6f, y, x - stroke * 0.6f, y + stroke * 2.8f, paint);
        }
    }

    private void drawFogLines(Canvas c, float cx, float cy, float width, float stroke) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(Math.max(1.5f, stroke));
        paint.setColor(Color.argb(190, 226, 232, 240));
        c.drawLine(cx - width * 0.45f, cy, cx + width * 0.45f, cy, paint);
        c.drawLine(cx - width * 0.30f, cy + stroke * 2.1f, cx + width * 0.35f, cy + stroke * 2.1f, paint);
    }

    private void drawLightning(Canvas c, float cx, float cy, float size) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFFDE047);
        path.reset();
        path.moveTo(cx + size * 0.12f, cy - size * 0.25f);
        path.lineTo(cx - size * 0.28f, cy + size * 0.28f);
        path.lineTo(cx - size * 0.02f, cy + size * 0.28f);
        path.lineTo(cx - size * 0.16f, cy + size * 0.85f);
        path.lineTo(cx + size * 0.32f, cy + size * 0.15f);
        path.lineTo(cx + size * 0.04f, cy + size * 0.15f);
        path.close();
        c.drawPath(path, paint);
    }

    private void drawSnowFlakes(Canvas c, float cx, float cy, float width, float r) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFFFFFFF);
        c.drawCircle(cx - width * 0.35f, cy, r, paint);
        c.drawCircle(cx, cy + r * 1.4f, r, paint);
        c.drawCircle(cx + width * 0.35f, cy, r, paint);
    }
}
