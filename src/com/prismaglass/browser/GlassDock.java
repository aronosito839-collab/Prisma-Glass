package com.prismaglass.browser;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import com.example.liquidglass.BlurMethod;
import com.example.liquidglass.GlassMaterial;
import com.example.liquidglass.LiquidGlassView;

/**
 * Pieza de la barra inferior (circulo o pildora) con el cristal real de
 * QWEA0/Liquid-Glass-Android (MIT, ver libs/liquidglass/LICENSE).
 *
 * Transparencia de verdad (arreglo 1.8.1): material CLEAR (no REGULAR,
 * que oscurece), tinte del tema con alfa bajo y, clave, fuente de fondo
 * explicita (la capa aurora+web+inicio). Sin fuente la libreria
 * capturaba el contenedor de la barra y salia negro opaco.
 *
 * Clics (arreglo 1.8.1): LiquidGlassView.onTouchEvent consume el toque
 * aunque no sea clickable, asi que atras/pestanas no recibian nada.
 * dispatchTouchEvent salta el cristal: si el toque cae sobre un hijo
 * interactivo (direccion, menu, candado) va a ese hijo; si no, lo
 * gestiona la propia pieza (click/long-click/swipe).
 */
public class GlassDock extends FrameLayout {
    private LiquidGlassView glass;
    private final LinearLayout content;
    private int gradA = Color.rgb(124, 44, 214);
    private int gradB = Color.rgb(219, 39, 119);
    private boolean solid = false;
    private float progress = -1f;
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private OnTouchListener touchListener;
    private long downAt = 0L;
    private boolean longFired = false;
    private final Runnable longPress = () -> {
        longFired = true;
        setPressed(false);
        performLongClick();
    };

    public GlassDock(Context context) {
        super(context);
        float d = getResources().getDisplayMetrics().density;
        try {
            if ("robolectric".equals(android.os.Build.FINGERPRINT)) throw new RuntimeException("test");
            glass = new LiquidGlassView(context);
            glass.setCornerRadius(999f * d);
            glass.setMaterial(GlassMaterial.CLEAR);
            // NUNCA dynamic: la libreria se invalida a si misma al final de
            // cada dibujo y recaptura la fuente sin parar; con un WebView
            // en la fuente eso es el parpadeo negro en bucle + crashes.
            glass.setEnableDynamicBackground(false);
            glass.setEnableBackdropBlur(true);
            glass.setEnableSensorHighlight(false);
            glass.setEnableAdaptiveTint(false);
            glass.setEnableShadow(false);
            glass.setEnableEdgeHighlight(true);
            glass.setHighQualityBlur(false);
            glass.setBlurMethod(BlurMethod.DOWNSAMPLE);
            glass.setUseHardwareBlurWhenPossible(true);
            glass.setUseShaderPipeline(true);
            glass.setDownsampleScale(4);
            glass.setBlurAmount(0.05f);
            glass.setSaturation(160f);
            glass.setRefractionHeight(11f * d);
            glass.setBevelWidth(20f * d);
            glass.setDispersionStrength(0.08f);
            glass.setEnablePressEffect(false);
            glass.setClickable(false);
            glass.setFocusable(false);
            glass.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            super.addView(glass, new LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } catch (Throwable t) {
            glass = null;
        }
        content = new LinearLayout(context);
        content.setGravity(Gravity.CENTER);
        super.addView(content, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setWillNotDraw(false);
        applyTint();
    }

    /** Capa que hay detras de la barra: eso es lo que refracta el cristal. */
    public void setBackdropSource(View source) {
        if (glass != null && source != null) glass.setBackdropSource(source);
    }

    @Override public void addView(View child) { content.addView(child); }
    @Override public void addView(View child, ViewGroup.LayoutParams params) {
        content.addView(child, params);
    }
    public void setOrientation(int orientation) { content.setOrientation(orientation); }
    public void setGravity(int gravity) { content.setGravity(gravity); }
    @Override public void setPadding(int l, int t, int r, int b) {
        content.setPadding(l, t, r, b);
    }

    @Override public void setOnTouchListener(OnTouchListener l) { touchListener = l; }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        // Hijo interactivo bajo el dedo (direccion/menu/candado): a el.
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN
                || event.getActionMasked() == MotionEvent.ACTION_UP
                || event.getActionMasked() == MotionEvent.ACTION_MOVE) {
            for (int i = content.getChildCount() - 1; i >= 0; i--) {
                View child = content.getChildAt(i);
                if (child.getVisibility() != VISIBLE || !child.isClickable()) continue;
                float x = event.getX() - content.getLeft() - child.getLeft();
                float y = event.getY() - content.getTop() - child.getTop();
                if (x >= 0 && x < child.getWidth() && y >= 0 && y < child.getHeight()) {
                    return super.dispatchTouchEvent(event);
                }
            }
        }
        // Resto de la pieza: nunca al cristal, siempre a esta vista.
        if (touchListener != null && touchListener.onTouch(this, event)) return true;
        if (!isClickable() && !isLongClickable()) {
            // Sin click pero con swipe: consumir el DOWN para recibir el UP.
            return touchListener != null;
        }
        // Click propio, directo: no depender del onTouchEvent de View
        // (su performClick se posta y puede perderse) ni del cristal.
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downAt = event.getEventTime();
                longFired = false;
                setPressed(true);
                if (isLongClickable()) postDelayed(longPress, 500);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (event.getX() < 0 || event.getX() > getWidth()
                        || event.getY() < 0 || event.getY() > getHeight()) {
                    removeCallbacks(longPress);
                    setPressed(false);
                }
                return true;
            case MotionEvent.ACTION_UP:
                removeCallbacks(longPress);
                boolean wasPressed = isPressed();
                setPressed(false);
                if (wasPressed && !longFired && isClickable()
                        && event.getEventTime() - downAt < 500) performClick();
                return true;
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(longPress);
                setPressed(false);
                return true;
            default:
                return true;
        }
    }

    private int midColor() {
        return Color.rgb((Color.red(gradA) + Color.red(gradB)) / 2,
                (Color.green(gradA) + Color.green(gradB)) / 2,
                (Color.blue(gradA) + Color.blue(gradB)) / 2);
    }

    private void applyTint() {
        if (glass != null) {
            // Alfa bajo: se ve y se refracta lo de detras, solo tiñe.
            glass.setGlassTint(midColor(), solid ? 0.92f : 0.16f);
            glass.setEnableBackdropBlur(!solid);
        } else {
            int a = solid ? 245 : 88;
            GradientDrawable bg = new GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT, new int[]{
                    Color.argb(a, Color.red(gradA), Color.green(gradA), Color.blue(gradA)),
                    Color.argb(a, Color.red(gradB), Color.green(gradB), Color.blue(gradB))});
            bg.setCornerRadius(999f);
            bg.setStroke(2, Color.argb(170, 255, 255, 255));
            setBackground(bg);
        }
    }

    public void setGlass(int opacity, boolean dark, int accent, boolean solid) {
        this.solid = solid;
        applyTint();
    }

    public void setBlur(int blur) {
        if (glass != null) glass.setBlurAmount(0.02f + blur / 100f * 0.08f);
    }

    public void setGradientColors(int a, int b) { gradA = a; gradB = b; applyTint(); }

    /** La libreria captura la fuente de fondo; no hace falta snapshot. */
    public void setBackdrop(Bitmap bmp, float scale, int originX, int originY) { }

    public void setLoadProgress(int percent) {
        progress = percent >= 100 ? -1f : Math.max(0f, percent / 100f);
        invalidate();
    }

    public void rippleWater() { invalidate(); }

    @Override protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        if (progress >= 0f) {
            progressPaint.setColor(Color.WHITE);
            float w = getWidth(), h = getHeight();
            canvas.drawRect(w * 0.18f, h - 5f,
                    w * (0.18f + 0.64f * Math.max(0.04f, progress)), h - 2f, progressPaint);
        }
    }
}
