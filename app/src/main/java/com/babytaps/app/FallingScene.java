package com.babytaps.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;

import java.util.ArrayList;

/** Tap anywhere to drop a smiling shape. They fall, bounce and pile up; tap one to make it jump. */
public class FallingScene extends SceneView {
    private static final int MAX = 22;

    private static class Body {
        float x, y, vx, vy, r, rot, vr, grow, squish, blink, nextBlink, dying = -1;
        int type, color;
    }

    private final ArrayList<Body> bodies = new ArrayList<Body>();
    private final ShapeArt art = new ShapeArt();
    private final Paint bg = new Paint();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private long lastBump;

    public FallingScene(Context c) {
        super(c);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        bg.setShader(new LinearGradient(0, 0, 0, h, 0xFFE7F5FF, 0xFFFFF0F6, Shader.TileMode.CLAMP));
    }

    @Override
    protected void update(float dt) {
        int w = getWidth(), h = getHeight();
        float floor = h - 24 * dp;
        float g = 1800 * dp;
        for (int i = bodies.size() - 1; i >= 0; i--) {
            Body b = bodies.get(i);
            b.grow = Math.min(1f, b.grow + dt * 4);
            b.squish = Math.max(0, b.squish - dt * 2.5f);
            b.nextBlink -= dt;
            if (b.nextBlink <= 0) { b.blink = 0.15f; b.nextBlink = rand(2, 5); }
            b.blink = Math.max(0, b.blink - dt);
            if (b.dying >= 0) {
                b.dying += dt;
                if (b.dying > 0.35f) bodies.remove(i);
                continue;
            }
            b.vy += g * dt;
            b.vx *= (float) Math.pow(0.7, dt);
            b.x += b.vx * dt;
            b.y += b.vy * dt;
            b.rot += b.vr * dt;
            b.vr *= (float) Math.pow(0.3, dt);
            if (b.y > floor - b.r) {
                b.y = floor - b.r;
                if (b.vy > 300 * dp) { b.squish = Math.min(1f, b.vy / (1500 * dp)); bump(b); }
                b.vy = -b.vy * 0.35f;
                b.vx *= 0.9f;
                b.vr = b.vx / b.r * 57f;
            }
            if (b.x < b.r) { b.x = b.r; b.vx = Math.abs(b.vx) * 0.6f; }
            if (b.x > w - b.r) { b.x = w - b.r; b.vx = -Math.abs(b.vx) * 0.6f; }
        }
        // a few relaxation passes so shapes stack instead of sinking into each other
        for (int pass = 0; pass < 4; pass++) {
            for (int i = 0; i < bodies.size(); i++) {
                Body a = bodies.get(i);
                if (a.dying >= 0) continue;
                for (int j = i + 1; j < bodies.size(); j++) {
                    Body b = bodies.get(j);
                    if (b.dying >= 0) continue;
                    float dx = b.x - a.x, dy = b.y - a.y;
                    float min = (a.r + b.r) * 0.92f;
                    float d2 = dx * dx + dy * dy;
                    if (d2 >= min * min) continue;
                    float d = (float) Math.sqrt(d2);
                    if (d < 0.01f) { dx = 0.01f; d = 0.01f; }
                    float nx = dx / d, ny = dy / d, ov = (min - d) / 2;
                    a.x -= nx * ov; a.y -= ny * ov;
                    b.x += nx * ov; b.y += ny * ov;
                    float rel = (b.vx - a.vx) * nx + (b.vy - a.vy) * ny;
                    if (rel < 0) {
                        float imp = -rel * 0.6f;
                        a.vx -= nx * imp; a.vy -= ny * imp;
                        b.vx += nx * imp; b.vy += ny * imp;
                        if (pass == 0 && -rel > 400 * dp) bump(b);
                    }
                }
            }
            for (Body b : bodies) {
                if (b.y > floor - b.r) b.y = floor - b.r;
                b.x = clamp(b.x, b.r, w - b.r);
            }
        }
    }

    private void bump(Body b) {
        long now = android.os.SystemClock.uptimeMillis();
        if (now - lastBump < 90) return;
        lastBump = now;
        Sfx.play(Sfx.BOING, 0.7f + b.type * 0.15f, 0.45f, 0);
    }

    @Override
    protected void render(Canvas c) {
        int w = getWidth(), h = getHeight();
        c.drawRect(0, 0, w, h, bg);
        paint.setColor(0xFFFFD8A8);
        c.drawRect(0, h - 24 * dp, w, h, paint);
        paint.setColor(0xFFFFC078);
        c.drawRect(0, h - 24 * dp, w, h - 20 * dp, paint);
        for (Body b : bodies) {
            float s = b.r * b.grow;
            if (b.dying >= 0) s *= 1 + b.dying * 2;
            float wave = b.squish * (float) Math.sin(b.squish * 18);
            int saved = c.save();
            c.translate(b.x, b.y);
            c.rotate(b.rot);
            c.scale(s * (1 + 0.2f * wave), s * (1 - 0.2f * wave));
            if (b.dying >= 0) c.saveLayerAlpha(-2, -2, 2, 2, (int) (255 * (1 - b.dying / 0.35f)), Canvas.ALL_SAVE_FLAG);
            art.draw(c, b.type, b.color, b.blink > 0 || b.squish > 0.4f, b.vx / (600 * dp), b.vy / (600 * dp), b.squish > 0.2f);
            c.restoreToCount(saved);
        }
    }

    private Body hit(float x, float y) {
        for (int i = bodies.size() - 1; i >= 0; i--) {
            Body b = bodies.get(i);
            float dx = x - b.x, dy = y - b.y;
            if (b.dying < 0 && dx * dx + dy * dy < b.r * b.r * 1.2f) return b;
        }
        return null;
    }

    @Override
    protected void onDown(int id, float x, float y) {
        Body hitB = hit(x, y);
        if (hitB != null) {
            hitB.vy = -rand(900, 1300) * dp;
            hitB.vx += rand(-200, 200) * dp;
            hitB.vr = rand(-400, 400);
            hitB.squish = 1f;
            Sfx.play(Sfx.POP, 0.8f + hitB.type * 0.15f, 0.9f, 30);
            return;
        }
        int alive = 0;
        for (Body b : bodies) if (b.dying < 0) alive++;
        if (alive >= MAX) {
            for (Body b : bodies) {
                if (b.dying < 0) { b.dying = 0; break; }
            }
            Sfx.play(Sfx.POP, 1.4f, 0.6f, 0);
        }
        Body b = new Body();
        b.type = rnd.nextInt(ShapeArt.COUNT);
        b.color = ShapeArt.COLORS[rnd.nextInt(ShapeArt.COLORS.length)];
        b.r = Math.min(getWidth(), getHeight()) * rand(0.06f, 0.09f);
        b.x = clamp(x, b.r, getWidth() - b.r);
        b.y = y;
        b.vy = -200 * dp;
        b.vr = rand(-120, 120);
        b.nextBlink = rand(1, 4);
        bodies.add(b);
        Sfx.play(Sfx.BLOOP, Sfx.note(rnd, 0.9f), 0.6f, 40);
    }
}
