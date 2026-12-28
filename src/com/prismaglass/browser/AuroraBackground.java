package com.prismaglass.browser;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.LinearInterpolator;
/** Fondo saturado del prototipo HTML: morado arriba, rosa a la derecha,
 *  azul/teal abajo. Degradados pintados directamente, sin gris. */
public class AuroraBackground extends View {
    private int[] baseColors = {Color.rgb(124,44,214), Color.rgb(216,27,122), Color.rgb(20,80,126)};
    private int[] orbColors = {Color.rgb(139,61,255), Color.rgb(255,46,136), Color.rgb(14,124,134),
            Color.rgb(255,122,26), Color.rgb(37,99,235)};
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float phase = 0f;
    private ValueAnimator animator;
    public AuroraBackground(Context context) { super(context); }
    private Bitmap wallpaper;
    private int wallpaperRes = 0;
    public void setThemeColors(int[] base, int[] orbs) { setTheme(base, orbs, 0); }
    /** Tema completo: paleta + foto de fondo del tema (0 = degradado vivo). */
    public void setTheme(int[] base, int[] orbs, int wallpaperRes) {
        baseColors = base; orbColors = orbs;
        if (wallpaperRes != this.wallpaperRes) {
            this.wallpaperRes = wallpaperRes;
            wallpaper = wallpaperRes == 0 ? null
                    : BitmapFactory.decodeResource(getResources(), wallpaperRes);
        }
        invalidate();
        setAnimating(animating);
    }
    private boolean animating = true;
    /** Pausa el movimiento cuando una web tapa el fondo (ahorra CPU/GPU
     *  y evita invalidaciones constantes bajo el WebView). */
    public void setAnimating(boolean on) {
        animating = on;
        if (animator == null) return;
        if (on && wallpaper == null) { if (!animator.isRunning()) animator.start(); }
        else animator.cancel();
    }
    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(26000); animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setRepeatMode(ValueAnimator.REVERSE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> { phase = (Float) a.getAnimatedValue(); invalidate(); });
        if (animating && wallpaper == null) animator.start();
    }
    @Override protected void onDetachedFromWindow() {
        if (animator != null) animator.cancel(); super.onDetachedFromWindow();
    }
    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight(); if (w == 0 || h == 0) return;
        if (wallpaper != null && !wallpaper.isRecycled()) {
            // Foto del tema a pantalla completa (recorte centrado) + velo
            // suave del color del tema para que el texto blanco se lea.
            float scale = Math.max(w / wallpaper.getWidth(), h / wallpaper.getHeight());
            float dw = wallpaper.getWidth() * scale, dh = wallpaper.getHeight() * scale;
            paint.setShader(null);
            canvas.drawBitmap(wallpaper, null,
                    new RectF((w - dw) / 2f, (h - dh) / 2f, (w + dw) / 2f, (h + dh) / 2f), paint);
            paint.setShader(new LinearGradient(0, 0, 0, h,
                    new int[]{Color.argb(70, Color.red(baseColors[0]), Color.green(baseColors[0]), Color.blue(baseColors[0])),
                            Color.argb(26, 0, 0, 0),
                            Color.argb(96, Color.red(baseColors[baseColors.length - 1]),
                                    Color.green(baseColors[baseColors.length - 1]),
                                    Color.blue(baseColors[baseColors.length - 1]))},
                    new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, paint); paint.setShader(null);
            return;
        }
        paint.setShader(new LinearGradient(0, 0, w * 0.85f, h, baseColors, null, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint); paint.setShader(null);
        float drift = (phase - 0.5f) * w * 0.10f;
        drawOrb(canvas, w * 0.12f + drift, h * 0.02f, w * 0.85f, orb(0));
        drawOrb(canvas, w * 1.02f - drift, h * 0.34f + drift, w * 0.82f, orb(1));
        drawOrb(canvas, w * -0.05f + drift, h * 0.78f, w * 0.80f, orb(2));
        drawOrb(canvas, w * 1.0f - drift, h * 0.98f, w * 0.62f, orb(3));
        drawOrb(canvas, w * 0.55f + drift, h * 1.08f, w * 0.85f, orb(4));
        // Brillo suave arriba, como el HTML (nada de vineta oscura).
        paint.setShader(new LinearGradient(0, 0, 0, h * 0.35f,
                new int[]{Color.argb(46,255,255,255), Color.argb(0,255,255,255)}, null, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h * 0.35f, paint); paint.setShader(null);
    }
    private int orb(int i) { return orbColors[Math.min(i, orbColors.length - 1)]; }
    private void drawOrb(Canvas canvas, float cx, float cy, float radius, int color) {
        int r=Color.red(color), g=Color.green(color), b=Color.blue(color);
        paint.setShader(new RadialGradient(cx, cy, radius,
                new int[]{Color.argb(238,r,g,b), Color.argb(150,r,g,b), Color.argb(0,r,g,b)},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, radius, paint); paint.setShader(null);
    }
}
