package com.babytaps.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;

import java.util.ArrayList;

/** Soap bubbles float up; touching one pops it. Tapping empty space blows a new bubble. */
public class BubblesScene extends SceneView {
    private static class Bubble {
        float x, y, r, vy, phase, hue, grow;
    }

    private static class Drop {
        float x, y, vx, vy, life;
        int color;
    }

    private final ArrayList<Bubble> bubbles = new ArrayList<Bubble>();
    private final ArrayList<Drop> drops = new ArrayList<Drop>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bg = new Paint();
    private final RectF oval = new RectF();
    private final float[] hsv = new float[3];
    private float spawnAcc;

    public BubblesScene(Context c) {
        super(c);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        bg.setShader(new LinearGradient(0, 0, 0, h, 0xFF9AD8FF, 0xFFE6F7FF, Shader.TileMode.CLAMP));
    }

    private Bubble add(float x, float y, float r) {
        Bubble b = new Bubble();
        b.x = x;
        b.y = y;
        b.r = r;
        b.vy = rand(35, 80) * dp;
        b.phase = rand(0, 6.28f);
        b.hue = rand(0, 360);
        bubbles.add(b);
        return b;
    }

    @Override
    protected void update(float dt) {
        int w = getWidth(), h = getHeight();
        spawnAcc += dt;
        if (spawnAcc > 0.8f && bubbles.size() < 22) {
            spawnAcc = rand(-0.4f, 0f);
            float r = rand(28, 70) * dp;
            add(rand(r, w - r), h + r, r);
        }
        for (int i = bubbles.size() - 1; i >= 0; i--) {
            Bubble b = bubbles.get(i);
            b.grow = Math.min(1f, b.grow + dt * 3);
            b.y -= b.vy * dt;
            b.x += (float) Math.cos(time * 1.3f + b.phase) * 25 * dp * dt;
            b.hue = (b.hue + dt * 30) % 360;
            if (b.y < -b.r * 2) bubbles.remove(i);
        }
        for (int i = drops.size() - 1; i >= 0; i--) {
            Drop d = drops.get(i);
            d.life -= dt;
            d.vy += 600 * dp * dt;
            d.x += d.vx * dt;
            d.y += d.vy * dt;
            if (d.life <= 0) drops.remove(i);
        }
    }

    @Override
    protected void render(Canvas c) {
        c.drawRect(0, 0, getWidth(), getHeight(), bg);
        // soft clouds
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x66FFFFFF);
        float cx = (time * 12 * dp) % (getWidth() + 300 * dp) - 150 * dp;
        c.drawCircle(cx, getHeight() * 0.18f, 50 * dp, paint);
        c.drawCircle(cx + 50 * dp, getHeight() * 0.16f, 65 * dp, paint);
        c.drawCircle(cx + 110 * dp, getHeight() * 0.19f, 45 * dp, paint);

        for (Bubble b : bubbles) {
            float r = b.r * b.grow;
            hsv[0] = b.hue;
            hsv[1] = 0.45f;
            hsv[2] = 1f;
            int col = Color.HSVToColor(hsv);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(withAlpha(col, 0.22f));
            c.drawCircle(b.x, b.y, r, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(4 * dp);
            paint.setColor(withAlpha(col, 0.55f));
            c.drawCircle(b.x, b.y, r - 2 * dp, paint);
            paint.setStrokeWidth(1.5f * dp);
            paint.setColor(0xCCFFFFFF);
            c.drawCircle(b.x, b.y, r, paint);
            paint.setStrokeWidth(r * 0.12f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(0xDDFFFFFF);
            oval.set(b.x - r * 0.65f, b.y - r * 0.65f, b.x + r * 0.65f, b.y + r * 0.65f);
            c.drawArc(oval, 200, 50, false, paint);
            paint.setStyle(Paint.Style.FILL);
            c.drawCircle(b.x + r * 0.35f, b.y + r * 0.4f, r * 0.07f, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        for (Drop d : drops) {
            paint.setColor(withAlpha(d.color, Math.min(1f, d.life * 2.5f)));
            c.drawCircle(d.x, d.y, 4 * dp, paint);
        }
    }

    private boolean popAt(float x, float y) {
        boolean any = false;
        for (int i = bubbles.size() - 1; i >= 0; i--) {
            Bubble b = bubbles.get(i);
            float dx = x - b.x, dy = y - b.y, rr = b.r * 1.15f + 10 * dp;
            if (dx * dx + dy * dy < rr * rr && b.grow > 0.6f) {
                bubbles.remove(i);
                hsv[0] = b.hue;
                hsv[1] = 0.55f;
                hsv[2] = 1f;
                int col = Color.HSVToColor(hsv);
                for (int k = 0; k < 14; k++) {
                    Drop d = new Drop();
                    double a = k * Math.PI * 2 / 14;
                    d.x = b.x + (float) Math.cos(a) * b.r;
                    d.y = b.y + (float) Math.sin(a) * b.r;
                    float sp = rand(120, 260) * dp;
                    d.vx = (float) Math.cos(a) * sp;
                    d.vy = (float) Math.sin(a) * sp - 100 * dp;
                    d.life = rand(0.35f, 0.6f);
                    d.color = col;
                    drops.add(d);
                }
                Sfx.play(Sfx.POP, clamp(60 * dp / b.r, 0.6f, 1.6f), 0.9f, 25);
                any = true;
            }
        }
        return any;
    }

    @Override
    protected void onDown(int id, float x, float y) {
        if (!popAt(x, y)) {
            add(x, y, rand(22, 40) * dp);
            Sfx.play(Sfx.BLOOP, Sfx.note(rnd, 1f), 0.4f, 60);
        }
    }

    @Override
    protected void onMove(int id, float x, float y) {
        popAt(x, y);
    }
}
