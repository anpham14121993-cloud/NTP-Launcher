package com.vietglass.tv.glass;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * Bộ icon vector mảnh vẽ trực tiếp bằng Canvas (thay thế hoàn toàn material-icons ~10 MB).
 */
public final class GlassIconView extends View {
    public enum Icon {
        WIFI,
        ETHERNET,
        OFFLINE,
        GEAR,
        TV_SETTINGS,
        SHIELD,
        STAR
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF oval = new RectF();
    private Icon icon;
    private int color = 0xFFF1F5F9;

    public GlassIconView(Context context, Icon icon) {
        super(context);
        this.icon = icon;
    }

    public void setIcon(Icon icon) {
        if (this.icon != icon) {
            this.icon = icon;
            invalidate();
        }
    }

    public void setIconColor(int color) {
        if (this.color != color) {
            this.color = color;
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
        float sw = Math.max(1.8f, s * 0.09f);

        paint.setColor(color);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);

        switch (icon) {
            case WIFI:
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(sw);
                for (int i = 1; i <= 2; i++) {
                    float r = s * (i == 1 ? 0.22f : 0.37f);
                    oval.set(cx - r, cy + s * 0.20f - r, cx + r, cy + s * 0.20f + r);
                    c.drawArc(oval, -138f, 96f, false, paint);
                }
                paint.setStyle(Paint.Style.FILL);
                c.drawCircle(cx, cy + s * 0.22f, s * 0.075f, paint);
                break;

            case ETHERNET:
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(sw);
                oval.set(cx - s * 0.30f, cy - s * 0.26f, cx + s * 0.30f, cy + s * 0.26f);
                c.drawRoundRect(oval, s * 0.08f, s * 0.08f, paint);
                paint.setStyle(Paint.Style.FILL);
                c.drawRect(cx - s * 0.14f, cy - s * 0.10f, cx - s * 0.05f, cy + s * 0.10f, paint);
                c.drawRect(cx + s * 0.05f, cy - s * 0.10f, cx + s * 0.14f, cy + s * 0.10f, paint);
                break;

            case OFFLINE:
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(sw);
                float r = s * 0.30f;
                c.drawCircle(cx, cy, r, paint);
                c.drawLine(cx - r * 0.65f, cy + r * 0.65f, cx + r * 0.65f, cy - r * 0.65f, paint);
                break;

            case GEAR:
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(sw * 1.05f);
                float gr = s * 0.26f;
                c.drawCircle(cx, cy, gr, paint);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4.0;
                    c.drawLine(
                        cx + (float) Math.cos(a) * (gr * 1.05f),
                        cy + (float) Math.sin(a) * (gr * 1.05f),
                        cx + (float) Math.cos(a) * (s * 0.40f),
                        cy + (float) Math.sin(a) * (s * 0.40f),
                        paint
                    );
                }
                break;

            case TV_SETTINGS:
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(sw);
                oval.set(cx - s * 0.36f, cy - s * 0.28f, cx + s * 0.36f, cy + s * 0.18f);
                c.drawRoundRect(oval, s * 0.09f, s * 0.09f, paint);
                c.drawLine(cx - s * 0.16f, cy + s * 0.30f, cx + s * 0.16f, cy + s * 0.30f, paint);
                c.drawLine(cx, cy + s * 0.18f, cx, cy + s * 0.30f, paint);
                break;

            case SHIELD:
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(sw);
                path.reset();
                path.moveTo(cx, cy - s * 0.36f);
                path.lineTo(cx + s * 0.30f, cy - s * 0.20f);
                path.lineTo(cx + s * 0.26f, cy + s * 0.10f);
                path.lineTo(cx, cy + s * 0.36f);
                path.lineTo(cx - s * 0.26f, cy + s * 0.10f);
                path.lineTo(cx - s * 0.30f, cy - s * 0.20f);
                path.close();
                c.drawPath(path, paint);
                break;

            case STAR:
                paint.setStyle(Paint.Style.FILL);
                path.reset();
                for (int i = 0; i < 10; i++) {
                    double a = Math.toRadians(i * 36 - 90);
                    float rr = (i % 2 == 0) ? s * 0.42f : s * 0.18f;
                    float px = cx + (float) Math.cos(a) * rr;
                    float py = cy + (float) Math.sin(a) * rr;
                    if (i == 0) path.moveTo(px, py);
                    else path.lineTo(px, py);
                }
                path.close();
                c.drawPath(path, paint);
                break;
        }
    }
}
