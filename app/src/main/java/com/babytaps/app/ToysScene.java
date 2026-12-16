package com.babytaps.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.CornerPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;

import java.util.ArrayList;

/** Friendly shapes with faces that can be grabbed, dragged and flung around. */
public class ToysScene extends SceneView {
    private static final int CIRCLE = 0, STAR = 1, HEART = 2, SQUARE = 3, TRIANGLE = 4, FLOWER = 5;
    private static final int[] TYPES = {CIRCLE, STAR, HEART, SQUARE, TRIANGLE, FLOWER, CIRCLE};
    private static final int[] COLORS = {0xFFFF5A5F, 0xFFFFC234, 0xFFFF7EB6, 0xFF4DABF7, 0xFF51CF66, 0xFF9775FA, 0xFFFFA94D};

    private final Path[] shapes = new Path[6];
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bg = new Paint();
    private final RectF oval = new RectF();

    private static class Toy {
        int type, color, pointer = -1;
        float x, y, vx, vy, r, rot, vr, squish, blink, nextBlink, bob;
        float offX, offY, lastX, lastY;
        long lastT;
    }

    private final ArrayList<Toy> toys = new ArrayList<Toy>();

    private static class Ring {
        float x, y, t;
    }

    private final ArrayList<Ring> rings = new ArrayList<Ring>();
    private long lastBoing;

    public ToysScene(Context c) {
        super(c);
        Path p = new Path();
        p.addCircle(0, 0, 1f, Path.Direction.CW);
        shapes[CIRCLE] = p;
        shapes[STAR] = makeStar(5, 1.15f, 0.6f);
        p = new Path();
        p.moveTo(0, 0.95f);
        p.cubicTo(-1.5f, -0.05f, -0.95f, -1.2f, 0, -0.5f);
        p.cubicTo(0.95f, -1.2f, 1.5f, -0.05f, 0, 0.95f);
        p.close();
        shapes[HEART] = p;
        p = new Path();
        p.addRoundRect(new RectF(-0.9f, -0.9f, 0.9f, 0.9f), 0.3f, 0.3f, Path.Direction.CW);
        shapes[SQUARE] = p;
        p = new Path();
        p.moveTo(0, -1.1f);
        p.lineTo(1f, 0.75f);
        p.lineTo(-1f, 0.75f);
        p.close();
        shapes[TRIANGLE] = p;
        p = new Path();
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            p.addCircle((float) Math.cos(a) * 0.62f, (float) Math.sin(a) * 0.62f, 0.45f, Path.Direction.CW);
        }
        shapes[FLOWER] = p;
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        bg.setShader(new LinearGradient(0, 0, 0, h, 0xFFFFF4DC, 0xFFFFDDE8, Shader.TileMode.CLAMP));
        float r = Math.min(w, h) * 0.09f;
        if (toys.isEmpty()) {
            for (int i = 0; i < TYPES.length; i++) {
                Toy t = new Toy();
                t.type = TYPES[i];
                t.color = COLORS[i];
                t.r = r * rand(0.85f, 1.15f);
                t.x = rand(t.r, w - t.r);
                t.y = rand(t.r, h - t.r);
                t.vx = rand(-80, 80) * dp;
                t.vy = rand(-80, 80) * dp;
                t.bob = rand(0, 6.28f);
                t.nextBlink = rand(1, 4);
                toys.add(t);
            }
        } else {
            for (Toy t : toys) {
                t.x = clamp(t.x, t.r, w - t.r);
                t.y = clamp(t.y, t.r, h - t.r);
            }
        }
    }

    @Override
    protected void update(float dt) {
        int w = getWidth(), h = getHeight();
        float friction = (float) Math.pow(0.55, dt);
        for (Toy t : toys) {
            t.squish = Math.max(0, t.squish - dt * 2.5f);
            t.nextBlink -= dt;
            if (t.nextBlink <= 0) {
                t.blink = 0.15f;
                t.nextBlink = rand(2, 5);
            }
            t.blink = Math.max(0, t.blink - dt);
            if (t.pointer >= 0) continue;
            t.vx *= friction;
            t.vy *= friction;
            t.vr *= friction;
            t.x += t.vx * dt;
            t.y += t.vy * dt;
            t.rot += t.vr * dt;
            t.rot *= (float) Math.pow(0.5, dt); // drift back upright
            boolean hit = false;
            if (t.x < t.r) { t.x = t.r; t.vx = Math.abs(t.vx) * 0.8f; hit = true; }
            if (t.x > w - t.r) { t.x = w - t.r; t.vx = -Math.abs(t.vx) * 0.8f; hit = true; }
            if (t.y < t.r) { t.y = t.r; t.vy = Math.abs(t.vy) * 0.8f; hit = true; }
            if (t.y > h - t.r) { t.y = h - t.r; t.vy = -Math.abs(t.vy) * 0.8f; hit = true; }
            if (hit && Math.hypot(t.vx, t.vy) > 250 * dp) {
                t.squish = 0.6f;
                boing(t);
            }
        }
        // simple circle collisions
        for (int i = 0; i < toys.size(); i++) {
            for (int j = i + 1; j < toys.size(); j++) {
                Toy a = toys.get(i), b = toys.get(j);
                float dx = b.x - a.x, dy = b.y - a.y;
                float min = (a.r + b.r) * 0.9f;
                float d2 = dx * dx + dy * dy;
                if (d2 >= min * min || d2 < 0.01f) continue;
                float d = (float) Math.sqrt(d2);
                float nx = dx / d, ny = dy / d, overlap = min - d;
                boolean ag = a.pointer >= 0, bg2 = b.pointer >= 0;
                if (ag && bg2) continue;
                if (ag) { b.x += nx * overlap; b.y += ny * overlap; }
                else if (bg2) { a.x -= nx * overlap; a.y -= ny * overlap; }
                else {
                    a.x -= nx * overlap / 2; a.y -= ny * overlap / 2;
                    b.x += nx * overlap / 2; b.y += ny * overlap / 2;
                }
                float rel = (b.vx - a.vx) * nx + (b.vy - a.vy) * ny;
                if (rel < 0) {
                    float imp = -rel * 0.9f;
                    if (!ag) { a.vx -= nx * imp; a.vy -= ny * imp; }
                    if (!bg2) { b.vx += nx * imp; b.vy += ny * imp; }
                    if (ag && !bg2) { b.vx += nx * imp; b.vy += ny * imp; }
                    if (bg2 && !ag) { a.vx -= nx * imp; a.vy -= ny * imp; }
                    if (-rel > 200 * dp) {
                        a.squish = Math.max(a.squish, 0.5f);
                        b.squish = Math.max(b.squish, 0.5f);
                        boing(b);
                    }
                }
            }
        }
        for (int i = rings.size() - 1; i >= 0; i--) {
            Ring r = rings.get(i);
            r.t += dt;
            if (r.t > 0.6f) rings.remove(i);
        }
    }

    private void boing(Toy t) {
        long now = SystemClock.uptimeMillis();
        if (now - lastBoing < 120) return;
        lastBoing = now;
        Sfx.play(Sfx.BOING, 0.8f + t.type * 0.12f, 0.5f, 0);
    }

    @Override
    protected void render(Canvas c) {
        c.drawRect(0, 0, getWidth(), getHeight(), bg);
        line.setStrokeWidth(4 * dp);
        for (Ring r : rings) {
            float a = 1 - r.t / 0.6f;
            line.setColor(withAlpha(0xFFFFFFFF, a));
            c.drawCircle(r.x, r.y, 20 * dp + r.t * 160 * dp, line);
        }
        for (Toy t : toys) {
            float bob = t.pointer >= 0 ? 0 : (float) Math.sin(time * 2 + t.bob) * 4 * dp;
            fill.setPathEffect(null);
            fill.setColor(0x22000000);
            oval.set(t.x - t.r * 0.9f, t.y + t.r * 0.75f, t.x + t.r * 0.9f, t.y + t.r * 1.05f);
            if (t.pointer < 0) c.drawOval(oval, fill);
            drawToy(c, t, bob);
        }
    }

    private void drawToy(Canvas c, Toy t, float bob) {
        float wave = t.squish * (float) Math.sin(t.squish * 20);
        float lift = t.pointer >= 0 ? 1.12f : 1f;
        c.save();
        c.translate(t.x, t.y + bob);
        c.rotate(t.rot);
        c.scale(t.r * lift * (1 + 0.18f * wave), t.r * lift * (1 - 0.18f * wave));
        Path p = shapes[t.type];
        boolean rounded = t.type == STAR || t.type == TRIANGLE;
        fill.setPathEffect(rounded ? new CornerPathEffect(0.25f) : null);
        fill.setColor(t.color);
        c.drawPath(p, fill);
        line.setPathEffect(fill.getPathEffect());
        line.setStrokeWidth(0.06f);
        line.setColor(0x33000000);
        c.drawPath(p, line);
        line.setPathEffect(null);
        fill.setPathEffect(null);
        if (t.type == FLOWER) {
            fill.setColor(0xFFFFE8A3);
            c.drawCircle(0, 0, 0.62f, fill);
        }
        fill.setColor(0x55FFFFFF);
        oval.set(-0.55f, -0.75f, -0.05f, -0.45f);
        if (t.type != TRIANGLE) c.drawOval(oval, fill);

        float fy = t.type == TRIANGLE ? 0.2f : (t.type == HEART ? -0.05f : 0f);
        float fs = t.type == STAR ? 0.8f : 1f;
        // cheeks
        fill.setColor(0x55FF6B8A);
        c.drawCircle(-0.42f * fs, fy + 0.2f, 0.12f * fs, fill);
        c.drawCircle(0.42f * fs, fy + 0.2f, 0.12f * fs, fill);
        // eyes, looking the way the toy is moving
        float lx = clamp(t.vx / (400 * dp), -1, 1) * 0.06f, ly = clamp(t.vy / (400 * dp), -1, 1) * 0.06f;
        for (int s = -1; s <= 1; s += 2) {
            float ex = s * 0.28f * fs, ey = fy - 0.12f;
            if (t.blink > 0 || t.squish > 0.3f) {
                line.setColor(0xFF2B2B3A);
                line.setStrokeWidth(0.07f);
                c.drawLine(ex - 0.1f * fs, ey, ex + 0.1f * fs, ey, line);
            } else {
                fill.setColor(0xFFFFFFFF);
                c.drawCircle(ex, ey, 0.17f * fs, fill);
                fill.setColor(0xFF2B2B3A);
                c.drawCircle(ex + lx, ey + ly, 0.09f * fs, fill);
            }
        }
        line.setColor(0xFF2B2B3A);
        line.setStrokeWidth(0.07f);
        float m = t.squish > 0.3f || t.pointer >= 0 ? 0.25f : 0.18f;
        oval.set(-m * fs, fy - 0.05f, m * fs, fy + 0.3f);
        c.drawArc(oval, 20, 140, false, line);
        c.restore();
    }

    private Toy hit(float x, float y) {
        for (int i = toys.size() - 1; i >= 0; i--) {
            Toy t = toys.get(i);
            float dx = x - t.x, dy = y - t.y;
            if (dx * dx + dy * dy < (t.r * 1.25f) * (t.r * 1.25f) && t.pointer < 0) return t;
        }
        return null;
    }

    private Toy grabbed(int id) {
        for (Toy t : toys) if (t.pointer == id) return t;
        return null;
    }

    @Override
    protected void onDown(int id, float x, float y) {
        Toy t = hit(x, y);
        if (t != null) {
            t.pointer = id;
            t.offX = t.x - x;
            t.offY = t.y - y;
            t.lastX = x;
            t.lastY = y;
            t.lastT = SystemClock.uptimeMillis();
            t.vx = t.vy = 0;
            t.squish = 1f;
            toys.remove(t);
            toys.add(t);
            Sfx.play(Sfx.POP, 0.7f + t.type * 0.15f, 0.9f, 30);
        } else {
            Ring r = new Ring();
            r.x = x;
            r.y = y;
            rings.add(r);
            for (Toy o : toys) {
                if (o.pointer >= 0) continue;
                float dx = o.x - x, dy = o.y - y;
                float d = (float) Math.sqrt(dx * dx + dy * dy) + 1;
                float range = o.r * 3.5f;
                if (d < range) {
                    float push = (1 - d / range) * 700 * dp;
                    o.vx += dx / d * push;
                    o.vy += dy / d * push;
                    o.vr += rand(-200, 200);
                }
            }
            Sfx.play(Sfx.BLOOP, Sfx.note(rnd, 0.6f), 0.4f, 80);
        }
    }

    @Override
    protected void onMove(int id, float x, float y) {
        Toy t = grabbed(id);
        if (t == null) return;
        long now = SystemClock.uptimeMillis();
        float dt = Math.max(1, now - t.lastT) / 1000f;
        float nvx = (x - t.lastX) / dt, nvy = (y - t.lastY) / dt;
        t.vx = t.vx * 0.5f + nvx * 0.5f;
        t.vy = t.vy * 0.5f + nvy * 0.5f;
        t.lastX = x;
        t.lastY = y;
        t.lastT = now;
        t.x = clamp(x + t.offX, t.r, getWidth() - t.r);
        t.y = clamp(y + t.offY, t.r, getHeight() - t.r);
        t.rot = clamp(t.vx / (60 * dp), -25, 25);
    }

    @Override
    protected void onUp(int id, float x, float y) {
        Toy t = grabbed(id);
        if (t == null) return;
        t.pointer = -1;
        if (SystemClock.uptimeMillis() - t.lastT > 80) {
            t.vx = 0;
            t.vy = 0;
        }
        float sp = (float) Math.hypot(t.vx, t.vy), max = 2500 * dp;
        if (sp > max) {
            t.vx *= max / sp;
            t.vy *= max / sp;
        }
        t.vr = t.vx * 0.15f / dp;
        t.squish = 0.7f;
    }
}
