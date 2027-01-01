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
 * - Tầng 1 (Android 13+): AGSL RuntimeShader khúc xạ & ánh sáng viền lăng kính dịu mắt.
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
        "  float spec = pow(diag, 2.4) * (0.06 + 0.07 * uFocused);\n" +
        "  float3 prism = float3(0.42 + 0.30 * uv.x, 0.72, 0.96);\n" +
        "  float3 col = mix(uTint.rgb, prism, rim * (0.20 + 0.32 * uFocused)) + spec;\n" +
        "  float alpha = clamp(uTint.a + spec * 0.25 + rim * (0.08 + 0.12 * uFocused), 0.0, 0.95);\n" +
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
    private int accentColor = 0; // 0 = kính trung tính
    private int qualityMode = PrefsStore.GLASS_AUTO;
    private boolean isElevatedPanel = false;
    private boolean isMenuSurface = false;
    private boolean isDockSurface = false;
    private boolean borderOnly = false;
    private boolean fillOnly = false;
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

    public void setMenuSurface(boolean menuSurface) {
        if (this.isMenuSurface != menuSurface) {
            this.isMenuSurface = menuSurface;
            rebuildShaders();
            invalidateSelf();
        }
    }

    public void setDockSurface(boolean dockSurface) {
        if (this.isDockSurface != dockSurface) {
            this.isDockSurface = dockSurface;
            rebuildShaders();
            invalidateSelf();
        }
    }

    public void setBorderOnly(boolean borderOnly) {
        if (this.borderOnly != borderOnly) {
            this.borderOnly = borderOnly;
            if (borderOnly) this.fillOnly = false;
            rebuildShaders();
            invalidateSelf();
        }
    }

    public void setFillOnly(boolean fillOnly) {
        if (this.fillOnly != fillOnly) {
            this.fillOnly = fillOnly;
            if (fillOnly) this.borderOnly = false;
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

        int baseAlpha;
        if (isElevatedPanel) {
            baseAlpha = 236;
        } else if (isDockSurface) {
            baseAlpha = 46;
        } else if (isMenuSurface) {
            baseAlpha = focused ? 226 : 132;
        } else {
            baseAlpha = focused ? 72 : 44;
        }
        if (highlighted) baseAlpha = Math.max(baseAlpha, 110);

        int tintR = accentColor != 0 ? Color.red(accentColor) : 210;
        int tintG = accentColor != 0 ? Color.green(accentColor) : 228;
        int tintB = accentColor != 0 ? Color.blue(accentColor) : 248;

        // Tầng 1: AGSL RuntimeShader trên Android 13+ nếu không ở chế độ Siêu mượt
        if (Build.VERSION.SDK_INT >= 33 && qualityMode != PrefsStore.GLASS_SMOOTH) {
            float sr, sg, sb;
            if (isElevatedPanel) {
                sr = 10f / 255f;
                sg = 16f / 255f;
                sb = 29f / 255f;
            } else if (isDockSurface) {
                sr = 232f / 255f;
                sg = 242f / 255f;
                sb = 255f / 255f;
            } else if (isMenuSurface) {
                if (focused) {
                    sr = 22f / 255f;
                    sg = 56f / 255f;
                    sb = 102f / 255f;
                } else {
                    sr = 18f / 255f;
                    sg = 28f / 255f;
                    sb = 45f / 255f;
                }
            } else {
                sr = (20 + tintR / 4) / 255f;
                sg = (32 + tintG / 4) / 255f;
                sb = (52 + tintB / 4) / 255f;
            }
            api33Shader = Api33Helper.tryCreateOrUpdate(
                api33Shader, w, h, focused || highlighted, sr, sg, sb, baseAlpha / 255f
            );
            if (api33Shader != null) {
                fillPaint.setShader((Shader) api33Shader);
            } else {
                applyFallbackFillShader(w, h, baseAlpha, tintR, tintG, tintB);
            }
        } else {
            applyFallbackFillShader(w, h, baseAlpha, tintR, tintG, tintB);
        }

        // Phản quang kính (specular sheen) — dịu nhẹ, không chói trắng trên menu
        if (isMenuSurface) {
            int sheenAlpha = focused ? 22 : 0;
            sheenPaint.setShader(new LinearGradient(
                0f, 0f, 0f, h * 0.42f,
                new int[]{Color.argb(sheenAlpha, 255, 255, 255), Color.argb(0, 255, 255, 255)},
                new float[]{0f, 1f},
                Shader.TileMode.CLAMP
            ));
        } else if (isElevatedPanel) {
            sheenPaint.setShader(null);
        } else if (isDockSurface) {
            sheenPaint.setShader(new LinearGradient(
                0f, 0f, 0f, h * 0.38f,
                new int[]{Color.argb(56, 255, 255, 255), Color.argb(0, 255, 255, 255)},
                new float[]{0f, 1f},
                Shader.TileMode.CLAMP
            ));
        } else {
            int sheenAlpha = focused ? 48 : 34;
            sheenPaint.setShader(new LinearGradient(
                0f, 0f, w * 0.65f, h * 0.65f,
                new int[]{Color.argb(sheenAlpha, 255, 255, 255), Color.argb(0, 255, 255, 255)},
                new float[]{0f, 0.85f},
                Shader.TileMode.CLAMP
            ));
        }

        // Viền ngoài mảnh tối tạo chiều sâu nổi
        outerRimPaint.setStrokeWidth(Math.max(1f, (isDockSurface ? 0.8f : 0.9f) * density));
        outerRimPaint.setColor(isDockSurface
            ? Color.argb(52, 4, 10, 22)
            : Color.argb(focused ? 125 : 90, 2, 6, 16));

        // Viền trong sáng phản quang
        float rimWidth;
        if (isDockSurface) {
            rimWidth = 1.3f * density;
        } else if (highlighted || focused) {
            rimWidth = (isMenuSurface ? 1.9f : 2.1f) * density;
        } else {
            rimWidth = (isMenuSurface ? 0.9f : 1.1f) * density;
        }
        innerRimPaint.setStrokeWidth(Math.max(1f, rimWidth));
        if (highlighted) {
            innerRimPaint.setShader(new LinearGradient(
                0f, 0f, w, h,
                new int[]{0xFFFDE047, 0xFF6EE7FF, 0xFFFDE047},
                null,
                Shader.TileMode.CLAMP
            ));
        } else if (isElevatedPanel) {
            innerRimPaint.setShader(new LinearGradient(
                0f, 0f, w, h,
                new int[]{Color.argb(82, 255, 255, 255), Color.argb(34, 125, 211, 252)},
                null,
                Shader.TileMode.CLAMP
            ));
        } else if (isDockSurface) {
            innerRimPaint.setShader(new LinearGradient(
                0f, 0f, w, h,
                new int[]{
                    Color.argb(150, 255, 255, 255),
                    Color.argb(52, 224, 242, 254),
                    Color.argb(102, 255, 255, 255)
                },
                new float[]{0f, 0.5f, 1f},
                Shader.TileMode.CLAMP
            ));
        } else if (isMenuSurface) {
            if (focused) {
                innerRimPaint.setShader(new LinearGradient(
                    0f, 0f, w, h,
                    new int[]{0xE6FFFFFF, 0xCC38BDF8},
                    null,
                    Shader.TileMode.CLAMP
                ));
            } else {
                innerRimPaint.setShader(null);
                innerRimPaint.setColor(Color.argb(42, 255, 255, 255));
            }
        } else if (focused) {
            innerRimPaint.setShader(new LinearGradient(
                0f, 0f, w, h,
                new int[]{0xE6FFFFFF, 0xCC7DD3FC, 0xD4C4B5FD, 0xA6FFFFFF},
                new float[]{0f, 0.4f, 0.72f, 1f},
                Shader.TileMode.CLAMP
            ));
        } else {
            innerRimPaint.setShader(new LinearGradient(
                0f, 0f, w, h,
                new int[]{Color.argb(102, 255, 255, 255), Color.argb(30, 186, 230, 253), Color.argb(58, 255, 255, 255)},
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP
            ));
        }

        // Vầng sáng focus mềm
        glowPaint.setStrokeWidth((isMenuSurface ? 2.4f : 3.2f) * density);
        glowPaint.setColor(highlighted ? 0x66FDE047 : (isMenuSurface ? 0x3A38BDF8 : 0x557DD3FC));
    }

    private void applyFallbackFillShader(float w, float h, int baseAlpha, int tintR, int tintG, int tintB) {
        int topColor;
        int bottomColor;
        if (isElevatedPanel) {
            topColor = Color.argb(236, 11, 18, 32);
            bottomColor = Color.argb(244, 6, 11, 21);
        } else if (isDockSurface) {
            fillPaint.setShader(new LinearGradient(
                0f, 0f, 0f, h,
                new int[]{
                    Color.argb(58, 255, 255, 255),
                    Color.argb(30, 224, 242, 254),
                    Color.argb(48, 186, 230, 253)
                },
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP
            ));
            return;
        } else if (isMenuSurface) {
            if (focused) {
                topColor = Color.argb(228, 24, 64, 114);
                bottomColor = Color.argb(232, 14, 42, 82);
            } else {
                topColor = Color.argb(138, 20, 31, 50);
                bottomColor = Color.argb(122, 14, 23, 39);
            }
        } else if (accentColor != 0) {
            topColor = Color.argb(baseAlpha + 30, Math.min(255, tintR + 12), Math.min(255, tintG + 12), Math.min(255, tintB + 12));
            bottomColor = Color.argb(Math.max(36, baseAlpha - 6), tintR / 2, tintG / 2, tintB / 2);
        } else {
            topColor = Color.argb(baseAlpha + 16, 226, 236, 248);
            bottomColor = Color.argb(Math.max(20, baseAlpha - 14), 120, 178, 235);
        }
        fillPaint.setShader(new LinearGradient(0f, 0f, w, h, topColor, bottomColor, Shader.TileMode.CLAMP));
    }

    @Override
    public void draw(Canvas canvas) {
        Rect b = getBounds();
        if (b.isEmpty()) return;

        float outerStroke = outerRimPaint.getStrokeWidth();
        float innerStroke = innerRimPaint.getStrokeWidth();
        float pad = Math.max(1.2f * density, outerStroke * 0.5f + 0.8f * density);
        rect.set(b.left + pad, b.top + pad, b.right - pad, b.bottom - pad);

        int prevFillAlpha = fillPaint.getAlpha();
        if (drawableAlpha < 255) {
            fillPaint.setAlpha(drawableAlpha);
        }

        if (!borderOnly) {
            // Thân kính mờ
            canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, fillPaint);

            // Ánh sáng phản quang dịu (không phủ trắng lên nút menu chưa chọn hoặc panel nền)
            if (!isElevatedPanel && (!isMenuSurface || focused)) {
                canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, sheenPaint);
            }
        }

        if (!fillOnly) {
            // Vầng glow nhẹ bên trong mép khi đang focus
            if (focused || highlighted) {
                float gInset = innerStroke * 0.5f + 1.0f * density;
                innerRect.set(rect.left + gInset, rect.top + gInset, rect.right - gInset, rect.bottom - gInset);
                float gr = Math.max(0f, cornerRadiusPx - gInset);
                canvas.drawRoundRect(innerRect, gr, gr, glowPaint);
            }

            // Viền ngoài tối + viền trong sáng phản quang (nằm trọn trong bounds, không bao giờ đứt nét)
            canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, outerRimPaint);
            float inInset = innerStroke * 0.5f + 0.6f * density;
            innerRect.set(rect.left + inInset, rect.top + inInset, rect.right - inInset, rect.bottom - inInset);
            float ir = Math.max(0f, cornerRadiusPx - inInset);
            canvas.drawRoundRect(innerRect, ir, ir, innerRimPaint);
        }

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
