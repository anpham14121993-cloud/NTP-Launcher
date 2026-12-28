package com.vietglass.tv.glass;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;

import com.vietglass.tv.data.PrefsStore;

/**
 * Engine vẽ hiệu ứng Liquid Glass 3 tầng tự thích ứng phần cứng:
 * - Tầng 1 (Android 13+): AGSL RuntimeShader khúc xạ & ánh sáng viền lăng kính trên kính.
 * - Tầng 2 (Android 12): Kính đa tầng specular + viền kép + nền RenderEffect.
 * - Tầng 3 (Android 5.0–11, v7a TV Box): Kính giả lập specular đa lớp + nền StackBlur cache sẵn.
 */
public final class LiquidGlassDrawable extends Drawable {
    private static final String AGSL_LIQUID_GLASS =
        "uniform float2 uRes;\n" +
        "uniform float uFocused;\n" +
        "uniform float4 uTint;\n" +
        "half4 main(float2 coord) {\n" +
        "  float2 uv = coord / max(uRes, float2(1.0, 1.0));\n" +
        "  float diag = clamp(1.0 - (uv.x * 0.65 + uv.y * 0.85), 0.0, 1.0);\n" +
        "  float edgeX = min(uv.x, 1.0 - uv.x);\n" +
        "  float edgeY = min(uv.y, 1.0 - uv.y);\n" +
        "  float rim = smoothstep(0.14, 0.0, min(edgeX, edgeY));\n" +
        "  float spec = pow(diag, 2.2) * (0.20 + 0.16 * uFocused);\n" +
        "  float3 prism = float3(0.55 + 0.45 * uv.x, 0.86, 1.0);\n" +
        "  float3 col = mix(uTint.rgb, prism, rim * (0.35 + 0.45 * uFocused)) + spec;\n" +
        "  float alpha = clamp(uTint.a + spec * 0.35 + rim * (0.12 + 0.16 * uFocused), 0.0, 0.92);\n" +
        "  return half4(col * alpha, alpha);\n" +
        "}";

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outerRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final RectF innerRect = new RectF();

    private float cornerRadiusPx;
    private float density;
    private boolean focused = false;
    private boolean highlighted = false;
    private int accentColor = 0; // 0 = kính trong suốt trung tính
    private int qualityMode = PrefsStore.GLASS_AUTO;
    private boolean isElevatedPanel = false;
    private int drawableAlpha = 255;

    private Object api33Shader; // Giữ dạng Object để an toàn VerifyError trên API 21–32

    public LiquidGlassDrawable(float cornerRadiusPx, float density) {
        this.cornerRadiusPx = cornerRadiusPx;
        this.density = density;
        this.outerRimPaint.setStyle(Paint.Style.STROKE);
        this.innerRimPaint.setStyle(Paint.Style.STROKE);
        this.glowPaint.setStyle(Paint.Style.STROKE);
        rebuildShaders();
    }

    public void setCornerRadiusPx(float radiusPx) {
        if (Math.abs(this.cornerRadiusPx - radiusPx) > 0.5f) {
            this.cornerRadiusPx = radiusPx;
            invalidateSelf();
        }
    }

    public void setFocusedState(boolean focused) {
        if (this.focused != focused) {
            this.focused = focused;
            rebuildShaders();
            invalidateSelf();
        }
    }

    public void setHighlighted(boolean highlighted) {
        if (this.highlighted != highlighted) {
            this.highlighted = highlighted;
            rebuildShaders();
            invalidateSelf();
        }
    }

    public void setAccentColor(int color) {
        if (this.accentColor != color) {
            this.accentColor = color;
            rebuildShaders();
            invalidateSelf();
        }
    }

    public void setQualityMode(int mode) {
        if (this.qualityMode != mode) {
            this.qualityMode = mode;
            rebuildShaders();
            invalidateSelf();
        }
    }

    public void setElevatedPanel(boolean elevated) {
        if (this.isElevatedPanel != elevated) {
            this.isElevatedPanel = elevated;
            rebuildShaders();
            invalidateSelf();
        }
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        super.onBoundsChange(bounds);
        rebuildShaders();
    }

    private void rebuildShaders() {
        Rect b = getBounds();
        float w = Math.max(1f, b.width());
        float h = Math.max(1f, b.height());

        int baseAlpha = isElevatedPanel ? 168 : (focused ? 96 : 54);
        if (highlighted) baseAlpha = Math.max(baseAlpha, 110);

        int tintR = accentColor != 0 ? Color.red(accentColor) : 235;
        int tintG = accentColor != 0 ? Color.green(accentColor) : 244;
        int tintB = accentColor != 0 ? Color.blue(accentColor) : 255;

        // Tầng 1: AGSL RuntimeShader trên Android 13+ nếu không ở chế độ Siêu mượt
        if (Build.VERSION.SDK_INT >= 33 && qualityMode != PrefsStore.GLASS_SMOOTH) {
            int darkMixR = isElevatedPanel ? (14 + tintR / 10) : (20 + tintR / 4);
            int darkMixG = isElevatedPanel ? (24 + tintG / 10) : (32 + tintG / 4);
            int darkMixB = isElevatedPanel ? (42 + tintB / 10) : (52 + tintB / 4);
            api33Shader = Api33Helper.tryCreateOrUpdate(
                api33Shader, w, h, focused || highlighted,
                darkMixR / 255f, darkMixG / 255f, darkMixB / 255f, baseAlpha / 255f
            );
            if (api33Shader != null) {
                fillPaint.setShader((Shader) api33Shader);
            } else {
                applyFallbackFillShader(w, h, baseAlpha, tintR, tintG, tintB);
            }
        } else {
            applyFallbackFillShader(w, h, baseAlpha, tintR, tintG, tintB);
        }

        // Phản quang kính trên-trái (specular sheen)
        int sheenAlpha = focused ? 86 : (isElevatedPanel ? 38 : 52);
        sheenPaint.setShader(new LinearGradient(
            0f, 0f, w * 0.65f, h * 0.65f,
            new int[]{Color.argb(sheenAlpha, 255, 255, 255), Color.argb(0, 255, 255, 255)},
            new float[]{0f, 0.85f},
            Shader.TileMode.CLAMP
        ));

        // Viền ngoài mảnh tối tạo chiều sâu nổi
        outerRimPaint.setStrokeWidth(Math.max(1f, 0.9f * density));
        outerRimPaint.setColor(Color.argb(focused ? 120 : 85, 4, 10, 22));

        // Viền trong sáng lăng kính specular
        float rimWidth = (focused || highlighted) ? (2.1f * density) : (1.1f * density);
        innerRimPaint.setStrokeWidth(Math.max(1f, rimWidth));
        if (highlighted) {
            innerRimPaint.setShader(new LinearGradient(
                0f, 0f, w, h,
                new int[]{0xFFFDE047, 0xFF6EE7FF, 0xFFFDE047},
                null,
                Shader.TileMode.CLAMP
            ));
        } else if (focused) {
            innerRimPaint.setShader(new LinearGradient(
                0f, 0f, w, h,
                new int[]{0xF2FFFFFF, 0xD87DD3FC, 0xE6C4B5FD, 0xB8FFFFFF},
                new float[]{0f, 0.4f, 0.72f, 1f},
                Shader.TileMode.CLAMP
            ));
        } else {
            innerRimPaint.setShader(new LinearGradient(
                0f, 0f, w, h,
                new int[]{Color.argb(128, 255, 255, 255), Color.argb(38, 186, 230, 253), Color.argb(72, 255, 255, 255)},
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP
            ));
        }

        // Vầng sáng focus mềm
        glowPaint.setStrokeWidth(3.2f * density);
        glowPaint.setColor(highlighted ? 0x66FDE047 : 0x557DD3FC);
    }

    private void applyFallbackFillShader(float w, float h, int baseAlpha, int tintR, int tintG, int tintB) {
        int topColor;
        int bottomColor;
        if (isElevatedPanel) {
            topColor = Color.argb(Math.min(232, baseAlpha + 32), 18 + tintR / 14, 30 + tintG / 14, 52 + tintB / 14);
            bottomColor = Color.argb(Math.min(236, baseAlpha + 44), 9, 17, 32);
        } else if (accentColor != 0) {
            topColor = Color.argb(baseAlpha + 36, Math.min(255, tintR + 18), Math.min(255, tintG + 18), Math.min(255, tintB + 18));
            bottomColor = Color.argb(Math.max(40, baseAlpha - 4), tintR / 2, tintG / 2, tintB / 2);
        } else {
            topColor = Color.argb(baseAlpha + 20, 255, 255, 255);
            bottomColor = Color.argb(Math.max(22, baseAlpha - 16), 148, 210, 255);
        }
        fillPaint.setShader(new LinearGradient(0f, 0f, w, h, topColor, bottomColor, Shader.TileMode.CLAMP));
    }

    @Override
    public void draw(Canvas canvas) {
        Rect b = getBounds();
        if (b.isEmpty()) return;

        float inset = outerRimPaint.getStrokeWidth() * 0.5f;
        rect.set(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset);

        int prevFillAlpha = fillPaint.getAlpha();
        if (drawableAlpha < 255) {
            fillPaint.setAlpha(drawableAlpha);
        }

        // Vầng glow nhẹ bên trong mép khi đang focus
        if (focused || highlighted) {
            float gInset = 1.6f * density;
            innerRect.set(rect.left + gInset, rect.top + gInset, rect.right - gInset, rect.bottom - gInset);
            canvas.drawRoundRect(innerRect, Math.max(0f, cornerRadiusPx - gInset), Math.max(0f, cornerRadiusPx - gInset), glowPaint);
        }

        // Thân kính mờ
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, fillPaint);

        // Ánh sáng phản quang góc trên trái
        if (!isElevatedPanel) {
            canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, sheenPaint);
        }

        // Viền ngoài tối + viền trong sáng phản quang
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, outerRimPaint);
        float inInset = innerRimPaint.getStrokeWidth() * 0.5f + 0.5f * density;
        innerRect.set(rect.left + inInset, rect.top + inInset, rect.right - inInset, rect.bottom - inInset);
        canvas.drawRoundRect(innerRect, Math.max(0f, cornerRadiusPx - inInset), Math.max(0f, cornerRadiusPx - inInset), innerRimPaint);

        fillPaint.setAlpha(prevFillAlpha);
    }

    @Override
    public void setAlpha(int alpha) {
        this.drawableAlpha = alpha;
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        fillPaint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }

    /**
     * Tách riêng lớp gọi RuntimeShader (API 33+) để tránh lỗi VerifyError trên Android 5.0–12.
     */
    private static final class Api33Helper {
        static Object tryCreateOrUpdate(
                Object existing, float w, float h, boolean focused,
                float r, float g, float b, float a) {
            try {
                RuntimeShader shader = (existing instanceof RuntimeShader)
                    ? (RuntimeShader) existing
                    : new RuntimeShader(AGSL_LIQUID_GLASS);
                shader.setFloatUniform("uRes", w, h);
                shader.setFloatUniform("uFocused", focused ? 1.0f : 0.0f);
                shader.setFloatUniform("uTint", r, g, b, a);
                return shader;
            } catch (Throwable ignored) {
                return null;
            }
        }
    }
}
