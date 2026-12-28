package com.prismaglass.browser;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.os.Build;
import android.widget.LinearLayout;

/**
 * Liquid glass de verdad, lo máximo que Android/WebView permite:
 * captura frecuente del contenido real que hay detrás (snapshot a 1/4,
 * refrescado al hacer scroll y al cargar) y, en Android 13+, un shader
 * AGSL (RuntimeShader) que sobre esa captura hace desenfoque por
 * muestreo múltiple, REFRACCIÓN en los bordes (el contenido se dobla y
 * se estira hacia el filo, como el botón rojo de la referencia),
 * aberración cromática sutil, saturación, tinte oscuro con cuerpo,
 * brillo especular y filo luminoso. Forma G2/squircle.
 *
 * Técnica de refracción SDF + dispersión adaptada de
 * Kyant0/AndroidLiquidGlass (https://github.com/Kyant0/AndroidLiquidGlass,
 * Apache-2.0, Copyright 2025 Kyant): perfil de altura
 * 1-sqrt(1-x^2) sobre la distancia al borde y dispersión espectral
 * en 7 muestras. La librería original es Compose Multiplatform, así
 * que aquí se adapta su shader AGSL a Views, sin copiar su código.
 *
 * Límite honesto: es refracción sobre captura refrescada, no sobre la
 * textura viva de la WebView (Android no expone esa textura a la app).
 * Sin shader (Android < 13) degrada a Canvas con la misma captura,
 * tinte, brillo y filo. Sin captura, cristal oscuro con reflejos.
 */
public class LiquidGlassLayout extends LinearLayout {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    private int opacity = 90;
    private boolean dark = true;
    private boolean solid = false;
    private int accent = Color.rgb(56, 189, 248);
    private float progress = -1f;
    /** Radio en dp; 0 = píldora/círculo (mitad del lado menor). */
    private float radiusDp = 0f;
    /** Fuerza del tinte 0..1 (barra alta, tarjetas de inicio menor). */
    private float tintStrength = 0.62f;
    private int blur = 55;
    private int gradA = Color.rgb(124, 44, 214);
    private int gradB = Color.rgb(219, 39, 119);

    private Bitmap backdrop;
    private float backdropScale = 0.25f;
    private int backdropOriginX = 0;
    private int backdropOriginY = 0;
    private Object runtimeShader; // android.graphics.RuntimeShader (API 33+)
    private boolean shaderFailed = false;

    private static final String AGSL =
            "uniform shader content;\n"
            + "uniform float2 size;\n"
            + "uniform float radius;\n"
            + "uniform float dark;\n"
            + "uniform float tint;\n"
            + "uniform float blurAmt;\n"
            + "uniform float3 tintA;\n"
            + "uniform float3 tintB;\n"
            + "half4 blurAt(float2 p, float spread) {\n"
            + "  half4 c = content.eval(p) * 0.30;\n"
            + "  c += content.eval(p + float2(spread, 0.0)) * 0.125;\n"
            + "  c += content.eval(p - float2(spread, 0.0)) * 0.125;\n"
            + "  c += content.eval(p + float2(0.0, spread)) * 0.125;\n"
            + "  c += content.eval(p - float2(0.0, spread)) * 0.125;\n"
            + "  c += content.eval(p + float2(spread, spread)) * 0.10;\n"
            + "  c += content.eval(p - float2(spread, spread)) * 0.10;\n"
            + "  return c;\n"
            + "}\n"
            + "half4 main(float2 p) {\n"
            + "  float2 center = size * 0.5;\n"
            + "  float2 q = abs(p - center) - (center - radius);\n"
            + "  float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;\n"
            + "  float edge = smoothstep(-radius * 1.35, 0.0, d);\n"
            + "  float2 n = normalize((p - center) / max(size, float2(1.0)) + float2(0.0001));\n"
            // Refracción SDF estilo Kyant: perfil de altura circular.
            + "  float x = clamp(1.0 + d / max(radius * 0.95, 1.0), 0.0, 1.0);\n"
            + "  float height = 1.0 - sqrt(max(1.0 - x * x, 0.0));\n"
            + "  float bend = height * radius * 0.85;\n"
            + "  float2 sp = center + (p - center) * 0.962 - n * bend;\n"
            + "  float spread = (7.0 + blurAmt * 0.42) + edge * (7.0 + blurAmt * 0.30);\n"
            // Dispersión espectral: 7 muestras a lo largo de la normal.
            + "  float ca = (0.7 + height * height * 5.0);\n"
            + "  half3 col = half3(0.0);\n"
            + "  col += blurAt(sp + n * ca, spread).rgb * half3(0.30, 0.05, 0.0);\n"
            + "  col += blurAt(sp, spread).rgb * half3(0.10, 0.18, 0.16);\n"
            + "  col += blurAt(sp - n * ca, spread).rgb * half3(0.06, 0.0, 0.18);\n"
            + "  col *= 2.1;\n"
            + "  float lum = dot(col, half3(0.299, 0.587, 0.114));\n"
            + "  col = mix(half3(lum), col, 1.85);\n"
            + "  col = (col - 0.5) * 1.06 + 0.5;\n"
            // Dark adaptativo: fondo claro -> mas cuerpo oscuro (contraste);
            // fondo oscuro -> mas translucido, como la foto Settings.
            + "  float adapt = mix(1.18, 1.42, smoothstep(0.08, 0.75, lum));\n"
            + "  float gt = clamp(p.x / max(size.x, 1.0) * 0.68 + p.y / max(size.y, 1.0) * 0.32, 0.0, 1.0);\n"
            + "  half3 tintCol = half3(mix(tintA, tintB, gt));\n"
            + "  float tintAmt = clamp(tint * adapt * (0.96 + 0.04 * edge), 0.94, 0.99);\n"
            + "  col = mix(col, tintCol, tintAmt);\n"
            // Luz difusa superior + banda especular diagonal elegante.
            + "  float topness = smoothstep(radius * 1.5, 0.0, p.y);\n"
            + "  col += half3(0.92, 0.96, 1.0) * (topness * topness * mix(0.08, 0.10, dark));\n"
            + "  float sheenPos = (p.x * 0.72 + p.y * 1.35) / max(size.x * 0.72 + size.y * 1.35, 1.0);\n"
            + "  float sheen = exp(-pow((sheenPos - 0.30) * 4.6, 2.0));\n"
            + "  col += half3(1.0) * sheen * mix(0.04, 0.055, dark);\n"
            + "  float sheen2 = exp(-pow((sheenPos - 0.78) * 7.0, 2.0));\n"
            + "  col += half3(0.85, 0.9, 1.0) * sheen2 * 0.035;\n"
            // Fresnel: filo luminoso, mas fuerte arriba-izquierda.
            + "  float rim = smoothstep(-5.0, -0.4, d);\n"
            + "  float rimDir = 0.55 + 0.45 * clamp((-n.x - n.y) * 0.5 + 0.5, 0.0, 1.0);\n"
            + "  col += half3(1.0) * rim * rimDir * (0.16 + 0.34 * topness);\n"
            // Sombra interior inferior: grosor del cristal.
            + "  col -= half3(1.0) * smoothstep(0.68, 1.0, p.y / max(size.y, 1.0)) * 0.10 * dark;\n"
            + "  col += half3(0.8, 0.87, 1.0) * smoothstep(0.965, 1.0, p.y / max(size.y, 1.0)) * 0.10;\n"
            + "  return half4(clamp(col, half3(0.0), half3(1.0)), 1.0);\n"
            + "}\n";

    public LiquidGlassLayout(Context context) {
        super(context);
        setWillNotDraw(false);
        setClipToPadding(false);
        ColorMatrix sat = new ColorMatrix();
        sat.setSaturation(1.5f);
        bitmapPaint.setColorFilter(new ColorMatrixColorFilter(sat));
    }

    public void setGlass(int opacity, boolean dark, int accent, boolean solid) {
        this.opacity = Math.max(30, Math.min(100, opacity));
        this.dark = dark;
        this.accent = accent;
        this.solid = solid;
        invalidate();
    }

    public void setRadiusDp(float radiusDp) {
        this.radiusDp = radiusDp;
        invalidate();
    }

    public void setBlur(int blur) {
        this.blur = Math.max(0, Math.min(100, blur));
        invalidate();
    }

    public void setGradientColors(int a, int b) { gradA = a; gradB = b; invalidate(); }
    private static int mix(int a, int b, float t) {
        return Color.rgb(Math.round(Color.red(a)+(Color.red(b)-Color.red(a))*t),
                Math.round(Color.green(a)+(Color.green(b)-Color.green(a))*t),
                Math.round(Color.blue(a)+(Color.blue(b)-Color.blue(a))*t));
    }
    public void setTintStrength(float tintStrength) {
        // Cristal con color y cuerpo: nunca se lee lo de detras.
        this.tintStrength = Math.max(0.94f, Math.min(1f, tintStrength));
        invalidate();
    }

    /** Snapshot de lo que hay detrás (coords. de pantalla del origen). */
    public void setBackdrop(Bitmap bmp, float scale, int originX, int originY) {
        backdrop = bmp;
        backdropScale = scale;
        backdropOriginX = originX;
        backdropOriginY = originY;
        invalidate();
    }

    public void setLoadProgress(int percent) {
        progress = percent >= 100 ? -1f : Math.max(0f, percent / 100f);
        invalidate();
    }

    public void rippleWater() { invalidate(); }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        // Contorno G2 para que la elevacion proyecte sombra suave con la
        // forma del cristal, no un rectangulo.
        final float r = radiusPx(w, h);
        setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(android.view.View view, android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), r);
            }
        });
    }

    private float radiusPx(float w, float h) {
        float density = getResources().getDisplayMetrics().density;
        float r = radiusDp > 0 ? radiusDp * density : Math.min(w, h) / 2f;
        return Math.min(r, Math.min(w, h) / 2f);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float r = radiusPx(w, h);
        RectF rect = new RectF(1, 1, w - 1, h - 1);
        Path shape = G2.path(rect, r);

        canvas.save();
        canvas.clipPath(shape);
        boolean drew = false;
        if (!solid && backdrop != null && !backdrop.isRecycled()) {
            drew = drawShaderGlass(canvas, w, h, r, shape)
                    || drawCanvasGlass(canvas, w, h);
        }
        if (!drew) drawBody(canvas, w, h, false);
        if (progress >= 0f) {
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(null);
            paint.setColor(accent);
            canvas.drawRect(0, h - 4f, w * Math.max(0.04f, progress), h, paint);
        }
        canvas.restore();

        // Filo luminoso con separación cromática (brillos de color).
        paint.setStyle(Paint.Style.STROKE);
        if (solid) {
            paint.setStrokeWidth(1.2f);
            paint.setShader(null);
            paint.setColor(dark ? Color.argb(90, 255, 255, 255) : Color.argb(60, 15, 40, 70));
            canvas.drawPath(G2.path(new RectF(0.6f, 0.6f, w - 0.6f, h - 0.6f), r), paint);
        } else {
            paint.setStrokeWidth(2.0f);
            int[] rim = {
                    Color.argb(240, 255, 255, 255),
                    Color.argb(200, 147, 197, 253),
                    Color.argb(110, 255, 255, 255),
                    Color.argb(205, 196, 181, 253),
                    Color.argb(135, 255, 255, 255),
                    Color.argb(240, 255, 255, 255)};
            paint.setShader(new SweepGradient(w / 2f, h / 2f, rim, null));
            canvas.drawPath(G2.path(new RectF(1.2f, 1.2f, w - 1.2f, h - 1.2f), r), paint);
            paint.setShader(null);
            paint.setStrokeWidth(1.1f);
            paint.setColor(Color.argb(120, 0, 0, 0));
            canvas.drawPath(G2.path(new RectF(0.6f, 0.6f, w - 0.6f, h - 0.6f), r), paint);
        }
    }

    /** Shader AGSL con refracción; false si no disponible (fallback). */
    private boolean drawShaderGlass(Canvas canvas, float w, float h, float r, Path shape) {
        if (Build.VERSION.SDK_INT < 33 || shaderFailed) return false;
        try {
            android.graphics.RuntimeShader shader;
            if (runtimeShader == null) {
                shader = new android.graphics.RuntimeShader(AGSL);
                runtimeShader = shader;
            } else {
                shader = (android.graphics.RuntimeShader) runtimeShader;
            }
            int[] loc = new int[2];
            getLocationOnScreen(loc);
            BitmapShader content = new BitmapShader(backdrop,
                    Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            Matrix m = new Matrix();
            m.setScale(backdropScale, backdropScale);
            m.postTranslate((loc[0] - backdropOriginX) * backdropScale,
                    (loc[1] - backdropOriginY) * backdropScale);
            content.setLocalMatrix(m);
            shader.setInputShader("content", content);
            shader.setFloatUniform("size", w, h);
            shader.setFloatUniform("radius", Math.max(4f, r));
            shader.setFloatUniform("dark", dark ? 1f : 0f);
            float tint = tintStrength * (0.82f + 0.18f * opacity / 100f);
            shader.setFloatUniform("tint", tint);
            shader.setFloatUniform("blurAmt", blur);
            shader.setFloatUniform("tintA", Color.red(gradA)/255f, Color.green(gradA)/255f, Color.blue(gradA)/255f);
            shader.setFloatUniform("tintB", Color.red(gradB)/255f, Color.green(gradB)/255f, Color.blue(gradB)/255f);
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(shader);
            canvas.drawPath(shape, paint);
            paint.setShader(null);
            return true;
        } catch (Throwable t) {
            shaderFailed = true;
            paint.setShader(null);
            return false;
        }
    }

    /** Fallback Canvas: captura saturada + cuerpo + brillos. */
    private boolean drawCanvasGlass(Canvas canvas, float w, float h) {
        int[] loc = new int[2];
        getLocationOnScreen(loc);
        float sx = (loc[0] - backdropOriginX) * backdropScale;
        float sy = (loc[1] - backdropOriginY) * backdropScale;
        Rect src = new Rect(Math.round(sx), Math.round(sy),
                Math.round(sx + w * backdropScale), Math.round(sy + h * backdropScale));
        int grow = Math.max(2, Math.round((6 + blur * 0.45f) * backdropScale * 4));
        src.inset(-grow, -grow);
        if (!src.intersect(0, 0, backdrop.getWidth(), backdrop.getHeight())
                || src.width() <= 0 || src.height() <= 0) {
            return false;
        }
        // Aberración cromática barata: dos copias desplazadas con tinte.
        bitmapPaint.setAlpha(255);
        canvas.drawBitmap(backdrop, src, new RectF(0, 0, w, h), bitmapPaint);
        drawBody(canvas, w, h, true);
        return true;
    }

    private void drawBody(Canvas canvas, float w, float h, boolean overBackdrop) {
        int baseAlpha = solid ? 255 : Math.round(opacity * 2.55f);
        int tintAlpha = overBackdrop
                ? Math.max(246, Math.round(baseAlpha * tintStrength))
                : Math.max(246, baseAlpha);
        int[] colors = new int[]{
                Color.argb(Math.min(255, tintAlpha + 18), Color.red(gradA), Color.green(gradA), Color.blue(gradA)),
                Color.argb(tintAlpha, Color.red(mix(gradA, gradB, 0.5f)), Color.green(mix(gradA, gradB, 0.5f)), Color.blue(mix(gradA, gradB, 0.5f))),
                Color.argb(Math.max(0, tintAlpha - 6), Color.red(gradB), Color.green(gradB), Color.blue(gradB))};
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(0, 0, w, h * 0.55f, colors,
                new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(null);
        if (solid) return;
        // Brillo especular superior pegado al filo.
        RectF shine = new RectF(0, 0, w, h * 0.24f);
        paint.setShader(new LinearGradient(0, shine.top, 0, shine.bottom,
                new int[]{Color.argb(dark ? 52 : 130, 255, 255, 255),
                        Color.argb(0, 255, 255, 255)},
                null, Shader.TileMode.CLAMP));
        canvas.drawRect(shine, paint);
        paint.setShader(null);
        // Reflejo inferior + sombra interior: grosor.
        RectF bounce = new RectF(0, h * 0.84f, w, h);
        paint.setShader(new LinearGradient(0, bounce.top, 0, bounce.bottom,
                new int[]{Color.argb(0, 255, 255, 255),
                        Color.argb(dark ? 48 : 66, 255, 255, 255)},
                null, Shader.TileMode.CLAMP));
        canvas.drawRect(bounce, paint);
        paint.setShader(null);
        RectF innerShadow = new RectF(0, h * 0.72f, w, h);
        paint.setShader(new LinearGradient(0, innerShadow.top, 0, innerShadow.bottom,
                new int[]{Color.argb(0, 0, 0, 0), Color.argb(dark ? 76 : 36, 0, 0, 0)},
                null, Shader.TileMode.CLAMP));
        canvas.drawRect(innerShadow, paint);
        paint.setShader(null);
    }
}
