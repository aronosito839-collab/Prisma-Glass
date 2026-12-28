package com.prismaglass.browser;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/**
 * Formas G2 / continuas tipo squircle (curvatura que entra y sale suave,
 * sin el "salto" del arco circular), como las de iOS. Se aproxima la
 * superelipse de cada esquina con curvas cúbicas de control largo.
 */
public final class G2 {
    private G2() { }

    /** Ruta squircle para un rectángulo con radio de esquina r (px). */
    public static Path path(RectF rect, float r) {
        float w = rect.width(), h = rect.height();
        float rad = Math.max(0f, Math.min(r, Math.min(w, h) / 2f));
        Path p = new Path();
        if (rad <= 0.5f) {
            p.addRect(rect, Path.Direction.CW);
            return p;
        }
        if (rad >= Math.min(w, h) / 2f - 0.5f) {
            // Píldora/círculo: estadio clásico, no squircle cuadrado.
            p.addRoundRect(rect, rad, rad, Path.Direction.CW);
            return p;
        }
        // Factor G2: el control se estira para que la curvatura crezca
        // poco a poco (continuidad de curvatura), no de golpe.
        float k = rad * 0.92f;
        float l = rect.left, t = rect.top, rr = rect.right, b = rect.bottom;
        p.moveTo(l + rad, t);
        p.lineTo(rr - rad, t);
        p.cubicTo(rr - rad + k, t, rr, t + rad - k, rr, t + rad);
        p.lineTo(rr, b - rad);
        p.cubicTo(rr, b - rad + k, rr - rad + k, b, rr - rad, b);
        p.lineTo(l + rad, b);
        p.cubicTo(l + rad - k, b, l, b - rad + k, l, b - rad);
        p.lineTo(l, t + rad);
        p.cubicTo(l, t + rad - k, l + rad - k, t, l + rad, t);
        p.close();
        return p;
    }

    /** Drawable squircle con degradado vertical, filo y brillo superior. */
    public static class DrawableG2 extends Drawable {
        private final int[] colors;
        private final float radiusPx;
        private final int strokeColor;
        private final float strokePx;
        private final boolean specular;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int alpha = 255;

        public DrawableG2(int[] colors, float radiusPx, int strokeColor, float strokePx,
                          boolean specular) {
            this.colors = colors;
            this.radiusPx = radiusPx;
            this.strokeColor = strokeColor;
            this.strokePx = strokePx;
            this.specular = specular;
        }

        @Override public void draw(Canvas canvas) {
            Rect bounds = getBounds();
            if (bounds.width() <= 0 || bounds.height() <= 0) return;
            RectF rect = new RectF(bounds);
            Path shape = path(rect, radiusPx);
            paint.setStyle(Paint.Style.FILL);
            if (colors.length == 1) {
                paint.setShader(null);
                paint.setColor(withAlpha(colors[0]));
            } else {
                paint.setShader(new LinearGradient(rect.left, rect.top,
                        rect.left + rect.width() * 0.25f, rect.bottom,
                        withAlphas(colors), null, Shader.TileMode.CLAMP));
            }
            canvas.drawPath(shape, paint);
            paint.setShader(null);
            if (specular) {
                canvas.save();
                canvas.clipPath(shape);
                float sh = Math.min(rect.height() * 0.42f, radiusPx * 1.6f + 6f);
                paint.setShader(new LinearGradient(0, rect.top, 0, rect.top + sh,
                        new int[]{withAlpha(0x5CFFFFFF), withAlpha(0x00FFFFFF)},
                        null, Shader.TileMode.CLAMP));
                canvas.drawRect(rect.left, rect.top, rect.right, rect.top + sh, paint);
                paint.setShader(null);
                // Banda especular diagonal, como la luz en Icon Composer.
                paint.setShader(new LinearGradient(rect.left, rect.top,
                        rect.right, rect.bottom,
                        new int[]{withAlpha(0x00FFFFFF), withAlpha(0x2EFFFFFF),
                                withAlpha(0x00FFFFFF), withAlpha(0x14FFFFFF),
                                withAlpha(0x00FFFFFF)},
                        new float[]{0f, 0.30f, 0.52f, 0.80f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawRect(rect, paint);
                paint.setShader(null);
                // Reflejo inferior tenue: grosor del cristal.
                float bh = rect.height() * 0.30f;
                paint.setShader(new LinearGradient(0, rect.bottom - bh, 0, rect.bottom,
                        new int[]{withAlpha(0x00FFFFFF), withAlpha(0x30FFFFFF)},
                        null, Shader.TileMode.CLAMP));
                canvas.drawRect(rect.left, rect.bottom - bh, rect.right, rect.bottom, paint);
                paint.setShader(null);
                canvas.restore();
            }
            if (strokePx > 0 && (strokeColor >>> 24) != 0) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(strokePx);
                paint.setColor(withAlpha(strokeColor));
                float inset = strokePx / 2f;
                RectF inner = new RectF(rect.left + inset, rect.top + inset,
                        rect.right - inset, rect.bottom - inset);
                canvas.drawPath(path(inner, Math.max(0f, radiusPx - inset)), paint);
            }
        }

        private int withAlpha(int c) {
            int a = (c >>> 24) * alpha / 255;
            return (a << 24) | (c & 0x00FFFFFF);
        }

        private int[] withAlphas(int[] cs) {
            int[] out = new int[cs.length];
            for (int i = 0; i < cs.length; i++) out[i] = withAlpha(cs[i]);
            return out;
        }

        @Override public void setAlpha(int alpha) {
            this.alpha = alpha;
            invalidateSelf();
        }

        @Override public void setColorFilter(ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
        }

        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
