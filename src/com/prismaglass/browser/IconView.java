package com.prismaglass.browser;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/**
 * Iconos vectoriales propios dibujados con Canvas (estilo lineal coherente,
 * sin emojis ni recursos de terceros). Cada icono se dibuja en una caja
 * logica de 24x24 y se escala al tamano de la vista.
 */
public class IconView extends View {

    public enum Kind {
        BACK, FORWARD, RELOAD, HOME, LOCK, WARN, GLOBE, STAR, STAR_FILL,
        TABS, MORE, CLOSE, PLUS, SEARCH, SHARE, COPY, HISTORY, BOOKMARK,
        SETTINGS, DESKTOP, DOWNLOAD, SHIELD, PALETTE, READER, TRASH,
        CHECK, CHEVRON_R, CHEVRON_U, CHEVRON_D, TEXT, WINDOW, RESTORE,
        ENGINE, SPARKLE, INFO, EYE, GAME, QR, MOON, PUZZLE, TIMER,
        PRIVATE, TRANSLATE, LINK, FOLDER, PLAY,
        USER, NEWS, MIC, PRINT, LIST, PIN, SPEAKER, EDIT,
        ARROW_UP, ARROW_DOWN, SUN, KEY, IMAGE, CLOCK, HOME_GRID
    }

    private Kind kind;
    private int color = Color.rgb(15, 23, 42);
    private boolean filled = false;
    private int cutout = Color.TRANSPARENT;
    private int badge = 0;
    private int badgeColor = Color.rgb(56, 189, 248);
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);

    public IconView(Context context, Kind kind) {
        super(context);
        this.kind = kind;
        setFocusable(true);
    }

    public void setKind(Kind kind) { this.kind = kind; invalidate(); }
    /** Glifo relleno estilo SF Symbols para baldosas de color (menú/ajustes).
     *  cutout = color de la baldosa, para los huecos del glifo. */
    public void setFilled(boolean filled, int cutout) {
        this.filled = filled; this.cutout = cutout; invalidate();
    }
    public void setIconColor(int color) { this.color = color; invalidate(); }
    public void setBadge(int badge, int badgeColor) {
        this.badge = badge; this.badgeColor = badgeColor; invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;
        float pad = Math.min(w, h) * (filled ? 0.10f : 0.19f);
        float size = Math.min(w, h) - pad * 2;
        float ox = (w - size) / 2f, oy = (h - size) / 2f;
        float u = size / 24f; // unidad logica

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.7f); // unidades logicas: el canvas ya escala
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setColor(color);
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(color);

        canvas.save();
        canvas.translate(ox, oy);
        canvas.scale(u, u);
        if (!filled || !drawFilled(canvas)) drawIcon(canvas);
        canvas.restore();

        if (badge > 0) {
            float r = Math.min(w, h) * 0.21f;
            float cx = w - r - 2, cy = r + 2;
            fill.setColor(badgeColor);
            canvas.drawCircle(cx, cy, r, fill);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(Color.WHITE);
            paint.setStrokeWidth(1.5f);
            canvas.drawCircle(cx, cy, r, paint);
            fill.setColor(Color.WHITE);
            fill.setTextAlign(Paint.Align.CENTER);
            fill.setTextSize(r * 1.25f);
            fill.setFakeBoldText(true);
            Paint.FontMetrics fm = fill.getFontMetrics();
            canvas.drawText(String.valueOf(badge), cx, cy - (fm.ascent + fm.descent) / 2f, fill);
            fill.setFakeBoldText(false);
        }
    }


    private Paint cutPaint() {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);
        p.setColor(cutout);
        return p;
    }
    private void thickLine(Canvas c, float x1, float y1, float x2, float y2, float wdt, Paint p) {
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(wdt);
        p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
        c.drawLine(x1, y1, x2, y2, p);
    }
    /** Glifos rellenos pulidos (los del menú principal). */
    private boolean drawFilled(Canvas c) {
        Paint f = new Paint(Paint.ANTI_ALIAS_FLAG);
        f.setStyle(Paint.Style.FILL); f.setColor(color);
        Paint cut = cutPaint();
        switch (kind) {
            case HISTORY: case CLOCK: case TIMER: {
                Path ring = new Path(); ring.setFillType(Path.FillType.EVEN_ODD);
                ring.addCircle(12, 13, 8.6f, Path.Direction.CW);
                ring.addCircle(12, 13, 6.4f, Path.Direction.CW);
                c.drawPath(ring, f);
                thickLine(c, 12, 13, 12, 8.6f, 2.1f, f);
                thickLine(c, 12, 13, 15.4f, 14.8f, 2.1f, f);
                if (kind == Kind.TIMER) { thickLine(c, 9, 2.6f, 15, 2.6f, 2.2f, f); thickLine(c, 12, 2.6f, 12, 4.6f, 2.2f, f); }
                if (kind == Kind.HISTORY) {
                    Path arrow = new Path();
                    arrow.moveTo(2.2f, 6.5f); arrow.lineTo(7.6f, 5.2f); arrow.lineTo(5.4f, 10.2f); arrow.close();
                    c.drawPath(arrow, f);
                }
                return true;
            }
            case DOWNLOAD: {
                Path a = new Path();
                a.moveTo(10.2f, 3f); a.lineTo(13.8f, 3f); a.lineTo(13.8f, 11.4f);
                a.lineTo(17.6f, 11.4f); a.lineTo(12, 17.4f); a.lineTo(6.4f, 11.4f);
                a.lineTo(10.2f, 11.4f); a.close(); c.drawPath(a, f);
                c.drawRoundRect(new RectF(3.6f, 19.2f, 20.4f, 21.6f), 1.2f, 1.2f, f);
                return true;
            }
            case SHIELD: {
                Path sh = new Path();
                sh.moveTo(12, 2.6f); sh.lineTo(19.6f, 5.2f); sh.lineTo(19.6f, 11.6f);
                sh.quadTo(19.6f, 18.2f, 12, 21.6f);
                sh.quadTo(4.4f, 18.2f, 4.4f, 11.6f); sh.lineTo(4.4f, 5.2f); sh.close();
                c.drawPath(sh, f);
                thickLine(c, 8.4f, 12.2f, 11, 14.8f, 2.4f, cut);
                thickLine(c, 11, 14.8f, 15.8f, 9.2f, 2.4f, cut);
                return true;
            }
            case PUZZLE: {
                c.drawRoundRect(new RectF(4, 6.5f, 20, 20.5f), 3.4f, 3.4f, f);
                c.drawCircle(12, 6.2f, 3.4f, f);
                c.drawCircle(12, 13.5f, 3.1f, cut);
                return true;
            }
            case GAME: {
                c.drawRoundRect(new RectF(2.4f, 7.2f, 21.6f, 17.6f), 5.2f, 5.2f, f);
                thickLine(c, 7.4f, 10.2f, 7.4f, 14.6f, 2f, cut);
                thickLine(c, 5.2f, 12.4f, 9.6f, 12.4f, 2f, cut);
                c.drawCircle(15.6f, 11f, 1.5f, cut);
                c.drawCircle(18.4f, 13.8f, 1.5f, cut);
                return true;
            }
            case SEARCH: case ENGINE: {
                Path ring = new Path(); ring.setFillType(Path.FillType.EVEN_ODD);
                ring.addCircle(10.4f, 10.4f, 7.4f, Path.Direction.CW);
                ring.addCircle(10.4f, 10.4f, 5.1f, Path.Direction.CW);
                c.drawPath(ring, f);
                thickLine(c, 15.6f, 15.6f, 20.8f, 20.8f, 3.2f, f);
                return true;
            }
            case READER: case NEWS: {
                Path b = new Path();
                b.moveTo(12, 6.2f); b.quadTo(8, 3.8f, 3.8f, 5f); b.lineTo(3.8f, 19.4f);
                b.quadTo(8, 18.2f, 12, 20.4f); b.quadTo(16, 18.2f, 20.2f, 19.4f);
                b.lineTo(20.2f, 5f); b.quadTo(16, 3.8f, 12, 6.2f); b.close();
                c.drawPath(b, f);
                thickLine(c, 12, 6.2f, 12, 20.4f, 1.6f, cut);
                return true;
            }
            case SHARE: {
                Path a = new Path();
                a.moveTo(12, 2.8f); a.lineTo(17.4f, 8.2f); a.lineTo(13.9f, 8.2f);
                a.lineTo(13.9f, 15f); a.lineTo(10.1f, 15f); a.lineTo(10.1f, 8.2f);
                a.lineTo(6.6f, 8.2f); a.close(); c.drawPath(a, f);
                thickLine(c, 5.2f, 12.4f, 5.2f, 20.2f, 2.5f, f);
                thickLine(c, 5.2f, 20.2f, 18.8f, 20.2f, 2.5f, f);
                thickLine(c, 18.8f, 20.2f, 18.8f, 12.4f, 2.5f, f);
                return true;
            }
            case COPY: {
                c.drawRoundRect(new RectF(8.6f, 8.6f, 20.8f, 20.8f), 3f, 3f, f);
                Paint back = new Paint(Paint.ANTI_ALIAS_FLAG);
                back.setStyle(Paint.Style.STROKE); back.setStrokeWidth(2.4f); back.setColor(color);
                c.drawRoundRect(new RectF(3.6f, 3.6f, 15.4f, 15.4f), 3f, 3f, back);
                c.drawRoundRect(new RectF(11.4f, 11.4f, 17.8f, 17.8f), 2f, 2f, cut);
                return true;
            }
            case DESKTOP: case WINDOW: {
                c.drawRoundRect(new RectF(2.8f, 4.2f, 21.2f, 16.6f), 2.8f, 2.8f, f);
                c.drawRoundRect(new RectF(5.2f, 6.6f, 18.8f, 14.2f), 1.6f, 1.6f, cut);
                thickLine(c, 12, 16.6f, 12, 19.4f, 2.4f, f);
                thickLine(c, 7.4f, 20.6f, 16.6f, 20.6f, 2.4f, f);
                return true;
            }
            case SETTINGS: {
                for (int i = 0; i < 8; i++) {
                    c.save(); c.rotate(i * 45f, 12, 12);
                    c.drawRoundRect(new RectF(10.5f, 2.4f, 13.5f, 7.6f), 1.3f, 1.3f, f);
                    c.restore();
                }
                c.drawCircle(12, 12, 6.9f, f);
                c.drawCircle(12, 12, 3.3f, cut);
                return true;
            }
            case HOME: {
                Path h = new Path();
                h.moveTo(12, 3f); h.lineTo(21, 11.2f); h.lineTo(18.6f, 11.2f);
                h.lineTo(18.6f, 20.6f); h.lineTo(14.2f, 20.6f); h.lineTo(14.2f, 15.4f);
                h.lineTo(9.8f, 15.4f); h.lineTo(9.8f, 20.6f); h.lineTo(5.4f, 20.6f);
                h.lineTo(5.4f, 11.2f); h.lineTo(3f, 11.2f); h.close(); c.drawPath(h, f);
                return true;
            }
            case BOOKMARK: {
                Path b = new Path();
                b.moveTo(6.2f, 3.2f); b.lineTo(17.8f, 3.2f); b.lineTo(17.8f, 20.8f);
                b.lineTo(12, 16.2f); b.lineTo(6.2f, 20.8f); b.close(); c.drawPath(b, f);
                return true;
            }
            case USER: {
                c.drawCircle(12, 8.2f, 4.6f, f);
                Path sh = new Path();
                sh.moveTo(3.8f, 21f); sh.quadTo(4.8f, 14.6f, 12, 14.6f);
                sh.quadTo(19.2f, 14.6f, 20.2f, 21f); sh.close(); c.drawPath(sh, f);
                return true;
            }
            case EDIT: {
                thickLine(c, 3.6f, 7f, 20.4f, 7f, 2.3f, f);
                thickLine(c, 3.6f, 12f, 20.4f, 12f, 2.3f, f);
                thickLine(c, 3.6f, 17f, 20.4f, 17f, 2.3f, f);
                c.drawCircle(9, 7, 2.7f, f); c.drawCircle(15.4f, 12, 2.7f, f); c.drawCircle(8, 17, 2.7f, f);
                c.drawCircle(9, 7, 1.2f, cut); c.drawCircle(15.4f, 12, 1.2f, cut); c.drawCircle(8, 17, 1.2f, cut);
                return true;
            }
            case PRIVATE: {
                Path eye = new Path();
                eye.moveTo(2.6f, 12); eye.quadTo(12, 4.2f, 21.4f, 12);
                eye.quadTo(12, 19.8f, 2.6f, 12); eye.close(); c.drawPath(eye, f);
                c.drawCircle(12, 12, 3.4f, cut);
                thickLine(c, 4.4f, 4.4f, 19.6f, 19.6f, 2.6f, cut);
                return true;
            }
            case EYE: {
                Path eye = new Path();
                eye.moveTo(2.6f, 12); eye.quadTo(12, 4.2f, 21.4f, 12);
                eye.quadTo(12, 19.8f, 2.6f, 12); eye.close(); c.drawPath(eye, f);
                c.drawCircle(12, 12, 3.4f, cut);
                return true;
            }
            case SPARKLE: {
                Path s = new Path();
                s.moveTo(12, 2.8f); s.quadTo(13.4f, 9.2f, 20.8f, 12);
                s.quadTo(13.4f, 14.8f, 12, 21.2f); s.quadTo(10.6f, 14.8f, 3.2f, 12);
                s.quadTo(10.6f, 9.2f, 12, 2.8f); c.drawPath(s, f);
                return true;
            }
            case PALETTE: {
                c.drawCircle(12, 12, 8.8f, f);
                c.drawCircle(8.6f, 9.4f, 1.9f, cut); c.drawCircle(15.4f, 9.4f, 1.9f, cut);
                c.drawCircle(9.4f, 15.6f, 1.9f, cut); c.drawCircle(15.8f, 15.2f, 2.4f, cut);
                return true;
            }
            case MIC: {
                c.drawRoundRect(new RectF(9, 2.8f, 15, 14.6f), 3f, 3f, f);
                Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
                arc.setStyle(Paint.Style.STROKE); arc.setStrokeWidth(2.3f);
                arc.setStrokeCap(Paint.Cap.ROUND); arc.setColor(color);
                c.drawArc(new RectF(5.6f, 7.4f, 18.4f, 19.2f), 0, 180, false, arc);
                thickLine(c, 12, 19.2f, 12, 21.6f, 2.3f, f);
                return true;
            }
            case PRINT: {
                c.drawRoundRect(new RectF(6.8f, 3f, 17.2f, 8.6f), 1.4f, 1.4f, f);
                c.drawRoundRect(new RectF(3.4f, 8.2f, 20.6f, 16.4f), 2.6f, 2.6f, f);
                c.drawRoundRect(new RectF(6.8f, 13.6f, 17.2f, 21f), 1.4f, 1.4f, cut);
                thickLine(c, 9.4f, 16.8f, 14.6f, 16.8f, 1.7f, f);
                return true;
            }
            case IMAGE: {
                c.drawRoundRect(new RectF(3.2f, 4.6f, 20.8f, 19.4f), 3f, 3f, f);
                c.drawCircle(8.6f, 9.8f, 1.9f, cut);
                Path m = new Path();
                m.moveTo(4.6f, 18f); m.lineTo(10.2f, 12.4f); m.lineTo(13.6f, 15.4f);
                m.lineTo(16.2f, 13.2f); m.lineTo(19.4f, 16.4f); m.lineTo(19.4f, 18f); m.close();
                c.drawPath(m, cut);
                return true;
            }
            case LIST: {
                thickLine(c, 9.4f, 6.4f, 20.2f, 6.4f, 2.4f, f);
                thickLine(c, 9.4f, 12f, 20.2f, 12f, 2.4f, f);
                thickLine(c, 9.4f, 17.6f, 20.2f, 17.6f, 2.4f, f);
                c.drawCircle(4.8f, 6.4f, 1.7f, f); c.drawCircle(4.8f, 12f, 1.7f, f); c.drawCircle(4.8f, 17.6f, 1.7f, f);
                return true;
            }
            case LOCK: {
                c.drawRoundRect(new RectF(5.2f, 10.4f, 18.8f, 20.8f), 3f, 3f, f);
                Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
                arc.setStyle(Paint.Style.STROKE); arc.setStrokeWidth(2.5f); arc.setColor(color);
                c.drawArc(new RectF(8, 3.8f, 16, 12.6f), 180, 180, false, arc);
                c.drawCircle(12, 15.6f, 2f, cut);
                return true;
            }
            case MOON: {
                Path m = new Path();
                m.moveTo(20.4f, 15.8f); m.quadTo(10.4f, 17.6f, 8.4f, 9.2f);
                m.quadTo(7.4f, 4.8f, 11f, 3.2f); m.quadTo(5, 6.2f, 5, 12.2f);
                m.quadTo(5, 19.2f, 12.2f, 20.6f); m.quadTo(17.4f, 21.2f, 20.4f, 15.8f);
                c.drawPath(m, f);
                return true;
            }
            case SUN: {
                c.drawCircle(12, 12, 4.8f, f);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    thickLine(c, 12 + (float) Math.cos(a) * 6.8f, 12 + (float) Math.sin(a) * 6.8f,
                            12 + (float) Math.cos(a) * 9.2f, 12 + (float) Math.sin(a) * 9.2f, 2.2f, f);
                }
                return true;
            }
            case TRASH: {
                thickLine(c, 4f, 6.4f, 20f, 6.4f, 2.5f, f);
                c.drawRoundRect(new RectF(9.2f, 3.2f, 14.8f, 6.4f), 1.2f, 1.2f, f);
                Path b = new Path();
                b.moveTo(6.2f, 8.4f); b.lineTo(17.8f, 8.4f); b.lineTo(16.8f, 20.4f);
                b.lineTo(7.2f, 20.4f); b.close(); c.drawPath(b, f);
                thickLine(c, 10.2f, 11.4f, 10.5f, 17.4f, 1.8f, cut);
                thickLine(c, 13.8f, 11.4f, 13.5f, 17.4f, 1.8f, cut);
                return true;
            }
            case INFO: {
                c.drawCircle(12, 12, 8.8f, f);
                c.drawCircle(12, 7.8f, 1.6f, cut);
                thickLine(c, 12, 11.2f, 12, 16.6f, 2.4f, cut);
                return true;
            }
            case QR: {
                c.drawRoundRect(new RectF(3.6f, 3.6f, 10.4f, 10.4f), 2f, 2f, f);
                c.drawRoundRect(new RectF(13.6f, 3.6f, 20.4f, 10.4f), 2f, 2f, f);
                c.drawRoundRect(new RectF(3.6f, 13.6f, 10.4f, 20.4f), 2f, 2f, f);
                c.drawCircle(7, 7, 1.8f, cut); c.drawCircle(17, 7, 1.8f, cut); c.drawCircle(7, 17, 1.8f, cut);
                c.drawRoundRect(new RectF(13.6f, 13.6f, 16.8f, 16.8f), 1f, 1f, f);
                c.drawRoundRect(new RectF(17.4f, 17.4f, 20.4f, 20.4f), 1f, 1f, f);
                return true;
            }
            case FOLDER: {
                Path fo = new Path();
                fo.moveTo(3.4f, 6.4f); fo.lineTo(9.4f, 6.4f); fo.lineTo(11.4f, 9.2f);
                fo.lineTo(20.6f, 9.2f); fo.lineTo(20.6f, 19.2f); fo.lineTo(3.4f, 19.2f); fo.close();
                c.drawPath(fo, f);
                return true;
            }
            case GLOBE: case TRANSLATE: {
                Path ring = new Path(); ring.setFillType(Path.FillType.EVEN_ODD);
                ring.addCircle(12, 12, 8.8f, Path.Direction.CW);
                ring.addCircle(12, 12, 6.7f, Path.Direction.CW);
                c.drawPath(ring, f);
                Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
                arc.setStyle(Paint.Style.STROKE); arc.setStrokeWidth(1.9f); arc.setColor(color);
                c.drawOval(new RectF(8.2f, 3.6f, 15.8f, 20.4f), arc);
                thickLine(c, 3.8f, 9.2f, 20.2f, 9.2f, 1.9f, f);
                thickLine(c, 3.8f, 14.8f, 20.2f, 14.8f, 1.9f, f);
                return true;
            }
            case PLUS: {
                thickLine(c, 12, 4.6f, 12, 19.4f, 3.1f, f);
                thickLine(c, 4.6f, 12, 19.4f, 12, 3.1f, f);
                return true;
            }
            case CHECK: {
                thickLine(c, 4.2f, 12.8f, 9.6f, 18f, 3.1f, f);
                thickLine(c, 9.6f, 18f, 19.8f, 6.2f, 3.1f, f);
                return true;
            }
            case CLOSE: {
                thickLine(c, 6.2f, 6.2f, 17.8f, 17.8f, 3f, f);
                thickLine(c, 17.8f, 6.2f, 6.2f, 17.8f, 3f, f);
                return true;
            }
            case TABS: {
                c.drawRoundRect(new RectF(8.4f, 3.4f, 20.6f, 15.6f), 3.2f, 3.2f, f);
                c.drawRoundRect(new RectF(3.4f, 8.4f, 15.6f, 20.6f), 3.2f, 3.2f, cut);
                Paint back = new Paint(Paint.ANTI_ALIAS_FLAG);
                back.setStyle(Paint.Style.STROKE); back.setStrokeWidth(2.4f); back.setColor(color);
                c.drawRoundRect(new RectF(3.4f, 8.4f, 15.6f, 20.6f), 3.2f, 3.2f, back);
                return true;
            }
            case KEY: {
                Path ring = new Path(); ring.setFillType(Path.FillType.EVEN_ODD);
                ring.addCircle(8, 15.6f, 5.2f, Path.Direction.CW);
                ring.addCircle(8, 15.6f, 2.7f, Path.Direction.CW);
                c.drawPath(ring, f);
                thickLine(c, 11.6f, 12f, 20f, 3.6f, 2.7f, f);
                thickLine(c, 16.8f, 6.8f, 19.8f, 9.8f, 2.5f, f);
                return true;
            }
            case SPEAKER: {
                Path sp = new Path();
                sp.moveTo(3.8f, 9.8f); sp.lineTo(8f, 9.8f); sp.lineTo(13.4f, 5f);
                sp.lineTo(13.4f, 19f); sp.lineTo(8f, 14.2f); sp.lineTo(3.8f, 14.2f); sp.close();
                c.drawPath(sp, f);
                Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
                arc.setStyle(Paint.Style.STROKE); arc.setStrokeWidth(2.2f);
                arc.setStrokeCap(Paint.Cap.ROUND); arc.setColor(color);
                c.drawArc(new RectF(13.8f, 8.4f, 20f, 15.6f), -55, 110, false, arc);
                return true;
            }
            case PLAY: {
                Path pl = new Path();
                pl.moveTo(7.6f, 4.6f); pl.lineTo(19.6f, 12f); pl.lineTo(7.6f, 19.4f); pl.close();
                c.drawPath(pl, f);
                return true;
            }
            case PIN: {
                Path pin = new Path();
                pin.moveTo(14.6f, 3.4f); pin.lineTo(20.6f, 9.4f); pin.lineTo(15.8f, 11f);
                pin.lineTo(13.2f, 15.8f); pin.lineTo(8.4f, 13.2f); pin.lineTo(11f, 10.6f);
                pin.lineTo(9.4f, 5.8f); pin.close(); c.drawPath(pin, f);
                thickLine(c, 8.4f, 13.2f, 4.2f, 19.8f, 2.3f, f);
                return true;
            }
            case LINK: {
                Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
                arc.setStyle(Paint.Style.STROKE); arc.setStrokeWidth(2.9f);
                arc.setStrokeCap(Paint.Cap.ROUND); arc.setColor(color);
                c.drawArc(new RectF(3.2f, 8.8f, 13.8f, 19.4f), 90, 180, false, arc);
                c.drawArc(new RectF(10.2f, 4.6f, 20.8f, 15.2f), 270, 180, false, arc);
                thickLine(c, 8.2f, 12f, 15.8f, 12f, 2.9f, f);
                return true;
            }
            case TEXT: {
                thickLine(c, 4.6f, 5.4f, 19.4f, 5.4f, 2.7f, f);
                thickLine(c, 12, 5.4f, 12, 18.8f, 2.7f, f);
                thickLine(c, 8.2f, 18.8f, 15.8f, 18.8f, 2.7f, f);
                return true;
            }
            case HOME_GRID: {
                c.drawRoundRect(new RectF(3.8f, 3.8f, 11.2f, 11.2f), 2.6f, 2.6f, f);
                c.drawRoundRect(new RectF(12.8f, 3.8f, 20.2f, 11.2f), 2.6f, 2.6f, f);
                c.drawRoundRect(new RectF(3.8f, 12.8f, 11.2f, 20.2f), 2.6f, 2.6f, f);
                c.drawRoundRect(new RectF(12.8f, 12.8f, 20.2f, 20.2f), 2.6f, 2.6f, f);
                return true;
            }
            case RELOAD: case RESTORE: {
                Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
                arc.setStyle(Paint.Style.STROKE); arc.setStrokeWidth(2.9f);
                arc.setStrokeCap(Paint.Cap.ROUND); arc.setColor(color);
                c.drawArc(new RectF(4.4f, 4.4f, 19.6f, 19.6f), -50, 295, false, arc);
                Path a = new Path();
                a.moveTo(20.4f, 3f); a.lineTo(20.2f, 9.2f); a.lineTo(14.2f, 8.2f); a.close();
                c.drawPath(a, f);
                return true;
            }
            default:
                return false;
        }
    }

    private Path path(float... pts) {
        Path p = new Path();
        p.moveTo(pts[0], pts[1]);
        for (int i = 2; i < pts.length; i += 2) p.lineTo(pts[i], pts[i + 1]);
        return p;
    }

    private void line(Canvas c, float x1, float y1, float x2, float y2) {
        c.drawLine(x1, y1, x2, y2, paint);
    }

    private void drawIcon(Canvas c) {
        switch (kind) {
            case BACK:
                c.drawPath(path(15, 4, 7, 12, 15, 20), paint);
                break;
            case FORWARD:
                c.drawPath(path(9, 4, 17, 12, 9, 20), paint);
                break;
            case CHEVRON_R:
                c.drawPath(path(10, 6, 16, 12, 10, 18), paint);
                break;
            case CHEVRON_U:
                c.drawPath(path(5, 15, 12, 8, 19, 15), paint);
                break;
            case CHEVRON_D:
                c.drawPath(path(5, 9, 12, 16, 19, 9), paint);
                break;
            case RELOAD: {
                RectF r = new RectF(4.5f, 4.5f, 19.5f, 19.5f);
                c.drawArc(r, -55, 300, false, paint);
                c.drawPath(path(19.8f, 3.6f, 19.6f, 8.4f, 14.9f, 7.6f), paint);
                break;
            }
            case HOME:
                c.drawPath(path(4, 11, 12, 4, 20, 11), paint);
                c.drawPath(path(6.5f, 9.5f, 6.5f, 20, 17.5f, 20, 17.5f, 9.5f), paint);
                c.drawPath(path(10, 20, 10, 14.5f, 14, 14.5f, 14, 20), paint);
                break;
            case LOCK:
                c.drawRoundRect(new RectF(5.5f, 10.5f, 18.5f, 20.5f), 2.5f, 2.5f, paint);
                c.drawArc(new RectF(8, 4, 16, 13), 180, 180, false, paint);
                c.drawCircle(12, 15.5f, 1.7f, fill);
                break;
            case WARN:
                c.drawPath(path(12, 4, 21, 20, 3, 20, 12, 4), paint);
                line(c, 12, 10, 12, 14.5f);
                c.drawCircle(12, 17.4f, 1.1f, fill);
                break;
            case GLOBE:
                c.drawCircle(12, 12, 8.5f, paint);
                c.drawOval(new RectF(8, 3.5f, 16, 20.5f), paint);
                line(c, 3.8f, 9, 20.2f, 9);
                line(c, 3.8f, 15, 20.2f, 15);
                break;
            case STAR:
            case STAR_FILL: {
                Path star = new Path();
                for (int i = 0; i < 10; i++) {
                    double ang = -Math.PI / 2 + i * Math.PI / 5;
                    float rad = (i % 2 == 0) ? 8.6f : 3.9f;
                    float x = 12 + (float) Math.cos(ang) * rad;
                    float y = 12 + (float) Math.sin(ang) * rad;
                    if (i == 0) star.moveTo(x, y); else star.lineTo(x, y);
                }
                star.close();
                if (kind == Kind.STAR_FILL) c.drawPath(star, fill);
                else c.drawPath(star, paint);
                break;
            }
            case TABS:
                c.drawRoundRect(new RectF(8.5f, 3.5f, 20.5f, 15.5f), 3, 3, paint);
                // segunda tarjeta desplazada, con fondo para tapar el solape
                Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
                bg.setStyle(Paint.Style.FILL);
                bg.setColor(Color.argb(0, 0, 0, 0));
                c.drawRoundRect(new RectF(3.5f, 8.5f, 15.5f, 20.5f), 3, 3, paint);
                break;
            case MORE:
                c.drawCircle(5, 12, 1.9f, fill);
                c.drawCircle(12, 12, 1.9f, fill);
                c.drawCircle(19, 12, 1.9f, fill);
                break;
            case CLOSE:
                line(c, 6, 6, 18, 18);
                line(c, 18, 6, 6, 18);
                break;
            case PLUS:
                line(c, 12, 5, 12, 19);
                line(c, 5, 12, 19, 12);
                break;
            case SEARCH:
                c.drawCircle(10.5f, 10.5f, 6.5f, paint);
                line(c, 15.5f, 15.5f, 20.5f, 20.5f);
                break;
            case SHARE:
                c.drawPath(path(12, 15, 12, 4), paint);
                c.drawPath(path(7.5f, 8, 12, 3.5f, 16.5f, 8), paint);
                c.drawPath(path(5, 12, 5, 20, 19, 20, 19, 12), paint);
                break;
            case COPY:
                c.drawRoundRect(new RectF(9, 9, 20, 20), 2.5f, 2.5f, paint);
                c.drawPath(path(15, 9, 15, 6.5f, 12.5f, 4, 6.5f, 4, 4, 6.5f, 4, 15, 6.5f, 17.5f, 9, 17.5f), paint);
                break;
            case HISTORY: {
                RectF r = new RectF(4, 4.5f, 20, 20.5f);
                c.drawArc(r, 40, 305, false, paint);
                c.drawPath(path(3.8f, 4.2f, 4.2f, 9.2f, 9, 8.2f), paint);
                line(c, 12, 8.5f, 12, 12.5f);
                line(c, 12, 12.5f, 15.5f, 14.5f);
                break;
            }
            case BOOKMARK:
                c.drawPath(path(6.5f, 3.5f, 17.5f, 3.5f, 17.5f, 20.5f, 12, 16, 6.5f, 20.5f, 6.5f, 3.5f), paint);
                break;
            case SETTINGS: {
                // engranaje: circulo central + 8 dientes
                c.drawCircle(12, 12, 3.4f, paint);
                for (int i = 0; i < 8; i++) {
                    double ang = i * Math.PI / 4;
                    float x1 = 12 + (float) Math.cos(ang) * 6.2f;
                    float y1 = 12 + (float) Math.sin(ang) * 6.2f;
                    float x2 = 12 + (float) Math.cos(ang) * 9.2f;
                    float y2 = 12 + (float) Math.sin(ang) * 9.2f;
                    line(c, x1, y1, x2, y2);
                }
                c.drawCircle(12, 12, 6.2f, paint);
                break;
            }
            case DESKTOP:
                c.drawRoundRect(new RectF(3, 4.5f, 21, 16.5f), 2.5f, 2.5f, paint);
                line(c, 12, 16.5f, 12, 20);
                line(c, 7.5f, 20.5f, 16.5f, 20.5f);
                break;
            case DOWNLOAD:
                line(c, 12, 4, 12, 15);
                c.drawPath(path(7, 10.5f, 12, 15.5f, 17, 10.5f), paint);
                c.drawPath(path(4.5f, 17, 4.5f, 20, 19.5f, 20, 19.5f, 17), paint);
                break;
            case SHIELD:
                Path shield = new Path();
                shield.moveTo(12, 3.5f);
                shield.lineTo(19, 6);
                shield.lineTo(19, 11.5f);
                shield.quadTo(19, 17.5f, 12, 20.5f);
                shield.quadTo(5, 17.5f, 5, 11.5f);
                shield.lineTo(5, 6);
                shield.close();
                c.drawPath(shield, paint);
                c.drawPath(path(9, 11.8f, 11.2f, 14, 15.2f, 9.6f), paint);
                break;
            case PALETTE:
                c.drawCircle(12, 12, 8.5f, paint);
                c.drawCircle(8.5f, 9.5f, 1.6f, fill);
                c.drawCircle(15.5f, 9.5f, 1.6f, fill);
                c.drawCircle(9.5f, 15.5f, 1.6f, fill);
                break;
            case READER:
                c.drawPath(path(12, 6.5f, 12, 19.5f), paint);
                Path left = new Path();
                left.moveTo(12, 6.5f);
                left.quadTo(8, 4.5f, 4.5f, 5.5f);
                left.lineTo(4.5f, 18.5f);
                left.quadTo(8, 17.5f, 12, 19.5f);
                c.drawPath(left, paint);
                Path right = new Path();
                right.moveTo(12, 6.5f);
                right.quadTo(16, 4.5f, 19.5f, 5.5f);
                right.lineTo(19.5f, 18.5f);
                right.quadTo(16, 17.5f, 12, 19.5f);
                c.drawPath(right, paint);
                break;
            case TRASH:
                line(c, 4.5f, 6.5f, 19.5f, 6.5f);
                c.drawPath(path(9.5f, 6.5f, 9.5f, 4, 14.5f, 4, 14.5f, 6.5f), paint);
                c.drawPath(path(6.5f, 6.5f, 7.5f, 20, 16.5f, 20, 17.5f, 6.5f), paint);
                line(c, 10, 10.5f, 10.4f, 16.5f);
                line(c, 14, 10.5f, 13.6f, 16.5f);
                break;
            case CHECK:
                c.drawPath(path(4.5f, 12.5f, 9.5f, 17.5f, 19.5f, 6.5f), paint);
                break;
            case TEXT:
                line(c, 5, 6, 19, 6);
                line(c, 12, 6, 12, 19);
                line(c, 8.5f, 19, 15.5f, 19);
                break;
            case WINDOW:
                c.drawRoundRect(new RectF(4, 5, 20, 19), 2.5f, 2.5f, paint);
                line(c, 4, 9.5f, 20, 9.5f);
                c.drawCircle(7, 7.3f, 1f, fill);
                c.drawCircle(10.2f, 7.3f, 1f, fill);
                break;
            case RESTORE:
                c.drawRoundRect(new RectF(4, 4, 20, 20), 4, 4, paint);
                c.drawPath(path(8.5f, 12, 11, 14.5f, 15.8f, 9.5f), paint);
                break;
            case ENGINE:
                c.drawCircle(11, 11, 6.5f, paint);
                line(c, 16, 16, 20.5f, 20.5f);
                c.drawPath(path(8.2f, 11, 11, 8.2f, 13.8f, 11, 11, 13.8f, 8.2f, 11), paint);
                break;
            case SPARKLE: {
                Path s = new Path();
                s.moveTo(12, 3.5f);
                s.quadTo(13.2f, 9, 20.5f, 12);
                s.quadTo(13.2f, 15, 12, 20.5f);
                s.quadTo(10.8f, 15, 3.5f, 12);
                s.quadTo(10.8f, 9, 12, 3.5f);
                c.drawPath(s, paint);
                break;
            }
            case INFO:
                c.drawCircle(12, 12, 8.5f, paint);
                line(c, 12, 11, 12, 16.5f);
                c.drawCircle(12, 7.8f, 1.2f, fill);
                break;

            case GAME:
                c.drawRoundRect(new RectF(3, 8, 21, 17.5f), 4.5f, 4.5f, paint);
                line(c, 7.5f, 11, 7.5f, 15);
                line(c, 5.5f, 13, 9.5f, 13);
                c.drawCircle(15.8f, 11.8f, 1.15f, fill);
                c.drawCircle(18.2f, 14.2f, 1.15f, fill);
                break;
            case QR:
                c.drawRoundRect(new RectF(4, 4, 10, 10), 1.6f, 1.6f, paint);
                c.drawRoundRect(new RectF(14, 4, 20, 10), 1.6f, 1.6f, paint);
                c.drawRoundRect(new RectF(4, 14, 10, 20), 1.6f, 1.6f, paint);
                c.drawCircle(7, 7, 1.5f, fill);
                c.drawCircle(17, 7, 1.5f, fill);
                c.drawCircle(7, 17, 1.5f, fill);
                line(c, 14, 14, 17, 14);
                line(c, 17, 14, 17, 17);
                line(c, 14, 20, 20, 20);
                line(c, 20, 17, 20, 20);
                break;
            case MOON: {
                Path moon = new Path();
                moon.moveTo(19.5f, 15.5f);
                moon.quadTo(10, 17.5f, 8, 9);
                moon.quadTo(7, 4.5f, 10.5f, 3.5f);
                moon.quadTo(4.8f, 6.5f, 4.8f, 12);
                moon.quadTo(4.8f, 19, 12, 20.2f);
                moon.quadTo(17, 20.8f, 19.5f, 15.5f);
                c.drawPath(moon, paint);
                break;
            }
            case PUZZLE:
                c.drawPath(path(9, 4.5f, 15, 4.5f, 15, 8), paint);
                c.drawArc(new RectF(13.5f, 7.5f, 18.5f, 12.5f), 180, 180, false, paint);
                c.drawPath(path(15, 10, 19.5f, 10, 19.5f, 19.5f, 10, 19.5f), paint);
                c.drawArc(new RectF(7.5f, 16.5f, 12.5f, 21.5f), 0, 180, false, paint);
                c.drawPath(path(10, 19.5f, 4.5f, 19.5f, 4.5f, 10, 9, 10), paint);
                c.drawArc(new RectF(7.5f, 5.5f, 12.5f, 10.5f), 90, 180, false, paint);
                break;
            case TIMER:
                c.drawCircle(12, 13.5f, 7.5f, paint);
                line(c, 12, 9.5f, 12, 13.5f);
                line(c, 12, 13.5f, 15.5f, 15.5f);
                line(c, 9.5f, 3.5f, 14.5f, 3.5f);
                line(c, 12, 3.5f, 12, 6);
                break;
            case PRIVATE:
                c.drawPath(path(5, 10.5f, 12, 4, 19, 10.5f), paint);
                c.drawPath(path(7, 9.5f, 7, 20, 17, 20, 17, 9.5f), paint);
                line(c, 4.5f, 4.5f, 19.5f, 19.5f);
                break;
            case TRANSLATE:
                c.drawCircle(12, 12, 8.5f, paint);
                c.drawPath(path(7.5f, 8, 12, 16.5f, 16.5f, 8), paint);
                line(c, 9.3f, 13.5f, 14.7f, 13.5f);
                break;
            case LINK:
                c.drawArc(new RectF(3.5f, 9, 13.5f, 19), 90, 180, false, paint);
                c.drawArc(new RectF(10.5f, 5, 20.5f, 15), 270, 180, false, paint);
                line(c, 8.5f, 12, 15.5f, 12);
                break;
            case FOLDER:
                c.drawPath(path(3.5f, 7, 9, 7, 11, 9.5f, 20.5f, 9.5f, 20.5f, 19, 3.5f, 19, 3.5f, 7), paint);
                break;
            case PLAY: {
                Path play = new Path();
                play.moveTo(8, 5);
                play.lineTo(19, 12);
                play.lineTo(8, 19);
                play.close();
                c.drawPath(play, paint);
                break;
            }

            case USER:
                c.drawCircle(12, 8.5f, 4.2f, paint);
                Path shoulders = new Path();
                shoulders.moveTo(4.5f, 20.5f);
                shoulders.quadTo(5.5f, 14.5f, 12, 14.5f);
                shoulders.quadTo(18.5f, 14.5f, 19.5f, 20.5f);
                c.drawPath(shoulders, paint);
                break;
            case NEWS:
                c.drawRoundRect(new RectF(4, 5, 17, 19.5f), 2, 2, paint);
                c.drawPath(path(17, 9, 20, 9, 20, 17.5f, 17, 19.5f), paint);
                line(c, 7, 9, 14, 9);
                line(c, 7, 12.5f, 14, 12.5f);
                line(c, 7, 16, 11.5f, 16);
                break;
            case MIC: {
                float oldStroke = 1.55f;
                paint.setStrokeWidth(1.25f);
                c.drawRoundRect(new RectF(9.2f, 3, 14.8f, 14.5f), 2.8f, 2.8f, paint);
                c.drawArc(new RectF(5.8f, 7.5f, 18.2f, 19), 0, 180, false, paint);
                line(c, 12, 19, 12, 21.5f);
                paint.setStrokeWidth(1.7f);
                break;
            }
            case PRINT:
                c.drawPath(path(7, 8, 7, 3.5f, 17, 3.5f, 17, 8), paint);
                c.drawRoundRect(new RectF(4, 8, 20, 16), 2, 2, paint);
                c.drawRoundRect(new RectF(7, 13.5f, 17, 20.5f), 1.5f, 1.5f, paint);
                c.drawCircle(17.2f, 11, 1f, fill);
                break;
            case LIST:
                line(c, 9, 6.5f, 20, 6.5f);
                line(c, 9, 12, 20, 12);
                line(c, 9, 17.5f, 20, 17.5f);
                c.drawCircle(5, 6.5f, 1.3f, fill);
                c.drawCircle(5, 12, 1.3f, fill);
                c.drawCircle(5, 17.5f, 1.3f, fill);
                break;
            case PIN:
                c.drawPath(path(14.5f, 4, 20, 9.5f, 15.5f, 11, 13, 15.5f, 8.5f, 13, 11, 10.5f, 9.5f, 6, 14.5f, 4), paint);
                line(c, 8.5f, 13, 4.5f, 19.5f);
                break;
            case SPEAKER:
                c.drawPath(path(4, 10, 8, 10, 13, 5.5f, 13, 18.5f, 8, 14, 4, 14, 4, 10), paint);
                c.drawArc(new RectF(13.5f, 8.5f, 19.5f, 15.5f), -55, 110, false, paint);
                c.drawArc(new RectF(15.5f, 6, 22.5f, 18), -55, 110, false, paint);
                break;
            case EDIT: {
                paint.setStrokeWidth(1.5f);
                line(c, 4, 7, 20, 7);
                line(c, 4, 12, 20, 12);
                line(c, 4, 17, 20, 17);
                c.drawCircle(9, 7, 2.1f, paint);
                c.drawCircle(15, 12, 2.1f, paint);
                c.drawCircle(8, 17, 2.1f, paint);
                paint.setStrokeWidth(1.7f);
                break;
            }
            case ARROW_UP:
                line(c, 12, 20, 12, 5);
                c.drawPath(path(6, 10.5f, 12, 4.5f, 18, 10.5f), paint);
                break;
            case ARROW_DOWN:
                line(c, 12, 4, 12, 19);
                c.drawPath(path(6, 13.5f, 12, 19.5f, 18, 13.5f), paint);
                break;
            case SUN:
                c.drawCircle(12, 12, 4.2f, paint);
                for (int i = 0; i < 8; i++) {
                    double ang = i * Math.PI / 4;
                    line(c, 12 + (float) Math.cos(ang) * 6.4f, 12 + (float) Math.sin(ang) * 6.4f,
                            12 + (float) Math.cos(ang) * 8.8f, 12 + (float) Math.sin(ang) * 8.8f);
                }
                break;
            case KEY:
                c.drawCircle(8, 15.5f, 4.8f, paint);
                line(c, 11.4f, 12.1f, 19.5f, 4);
                line(c, 16.5f, 7, 19.5f, 10);
                line(c, 14, 9.5f, 16.5f, 12);
                break;
            case IMAGE:
                c.drawRoundRect(new RectF(3.5f, 5, 20.5f, 19), 2.5f, 2.5f, paint);
                c.drawCircle(8.5f, 10, 1.8f, paint);
                c.drawPath(path(4.5f, 17.5f, 10, 12.5f, 13.5f, 15.5f, 16, 13.5f, 19.5f, 17), paint);
                break;
            case CLOCK:
                c.drawCircle(12, 12, 8.5f, paint);
                line(c, 12, 7.5f, 12, 12);
                line(c, 12, 12, 15.8f, 14);
                break;
            case HOME_GRID:
                c.drawRoundRect(new RectF(4, 4, 11, 11), 2.5f, 2.5f, paint);
                c.drawRoundRect(new RectF(13.5f, 4, 20.5f, 11), 2.5f, 2.5f, paint);
                c.drawRoundRect(new RectF(4, 13.5f, 11, 20.5f), 2.5f, 2.5f, paint);
                c.drawRoundRect(new RectF(13.5f, 13.5f, 20.5f, 20.5f), 2.5f, 2.5f, paint);
                break;
            case EYE:
                Path eye = new Path();
                eye.moveTo(3, 12);
                eye.quadTo(12, 4.5f, 21, 12);
                eye.quadTo(12, 19.5f, 3, 12);
                c.drawPath(eye, paint);
                c.drawCircle(12, 12, 3.2f, paint);
                break;
        }
    }

    private long downAt = 0L;

    /** Click directo en el UP: el performClick posteado de View puede
     *  perderse si la vista aun no esta adjunta a la ventana. */
    @Override public boolean onTouchEvent(MotionEvent event) {
        if (!isClickable()) return super.onTouchEvent(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downAt = event.getEventTime();
                setPressed(true);
                return true;
            case MotionEvent.ACTION_UP:
                boolean wasPressed = isPressed();
                setPressed(false);
                if (wasPressed && event.getEventTime() - downAt < 500
                        && event.getX() >= 0 && event.getX() <= getWidth()
                        && event.getY() >= 0 && event.getY() <= getHeight()) {
                    performClick();
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                setPressed(false);
                return true;
            default:
                return true;
        }
    }
}
