package com.babytaps.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.SparseArray;

import java.util.ArrayList;

/** Sea surface with real ripples, plus little fish that swim away from fingers. */
public class WaterScene extends SceneView {
    private int gw, gh;
    private float cell;
    private float[] cur, prev;
    private int[] pixels, baseR, baseG, baseB;
    private Bitmap bmp;
    private final RectF dst = new RectF();
    private final Paint bmpPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path tail = new Path();
    private final RectF oval = new RectF();
    private float simAcc, rainAcc;

    private final SparseArray<float[]> touches = new SparseArray<float[]>();

    private static class Fish {
        float x, y, vx, vy, size, phase, turn;
        int color;
    }

    private final ArrayList<Fish> fish = new ArrayList<Fish>();

    private static class Bubble {
        float x, y, r, life;
    }

    private final ArrayList<Bubble> bubbles = new ArrayList<Bubble>();

    private static final int[] FISH_COLORS = {0xFFFF8A3D, 0xFFFFD43B, 0xFFFF6B9A, 0xFF7CE38B, 0xFFB197FC, 0xFFFF5A5F};

    public WaterScene(Context c) {
        super(c);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        cell = Math.max(w, h) / 190f;
        gw = (int) Math.ceil(w / cell) + 2;
        gh = (int) Math.ceil(h / cell) + 2;
        cur = new float[gw * gh];
        prev = new float[gw * gh];
        pixels = new int[gw * gh];
        bmp = Bitmap.createBitmap(gw, gh, Bitmap.Config.ARGB_8888);
        dst.set(-cell, -cell, (gw - 1) * cell, (gh - 1) * cell);
        baseR = new int[gh];
        baseG = new int[gh];
        baseB = new int[gh];
        for (int y = 0; y < gh; y++) {
            float t = y / (float) (gh - 1);
            baseR[y] = (int) (70 + (10 - 70) * t);
            baseG[y] = (int) (200 + (90 - 200) * t);
            baseB[y] = (int) (240 + (170 - 240) * t);
        }
        fish.clear();
        for (int i = 0; i < 6; i++) {
            Fish f = new Fish();
            f.x = rand(0.1f, 0.9f) * w;
            f.y = rand(0.15f, 0.9f) * h;
            float a = rand(0, 6.28f);
            f.vx = (float) Math.cos(a) * 60 * dp;
            f.vy = (float) Math.sin(a) * 30 * dp;
            f.size = rand(22, 36) * dp * Math.max(1f, Math.min(w, h) / (500 * dp));
            f.phase = rand(0, 6.28f);
            f.color = FISH_COLORS[i % FISH_COLORS.length];
            fish.add(f);
        }
    }

    private void drop(float x, float y, float radiusCells, float amp) {
        if (cur == null) return;
        int cx = (int) (x / cell) + 1, cy = (int) (y / cell) + 1;
        int r = (int) Math.ceil(radiusCells);
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                int gx = cx + dx, gy = cy + dy;
                if (gx < 1 || gy < 1 || gx >= gw - 1 || gy >= gh - 1) continue;
                float d = (float) Math.sqrt(dx * dx + dy * dy);
                if (d > radiusCells) continue;
                cur[gy * gw + gx] += amp * (0.5f + 0.5f * (float) Math.cos(Math.PI * d / radiusCells));
            }
        }
    }

    private void step() {
        float[] c = cur, p = prev;
        int w = gw;
        for (int y = 1; y < gh - 1; y++) {
            int row = y * w;
            for (int x = 1; x < w - 1; x++) {
                int i = row + x;
                float n = (c[i - 1] + c[i + 1] + c[i - w] + c[i + w]) * 0.5f - p[i];
                p[i] = n - n * 0.012f;
            }
        }
        prev = c;
        cur = p;
    }

    @Override
    protected void update(float dt) {
        if (cur == null) return;
        simAcc += dt;
        int steps = 0;
        while (simAcc >= 1f / 60f && steps < 3) {
            step();
            simAcc -= 1f / 60f;
            steps++;
        }
        if (steps == 3) simAcc = 0;

        rainAcc += dt;
        if (rainAcc > 0.9f) {
            rainAcc = 0;
            drop(rand(0, getWidth()), rand(0, getHeight()), 2f, rand(40, 90));
        }

        int w = getWidth(), h = getHeight();
        for (int i = 0; i < fish.size(); i++) {
            Fish f = fish.get(i);
            f.phase += dt * (6 + (float) Math.hypot(f.vx, f.vy) / (25 * dp));
            // gentle wandering
            f.turn += rand(-1.5f, 1.5f) * dt;
            f.turn = clamp(f.turn, -0.8f, 0.8f);
            float ang = (float) Math.atan2(f.vy, f.vx) + f.turn * dt;
            float speed = (float) Math.hypot(f.vx, f.vy);
            float cruise = 60 * dp;
            speed += (cruise - speed) * Math.min(1f, dt * 0.8f);
            f.vx = (float) Math.cos(ang) * speed;
            f.vy = (float) Math.sin(ang) * speed;
            // run away from fingers
            for (int k = 0; k < touches.size(); k++) {
                float[] t = touches.valueAt(k);
                float dx = f.x - t[0], dy = f.y - t[1];
                float d = (float) Math.sqrt(dx * dx + dy * dy) + 1;
                float range = 200 * dp;
                if (d < range) {
                    float push = (1 - d / range) * 1600 * dp * dt;
                    f.vx += dx / d * push;
                    f.vy += dy / d * push;
                }
            }
            // stay on screen
            float m = f.size * 1.5f;
            if (f.x < m) f.vx += 200 * dp * dt;
            if (f.x > w - m) f.vx -= 200 * dp * dt;
            if (f.y < m) f.vy += 200 * dp * dt;
            if (f.y > h - m) f.vy -= 200 * dp * dt;
            float sp = (float) Math.hypot(f.vx, f.vy), maxSp = 380 * dp;
            if (sp > maxSp) {
                f.vx *= maxSp / sp;
                f.vy *= maxSp / sp;
            }
            f.x = clamp(f.x + f.vx * dt, -f.size, w + f.size);
            f.y = clamp(f.y + f.vy * dt, -f.size, h + f.size);
            if (rnd.nextFloat() < dt * 2) drop(f.x, f.y, 1.5f, 6);
            if (rnd.nextFloat() < dt * 0.4f) addBubble(f.x + (float) Math.cos(ang) * f.size, f.y, rand(3, 6) * dp);
        }

        for (int i = bubbles.size() - 1; i >= 0; i--) {
            Bubble b = bubbles.get(i);
            b.life -= dt;
            b.y -= 50 * dp * dt;
            b.x += (float) Math.sin(b.life * 6 + b.r) * 10 * dp * dt;
            if (b.life <= 0) bubbles.remove(i);
        }
    }

    private void addBubble(float x, float y, float r) {
        if (bubbles.size() > 80) return;
        Bubble b = new Bubble();
        b.x = x; b.y = y; b.r = r; b.life = rand(1.2f, 2.2f);
        bubbles.add(b);
    }

    @Override
    protected void render(Canvas c) {
        if (cur == null) return;
        float[] h = cur;
        int w = gw;
        int[] px = pixels;
        for (int y = 0; y < gh; y++) {
            int row = y * w;
            for (int x = 0; x < w; x++) {
                int i = row + x;
                float dx = 0, dy = 0;
                if (x > 0 && x < w - 1 && y > 0 && y < gh - 1) {
                    dx = h[i + 1] - h[i - 1];
                    dy = h[i + w] - h[i - w];
                }
                int ry = y + (int) (dy * 0.03f);
                if (ry < 0) ry = 0; else if (ry >= gh) ry = gh - 1;
                float light = -(dx + dy) * 0.3f;
                float spec = light > 30 ? (light - 30) * 0.8f : 0;
                int r = (int) (baseR[ry] + light + spec);
                int g = (int) (baseG[ry] + light + spec);
                int b = (int) (baseB[ry] + light * 0.7f + spec);
                if (r < 0) r = 0; else if (r > 255) r = 255;
                if (g < 0) g = 0; else if (g > 255) g = 255;
                if (b < 0) b = 0; else if (b > 255) b = 255;
                px[i] = 0xFF000000 | (r << 16) | (g << 8) | b;
            }
        }
        bmp.setPixels(px, 0, w, 0, 0, w, gh);

        c.drawBitmap(bmp, null, dst, bmpPaint);
        for (int i = 0; i < fish.size(); i++) drawFish(c, fish.get(i));

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.5f * dp);
        for (int i = 0; i < bubbles.size(); i++) {
            Bubble b = bubbles.get(i);
            paint.setColor(withAlpha(0xFFFFFFFF, Math.min(1f, b.life) * 0.8f));
            c.drawCircle(b.x, b.y, b.r, paint);
        }
        paint.setStyle(Paint.Style.FILL);
    }

    private void drawFish(Canvas c, Fish f) {
        float s = f.size;
        float ang = (float) Math.toDegrees(Math.atan2(f.vy, f.vx));
        boolean flip = f.vx < 0;
        c.save();
        c.translate(f.x, f.y);
        c.rotate(ang);
        if (flip) c.scale(1, -1);
        float wag = (float) Math.sin(f.phase) * s * 0.25f;
        paint.setColor(f.color);
        tail.reset();
        tail.moveTo(-s * 0.7f, 0);
        tail.lineTo(-s * 1.55f, -s * 0.65f + wag);
        tail.lineTo(-s * 1.55f, s * 0.65f + wag);
        tail.close();
        c.drawPath(tail, paint);
        oval.set(-s, -s * 0.6f, s, s * 0.6f);
        c.drawOval(oval, paint);
        paint.setColor(0x55FFFFFF);
        oval.set(-s * 0.6f, -s * 0.45f, s * 0.5f, -s * 0.1f);
        c.drawOval(oval, paint);
        paint.setColor(0xFFFFFFFF);
        c.drawCircle(s * 0.5f, -s * 0.12f, s * 0.2f, paint);
        paint.setColor(0xFF1B1B2F);
        c.drawCircle(s * 0.56f, -s * 0.12f, s * 0.1f, paint);
        c.restore();
    }

    @Override
    protected void onDown(int id, float x, float y) {
        drop(x, y, 4f, 600);
        touches.put(id, new float[]{x, y, x, y});
        for (int k = 0; k < 5; k++) addBubble(x + rand(-15, 15) * dp, y + rand(-10, 10) * dp, rand(3, 9) * dp);
        Sfx.play(Sfx.BLOOP, Sfx.note(rnd, 0.8f), 0.8f, 60);
    }

    @Override
    protected void onMove(int id, float x, float y) {
        float[] t = touches.get(id);
        if (t == null) return;
        t[0] = x;
        t[1] = y;
        float dx = x - t[2], dy = y - t[3];
        if (dx * dx + dy * dy > (10 * dp) * (10 * dp)) {
            drop(x, y, 3f, 220);
            t[2] = x;
            t[3] = y;
            Sfx.play(Sfx.BLOOP, Sfx.note(rnd, 1f), 0.3f, 260);
        }
    }

    @Override
    protected void onUp(int id, float x, float y) {
        touches.remove(id);
    }
}
