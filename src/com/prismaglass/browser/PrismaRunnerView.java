package com.prismaglass.browser;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Prisma Runner: minijuego original sin conexion. Toca para saltar y esquivar
 * los bloques; recoge orbes para sumar. Record guardado en el dispositivo.
 */
public class PrismaRunnerView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random random = new Random();
    private final List<float[]> obstacles = new ArrayList<>(); // x, alto
    private final List<float[]> orbs = new ArrayList<>();     // x, y
    private final SharedPreferences prefs;

    private boolean running = false;
    private boolean dead = false;
    private float playerY = 0f;      // altura sobre el suelo en px
    private float velocity = 0f;
    private float speed = 0f;
    private int score = 0;
    private int best = 0;
    private long lastFrame = 0L;
    private float spawnIn = 0f;
    private float orbIn = 0f;
    private int accent = Color.rgb(56, 189, 248);

    public PrismaRunnerView(Context context) {
        super(context);
        prefs = context.getSharedPreferences("prisma_glass", Context.MODE_PRIVATE);
        best = prefs.getInt("runner_best", 0);
        setFocusable(true);
        setContentDescription("Prisma Runner. Toca para saltar y esquivar los bloques.");
    }

    public void setAccent(int accent) {
        this.accent = accent;
        invalidate();
    }

    public void start() {
        obstacles.clear();
        orbs.clear();
        playerY = 0f;
        velocity = 0f;
        score = 0;
        dead = false;
        running = true;
        speed = dp(230);
        spawnIn = dp(420);
        orbIn = dp(260);
        lastFrame = System.nanoTime();
        invalidate();
    }

    public void stop() {
        running = false;
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            if (!running || dead) {
                start();
            } else if (playerY <= 1f) {
                velocity = -dp(620);
            }
            return true;
        }
        return super.onTouchEvent(event);
    }

    private void step(float dt) {
        float w = getWidth(), h = getHeight();
        float ground = h * 0.82f;
        float playerX = w * 0.18f;
        float playerR = dp(17);

        velocity += dp(1650) * dt;
        playerY -= velocity * dt;
        if (playerY < 0f) {
            playerY = 0f;
            velocity = 0f;
        }
        speed += dp(7) * dt;
        score += Math.round(dt * 12);

        spawnIn -= speed * dt;
        if (spawnIn <= 0f) {
            obstacles.add(new float[]{w + dp(30), dp(34 + random.nextInt(42))});
            spawnIn = dp(300 + random.nextInt(260));
        }
        orbIn -= speed * dt;
        if (orbIn <= 0f) {
            orbs.add(new float[]{w + dp(24), ground - dp(46 + random.nextInt(90))});
            orbIn = dp(420 + random.nextInt(420));
        }

        for (int i = obstacles.size() - 1; i >= 0; i--) {
            float[] o = obstacles.get(i);
            o[0] -= speed * dt;
            if (o[0] < -dp(50)) {
                obstacles.remove(i);
                continue;
            }
            float half = dp(15);
            boolean overlapX = Math.abs(o[0] - playerX) < half + playerR * 0.72f;
            boolean overlapY = playerY < o[1] - dp(4);
            if (overlapX && overlapY) {
                dead = true;
                running = false;
                if (score > best) {
                    best = score;
                    prefs.edit().putInt("runner_best", best).apply();
                }
            }
        }
        for (int i = orbs.size() - 1; i >= 0; i--) {
            float[] o = orbs.get(i);
            o[0] -= speed * dt;
            float py = ground - playerR - playerY;
            if (Math.hypot(o[0] - playerX, o[1] - py) < playerR + dp(13)) {
                score += 25;
                orbs.remove(i);
            } else if (o[0] < -dp(30)) {
                orbs.remove(i);
            }
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float ground = h * 0.82f;

        if (running) {
            long now = System.nanoTime();
            float dt = Math.min(0.04f, (now - lastFrame) / 1_000_000_000f);
            lastFrame = now;
            if (dt > 0f) step(dt);
            postInvalidateOnAnimation();
        }

        // Cielo de cristal
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(0, 0, 0, h,
                new int[]{Color.rgb(15, 23, 52), Color.rgb(23, 58, 94), Color.rgb(15, 118, 110)},
                null, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(null);

        // Orbes decorativos
        paint.setColor(Color.argb(52, 255, 255, 255));
        canvas.drawCircle(w * 0.82f, h * 0.2f, dp(52), paint);
        paint.setColor(Color.argb(36, 217, 70, 239));
        canvas.drawCircle(w * 0.14f, h * 0.3f, dp(38), paint);

        // Suelo
        paint.setColor(Color.argb(215, 226, 242, 252));
        canvas.drawRect(0, ground, w, h, paint);
        paint.setColor(accent);
        canvas.drawRect(0, ground, w, ground + dp(3), paint);

        // Obstaculos: bloques de cristal oscuro
        for (float[] o : obstacles) {
            RectF r = new RectF(o[0] - dp(15), ground - o[1], o[0] + dp(15), ground);
            paint.setColor(Color.argb(225, 30, 41, 59));
            canvas.drawRoundRect(r, dp(7), dp(7), paint);
            paint.setColor(Color.argb(120, 255, 255, 255));
            canvas.drawRoundRect(new RectF(r.left + dp(3), r.top + dp(3), r.right - dp(3), r.top + dp(12)),
                    dp(5), dp(5), paint);
        }

        // Orbes coleccionables
        for (float[] o : orbs) {
            paint.setColor(Color.rgb(250, 204, 21));
            canvas.drawCircle(o[0], o[1], dp(9), paint);
            paint.setColor(Color.argb(190, 255, 255, 255));
            canvas.drawCircle(o[0] - dp(3), o[1] - dp(3), dp(3), paint);
        }

        // Jugador: prisma de cristal
        float px = w * 0.18f;
        float py = ground - dp(17) - playerY;
        paint.setColor(Color.argb(70, 15, 23, 42));
        canvas.drawOval(new RectF(px - dp(17), ground - dp(4), px + dp(17), ground + dp(4)), paint);
        Path prism = new Path();
        prism.moveTo(px, py - dp(20));
        prism.lineTo(px + dp(17), py + dp(13));
        prism.lineTo(px - dp(17), py + dp(13));
        prism.close();
        paint.setShader(new LinearGradient(px, py - dp(20), px, py + dp(14),
                new int[]{Color.argb(235, 224, 242, 254), accent},
                null, Shader.TileMode.CLAMP));
        canvas.drawPath(prism, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1.4f));
        paint.setColor(Color.argb(220, 255, 255, 255));
        canvas.drawPath(prism, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.rgb(15, 23, 42));
        canvas.drawCircle(px - dp(5), py + dp(1), dp(2.2f), paint);
        canvas.drawCircle(px + dp(5), py + dp(1), dp(2.2f), paint);

        // Marcador
        paint.setColor(Color.WHITE);
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setFakeBoldText(true);
        paint.setTextSize(dp(19));
        canvas.drawText("Puntos " + score, dp(18), dp(34), paint);
        paint.setTextAlign(Paint.Align.RIGHT);
        paint.setTextSize(dp(15));
        canvas.drawText("Récord " + best, w - dp(18), dp(34), paint);
        paint.setFakeBoldText(false);

        if (!running) {
            paint.setColor(Color.argb(120, 2, 6, 23));
            canvas.drawRect(0, 0, w, h, paint);
            paint.setColor(Color.WHITE);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setFakeBoldText(true);
            paint.setTextSize(dp(27));
            canvas.drawText(dead ? "Fin de la partida" : "Prisma Runner", w / 2f, h * 0.42f, paint);
            paint.setFakeBoldText(false);
            paint.setTextSize(dp(16));
            canvas.drawText(dead ? "Toca para volver a jugar" : "Toca para saltar y esquivar",
                    w / 2f, h * 0.42f + dp(34), paint);
            if (dead) {
                canvas.drawText("Puntos " + score + " · Récord " + best,
                        w / 2f, h * 0.42f + dp(62), paint);
            }
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        running = false;
        super.onDetachedFromWindow();
    }
}
