package com.babytaps.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.SparseArray;

import java.util.ArrayList;

/** Kaleidoscope: whatever the finger draws is mirrored eight times around the middle, in shifting rainbow colours. */
public class KaleidoScene extends SceneView {
    private static final int MIRRORS = 8;

    private static class Seg {
        float x1, y1, x2, y2, hue, life, width;
    }

    private static class Dot {
        float x, y, hue, life;
    }

    private final ArrayList<Seg> segs = new ArrayList<Seg>();
    private final ArrayList<Dot> dots = new ArrayList<Dot>();
    private final SparseArray<float[]> last = new SparseArray<float[]>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] hsv = {0, 0.75f, 1};
    private float hue, spin, idle;

    public KaleidoScene(Context c) {
        super(c);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override
    protected void update(float dt) {
        spin += dt * 6f;
        hue = (hue + dt * 40) % 360;
        idle += dt;
        if (idle > 3f && getWidth() > 0) {
            // draw a slow flower by itself so the screen is never empty
            float a = time * 1.3f, rr = Math.min(getWidth(), getHeight()) * (0.12f + 0.1f * (float) Math.sin(time * 0.7f));
            float x = getWidth() / 2f + (float) Math.cos(a) * rr, y = getHeight() / 2f + (float) Math.sin(a * 2) * rr * 0.6f;
            float[] p = last.get(-99);
            if (p != null) addSeg(p[0], p[1], x, y, 5 * dp);
            last.put(-99, new float[]{x, y});
        }
        for (int i = segs.size() - 1; i >= 0; i--) {
            Seg s = segs.get(i);
            s.life -= dt * 0.25f;
            if (s.life <= 0) segs.remove(i);
        }
        for (int i = dots.size() - 1; i >= 0; i--) {
            Dot d = dots.get(i);
            d.life -= dt * 0.5f;
            if (d.life <= 0) dots.remove(i);
        }
    }

    private void addSeg(float x1, float y1, float x2, float y2, float width) {
        if (segs.size() > 900) segs.remove(0);
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        Seg s = new Seg();
        float[] a = unspin(x1 - cx, y1 - cy), b = unspin(x2 - cx, y2 - cy);
        s.x1 = a[0];
        s.y1 = a[1];
        s.x2 = b[0];
        s.y2 = b[1];
        s.hue = hue;
        s.life = 1f;
        s.width = width;
        segs.add(s);
    }

    /** Turns a point back by the current spin, so the drawing stays under the finger. */
    private float[] unspin(float x, float y) {
        double a = -Math.toRadians(spin);
        float cs = (float) Math.cos(a), sn = (float) Math.sin(a);
        return new float[]{x * cs - y * sn, x * sn + y * cs};
    }

    @Override
    protected void render(Canvas c) {
        c.drawColor(0xFF0E0B24);
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        c.save();
        c.translate(cx, cy);
        c.rotate(spin);
        paint.setStyle(Paint.Style.STROKE);
        for (int m = 0; m < MIRRORS; m++) {
            c.save();
            c.rotate(m * 360f / MIRRORS);
            if (m % 2 == 1) c.scale(1, -1);
            for (Seg s : segs) {
                hsv[0] = s.hue;
                paint.setColor(withAlpha(Color.HSVToColor(hsv), s.life));
                paint.setStrokeWidth(s.width * (0.5f + 0.5f * s.life));
                c.drawLine(s.x1, s.y1, s.x2, s.y2, paint);
            }
            c.restore();
        }
        paint.setStyle(Paint.Style.FILL);
        for (int m = 0; m < MIRRORS; m++) {
            c.save();
            c.rotate(m * 360f / MIRRORS);
            if (m % 2 == 1) c.scale(1, -1);
            for (Dot d : dots) {
                hsv[0] = d.hue;
                paint.setColor(withAlpha(Color.HSVToColor(hsv), d.life * 0.8f));
                c.drawCircle(d.x, d.y, 16 * dp * (1.4f - d.life * 0.4f), paint);
            }
            c.restore();
        }
        c.restore();
    }

    @Override
    protected void onDown(int id, float x, float y) {
        idle = 0;
        last.remove(-99);
        last.put(id, new float[]{x, y});
        Dot d = new Dot();
        float[] q = unspin(x - getWidth() / 2f, y - getHeight() / 2f);
        d.x = q[0];
        d.y = q[1];
        d.hue = hue;
        d.life = 1f;
        dots.add(d);
        Sfx.play(Sfx.CHIME, Sfx.note(rnd, 1f), 0.5f, 120);
    }

    @Override
    protected void onMove(int id, float x, float y) {
        float[] p = last.get(id);
        if (p == null) return;
        float dx = x - p[0], dy = y - p[1];
        if (dx * dx + dy * dy < (4 * dp) * (4 * dp)) return;
        idle = 0;
        addSeg(p[0], p[1], x, y, 7 * dp);
        p[0] = x;
        p[1] = y;
        Sfx.play(Sfx.TWINKLE, Sfx.note(rnd, 1f), 0.3f, 140);
    }

    @Override
    protected void onUp(int id, float x, float y) {
        last.remove(id);
    }
}
