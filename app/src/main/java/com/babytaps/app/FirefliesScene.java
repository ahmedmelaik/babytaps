package com.babytaps.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.SparseArray;

import java.util.ArrayList;

/** Glowing fireflies in a night garden. They gather around fingers and scatter when let go. */
public class FirefliesScene extends SceneView {
    private static final int N = 45;
    private static final int[] GLOW = {0xFFE9FF70, 0xFFFFE066, 0xFFB2F2BB, 0xFFFFC9A9};

    private final float[] x = new float[N], y = new float[N], vx = new float[N], vy = new float[N], ph = new float[N], orbit = new float[N];
    private final int[] col = new int[N];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bg = new Paint();
    private final Path grass = new Path();
    private final SparseArray<float[]> touches = new SparseArray<float[]>();
    private boolean placed;

    private static class Ring {
        float x, y, t;
    }

    private final ArrayList<Ring> rings = new ArrayList<Ring>();

    public FirefliesScene(Context c) {
        super(c);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        bg.setShader(new LinearGradient(0, 0, 0, h, new int[]{0xFF050B24, 0xFF10234A, 0xFF1B3A4B}, null, Shader.TileMode.CLAMP));
        if (!placed) {
            placed = true;
            for (int i = 0; i < N; i++) {
                x[i] = rand(0, w);
                y[i] = rand(0, h * 0.85f);
                ph[i] = rand(0, 6.28f);
                orbit[i] = rand(30, 110) * dp;
                col[i] = GLOW[rnd.nextInt(GLOW.length)];
            }
        }
        grass.reset();
        grass.moveTo(0, h);
        float step = 18 * dp;
        for (float gx = 0; gx <= w + step; gx += step) {
            float gh = h * 0.08f + (float) Math.sin(gx * 0.05f) * 10 * dp + rand(0, 20) * dp;
            grass.lineTo(gx - step / 2, h - gh * 0.4f);
            grass.lineTo(gx, h - gh);
        }
        grass.lineTo(w, h);
        grass.close();
    }

    @Override
    protected void update(float dt) {
        int w = getWidth(), h = getHeight();
        for (int i = 0; i < N; i++) {
            ph[i] += dt;
            float ax = (float) Math.sin(ph[i] * 1.3f + i) * 60 * dp;
            float ay = (float) Math.cos(ph[i] * 1.1f + i * 2) * 60 * dp;
            if (touches.size() > 0) {
                float[] t = touches.valueAt(i % touches.size());
                double a = ph[i] * (1.5 + (i % 3) * 0.4) + i;
                float tx = t[0] + (float) Math.cos(a) * orbit[i];
                float ty = t[1] + (float) Math.sin(a) * orbit[i];
                ax += (tx - x[i]) * 6;
                ay += (ty - y[i]) * 6;
                vx[i] *= (float) Math.pow(0.1, dt);
                vy[i] *= (float) Math.pow(0.1, dt);
            } else {
                vx[i] *= (float) Math.pow(0.5, dt);
                vy[i] *= (float) Math.pow(0.5, dt);
            }
            vx[i] += ax * dt;
            vy[i] += ay * dt;
            x[i] += vx[i] * dt;
            y[i] += vy[i] * dt;
            if (x[i] < 0) { x[i] = 0; vx[i] = Math.abs(vx[i]); }
            if (x[i] > w) { x[i] = w; vx[i] = -Math.abs(vx[i]); }
            if (y[i] < 0) { y[i] = 0; vy[i] = Math.abs(vy[i]); }
            if (y[i] > h) { y[i] = h; vy[i] = -Math.abs(vy[i]); }
        }
        for (int i = rings.size() - 1; i >= 0; i--) {
            Ring r = rings.get(i);
            r.t += dt;
            if (r.t > 0.8f) rings.remove(i);
        }
    }

    @Override
    protected void render(Canvas c) {
        int w = getWidth(), h = getHeight();
        c.drawRect(0, 0, w, h, bg);
        paint.setStyle(Paint.Style.FILL);
        // moon
        paint.setColor(0x22FFF3BF);
        c.drawCircle(w * 0.15f, h * 0.15f, 70 * dp, paint);
        paint.setColor(0xFFFFF3BF);
        c.drawCircle(w * 0.15f, h * 0.15f, 40 * dp, paint);
        paint.setColor(0xFF0B1636);
        c.drawCircle(w * 0.15f + 16 * dp, h * 0.15f - 10 * dp, 36 * dp, paint);

        paint.setColor(0xFF0A2A1E);
        c.drawPath(grass, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3 * dp);
        for (Ring r : rings) {
            paint.setColor(withAlpha(0xFFE9FF70, 1 - r.t / 0.8f));
            c.drawCircle(r.x, r.y, 10 * dp + r.t * 120 * dp, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < N; i++) {
            float pulse = 0.55f + 0.45f * (float) Math.sin(ph[i] * 3 + i);
            paint.setColor(withAlpha(col[i], 0.12f * pulse));
            c.drawCircle(x[i], y[i], 22 * dp, paint);
            paint.setColor(withAlpha(col[i], 0.35f * pulse));
            c.drawCircle(x[i], y[i], 10 * dp, paint);
            paint.setColor(withAlpha(0xFFFFFFFF, 0.5f + 0.5f * pulse));
            c.drawCircle(x[i], y[i], 3.5f * dp, paint);
        }
    }

    @Override
    protected void onDown(int id, float x0, float y0) {
        touches.put(id, new float[]{x0, y0});
        Ring r = new Ring();
        r.x = x0;
        r.y = y0;
        rings.add(r);
        Sfx.play(Sfx.TWINKLE, Sfx.note(rnd, 0.7f), 0.6f, 60);
    }

    @Override
    protected void onMove(int id, float x0, float y0) {
        float[] t = touches.get(id);
        if (t != null) {
            t[0] = x0;
            t[1] = y0;
        }
    }

    @Override
    protected void onUp(int id, float x0, float y0) {
        if (touches.get(id) == null) return;
        touches.remove(id);
        if (touches.size() == 0) {
            for (int i = 0; i < N; i++) {
                double a = rnd.nextFloat() * Math.PI * 2;
                float sp = rand(150, 400) * dp;
                vx[i] += (float) Math.cos(a) * sp;
                vy[i] += (float) Math.sin(a) * sp;
            }
            Sfx.play(Sfx.CHIME, Sfx.note(rnd, 1f), 0.4f, 60);
        }
    }
}
