package com.babytaps.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;

import java.util.ArrayList;

/** A garden: tap to grow a flower that blooms with a smile; butterflies visit the flowers. */
public class GardenScene extends SceneView {
    private static final int[] PETALS = {0xFFFF6B6B, 0xFFFFA8CC, 0xFFFFD43B, 0xFFB197FC, 0xFF74C0FC, 0xFFFF922B, 0xFFFFFFFF};
    private static final int MAX = 14;

    private static class Flower {
        float x, groundY, topY, grow, bloom, wiggle, wilt = -1, size, sway;
        int color, petals;
    }

    private static class Butterfly {
        float x, y, vx, vy, flap, rest;
        int color;
        Flower target;
    }

    private static class Petal {
        float x, y, vx, vy, rot, life;
        int color;
    }

    private final ArrayList<Flower> flowers = new ArrayList<Flower>();
    private final ArrayList<Butterfly> flies = new ArrayList<Butterfly>();
    private final ArrayList<Petal> petals = new ArrayList<Petal>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stem = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sky = new Paint();
    private final Path hills = new Path();
    private final RectF oval = new RectF();
    private float ground;

    public GardenScene(Context c) {
        super(c);
        stem.setStyle(Paint.Style.STROKE);
        stem.setStrokeCap(Paint.Cap.ROUND);
        stem.setColor(0xFF2F9E44);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        ground = h * 0.78f;
        sky.setShader(new LinearGradient(0, 0, 0, ground, 0xFF74C0FC, 0xFFD0EBFF, Shader.TileMode.CLAMP));
        hills.reset();
        hills.moveTo(0, ground);
        hills.quadTo(w * 0.25f, ground - h * 0.12f, w * 0.5f, ground - h * 0.02f);
        hills.quadTo(w * 0.75f, ground - h * 0.14f, w, ground - h * 0.03f);
        hills.lineTo(w, ground);
        hills.close();
        if (flies.isEmpty()) {
            int[] cols = {0xFFFF8787, 0xFFFFD43B, 0xFFB197FC};
            for (int i = 0; i < 3; i++) {
                Butterfly b = new Butterfly();
                b.x = rand(0, w);
                b.y = rand(h * 0.1f, h * 0.5f);
                b.color = cols[i];
                b.flap = rand(0, 6);
                flies.add(b);
            }
        }
        if (flowers.isEmpty()) {
            for (int i = 0; i < 3; i++) plant(w * (0.2f + 0.3f * i), ground - h * rand(0.25f, 0.4f), true);
        }
    }

    private void plant(float x, float y, boolean instant) {
        Flower f = new Flower();
        f.x = x;
        f.groundY = ground + rand(4, 24) * dp;
        f.topY = clamp(y, getHeight() * 0.18f, ground - 70 * dp);
        f.color = PETALS[rnd.nextInt(PETALS.length)];
        f.petals = 5 + rnd.nextInt(3);
        f.size = rand(30, 44) * dp * Math.max(1f, Math.min(getWidth(), getHeight()) / (500 * dp));
        f.sway = rand(0, 6);
        if (instant) { f.grow = 1; f.bloom = 1; }
        flowers.add(f);
        int alive = 0;
        for (Flower o : flowers) if (o.wilt < 0) alive++;
        if (alive > MAX) {
            for (Flower o : flowers) if (o.wilt < 0) { o.wilt = 0; break; }
        }
    }

    @Override
    protected void update(float dt) {
        int w = getWidth(), h = getHeight();
        for (int i = flowers.size() - 1; i >= 0; i--) {
            Flower f = flowers.get(i);
            if (f.grow < 1) {
                f.grow = Math.min(1, f.grow + dt * 1.6f);
                if (f.grow >= 1) Sfx.play(Sfx.CHIME, Sfx.note(rnd, 0.75f), 0.6f, 60);
            } else if (f.bloom < 1) {
                f.bloom = Math.min(1, f.bloom + dt * 2.2f);
            }
            f.wiggle = Math.max(0, f.wiggle - dt * 1.5f);
            if (f.wilt >= 0) {
                f.wilt += dt;
                if (f.wilt > 0.6f) flowers.remove(i);
            }
        }
        for (Butterfly b : flies) {
            b.flap += dt * (b.rest > 0 ? 3 : 14);
            if (b.rest > 0) {
                b.rest -= dt;
                if (b.target != null && b.target.wilt < 0) {
                    b.x = b.target.x + swayX(b.target);
                    b.y = b.target.topY - b.target.size * 0.2f;
                }
                if (b.rest <= 0) { b.target = null; b.vy = -120 * dp; }
                continue;
            }
            if (b.target == null || b.target.wilt >= 0) {
                if (!flowers.isEmpty() && rnd.nextFloat() < dt * 0.3f) {
                    Flower f = flowers.get(rnd.nextInt(flowers.size()));
                    if (f.bloom >= 1 && f.wilt < 0) b.target = f;
                }
            }
            float tx, ty;
            if (b.target != null) {
                tx = b.target.x + swayX(b.target);
                ty = b.target.topY - b.target.size * 0.2f;
            } else {
                tx = w / 2f + (float) Math.sin(time * 0.3f + b.color) * w * 0.4f;
                ty = h * 0.3f + (float) Math.cos(time * 0.5f + b.color) * h * 0.15f;
            }
            float ax = (tx - b.x) * 1.5f + (float) Math.sin(b.flap * 0.3f) * 150 * dp;
            float ay = (ty - b.y) * 1.5f + (float) Math.cos(b.flap * 0.37f) * 200 * dp;
            b.vx = (b.vx + ax * dt) * (float) Math.pow(0.4, dt);
            b.vy = (b.vy + ay * dt) * (float) Math.pow(0.4, dt);
            b.x += b.vx * dt;
            b.y += b.vy * dt;
            if (b.target != null && Math.hypot(tx - b.x, ty - b.y) < 12 * dp) b.rest = rand(2, 4);
        }
        for (int i = petals.size() - 1; i >= 0; i--) {
            Petal p = petals.get(i);
            p.life -= dt;
            p.vy += 120 * dp * dt;
            p.vx *= (float) Math.pow(0.5, dt);
            p.x += (p.vx + (float) Math.sin(p.life * 4) * 40 * dp) * dt;
            p.y += p.vy * dt;
            p.rot += 120 * dt;
            if (p.life <= 0) petals.remove(i);
        }
    }

    private float swayX(Flower f) {
        return (float) Math.sin(time * 1.2f + f.sway) * 4 * dp + (float) Math.sin(f.wiggle * 25) * f.wiggle * 14 * dp;
    }

    @Override
    protected void render(Canvas c) {
        int w = getWidth(), h = getHeight();
        c.drawRect(0, 0, w, ground, sky);
        // sun and clouds
        paint.setColor(0xFFFFE066);
        c.drawCircle(w * 0.85f, h * 0.13f, 36 * dp, paint);
        paint.setColor(0xDDFFFFFF);
        float cx = (time * 15 * dp) % (w + 260 * dp) - 130 * dp;
        c.drawCircle(cx, h * 0.15f, 30 * dp, paint);
        c.drawCircle(cx + 35 * dp, h * 0.13f, 40 * dp, paint);
        c.drawCircle(cx + 75 * dp, h * 0.15f, 28 * dp, paint);
        paint.setColor(0xFF8CE99A);
        c.drawPath(hills, paint);
        paint.setColor(0xFF69DB7C);
        c.drawRect(0, ground, w, h, paint);
        paint.setColor(0xFF51CF66);
        for (float gx = 0; gx < w; gx += 26 * dp) c.drawCircle(gx, ground + 4 * dp, 10 * dp, paint);

        for (Flower f : flowers) drawFlower(c, f);
        for (Petal p : petals) {
            paint.setColor(withAlpha(p.color, Math.min(1f, p.life)));
            c.save();
            c.translate(p.x, p.y);
            c.rotate(p.rot);
            oval.set(-7 * dp, -4 * dp, 7 * dp, 4 * dp);
            c.drawOval(oval, paint);
            c.restore();
        }
        for (Butterfly b : flies) drawButterfly(c, b);
    }

    private void drawFlower(Canvas c, Flower f) {
        float shrink = f.wilt >= 0 ? 1 - f.wilt / 0.6f : 1;
        float headY = f.groundY + (f.topY - f.groundY) * f.grow;
        float sx = swayX(f) * f.grow;
        stem.setStrokeWidth(7 * dp * shrink);
        c.drawLine(f.x, f.groundY, f.x + sx, headY, stem);
        // leaves appear half way
        if (f.grow > 0.5f) {
            float ly = f.groundY + (headY - f.groundY) * 0.4f;
            float ls = Math.min(1, (f.grow - 0.5f) * 3) * f.size * 0.7f * shrink;
            paint.setColor(0xFF40C057);
            c.save();
            c.translate(f.x + sx * 0.4f, ly);
            c.rotate(-35);
            oval.set(0, -ls * 0.3f, ls * 1.4f, ls * 0.3f);
            c.drawOval(oval, paint);
            c.restore();
            c.save();
            c.translate(f.x + sx * 0.5f, ly - ls);
            c.rotate(215);
            oval.set(0, -ls * 0.3f, ls * 1.4f, ls * 0.3f);
            c.drawOval(oval, paint);
            c.restore();
        }
        if (f.grow < 1) {
            paint.setColor(0xFF2F9E44);
            c.drawCircle(f.x + sx, headY, 8 * dp, paint);
            return;
        }
        float b = f.bloom;
        float bs = (b < 0.7f ? b / 0.7f * 1.15f : 1.15f - 0.15f * (b - 0.7f) / 0.3f) * f.size * shrink;
        c.save();
        c.translate(f.x + sx, headY);
        c.rotate(sx * 0.8f);
        paint.setColor(f.color);
        for (int i = 0; i < f.petals; i++) {
            c.save();
            c.rotate(i * 360f / f.petals + time * 6);
            oval.set(-bs * 0.38f, -bs * 1.15f, bs * 0.38f, -bs * 0.2f);
            c.drawOval(oval, paint);
            c.restore();
        }
        if (f.color == 0xFFFFFFFF) {
            paint.setColor(0x22000000);
            c.drawCircle(0, 0, bs * 0.6f, paint);
        }
        paint.setColor(0xFFFFD43B);
        c.drawCircle(0, 0, bs * 0.5f, paint);
        // face
        paint.setColor(0xFF5C3D2E);
        boolean happy = f.wiggle > 0;
        if (happy) {
            stem.setColor(0xFF5C3D2E);
            stem.setStrokeWidth(bs * 0.07f);
            oval.set(-bs * 0.28f, -bs * 0.2f, -bs * 0.08f, 0);
            c.drawArc(oval, 200, 140, false, stem);
            oval.set(bs * 0.08f, -bs * 0.2f, bs * 0.28f, 0);
            c.drawArc(oval, 200, 140, false, stem);
        } else {
            c.drawCircle(-bs * 0.17f, -bs * 0.08f, bs * 0.06f, paint);
            c.drawCircle(bs * 0.17f, -bs * 0.08f, bs * 0.06f, paint);
        }
        stem.setColor(0xFF5C3D2E);
        stem.setStrokeWidth(bs * 0.06f);
        oval.set(-bs * 0.2f, -bs * 0.05f, bs * 0.2f, bs * 0.25f);
        c.drawArc(oval, 20, 140, false, stem);
        stem.setColor(0xFF2F9E44);
        paint.setColor(0x55FF6B8A);
        c.drawCircle(-bs * 0.32f, bs * 0.08f, bs * 0.07f, paint);
        c.drawCircle(bs * 0.32f, bs * 0.08f, bs * 0.07f, paint);
        c.restore();
    }

    private void drawButterfly(Canvas c, Butterfly b) {
        float s = 16 * dp;
        float open = 0.25f + 0.75f * Math.abs((float) Math.sin(b.flap));
        c.save();
        c.translate(b.x, b.y);
        c.rotate(clamp(b.vx / (20 * dp), -25, 25));
        paint.setColor(b.color);
        for (int side = -1; side <= 1; side += 2) {
            c.save();
            c.scale(side * open, 1);
            oval.set(0, -s * 1.1f, s * 1.2f, s * 0.1f);
            c.drawOval(oval, paint);
            oval.set(0, -s * 0.05f, s * 0.85f, s * 0.8f);
            c.drawOval(oval, paint);
            c.restore();
        }
        paint.setColor(0x66FFFFFF);
        c.drawCircle(-s * 0.55f * open, -s * 0.5f, s * 0.18f, paint);
        c.drawCircle(s * 0.55f * open, -s * 0.5f, s * 0.18f, paint);
        paint.setColor(0xFF343A40);
        oval.set(-s * 0.12f, -s * 0.8f, s * 0.12f, s * 0.7f);
        c.drawOval(oval, paint);
        c.drawCircle(0, -s * 0.9f, s * 0.15f, paint);
        c.restore();
    }

    @Override
    protected void onDown(int id, float x, float y) {
        // tapping a flower head makes it giggle and drop a few petals
        for (int i = flowers.size() - 1; i >= 0; i--) {
            Flower f = flowers.get(i);
            if (f.wilt >= 0 || f.grow < 1) continue;
            float dx = x - (f.x + swayX(f)), dy = y - f.topY;
            if (dx * dx + dy * dy < (f.size * 1.3f) * (f.size * 1.3f)) {
                f.wiggle = 1f;
                for (int k = 0; k < 6; k++) {
                    Petal p = new Petal();
                    p.x = f.x + dx * 0.2f;
                    p.y = f.topY;
                    p.vx = rand(-160, 160) * dp;
                    p.vy = rand(-220, -60) * dp;
                    p.life = rand(1.2f, 2f);
                    p.color = f.color;
                    petals.add(p);
                }
                for (Butterfly b : flies) {
                    if (b.target == f) { b.rest = 0; b.target = null; b.vy = -300 * dp; }
                }
                Sfx.play(Sfx.BOING, 1.3f, 0.6f, 60);
                return;
            }
        }
        // tapping a butterfly sends it fluttering away
        for (Butterfly b : flies) {
            if (Math.hypot(x - b.x, y - b.y) < 40 * dp) {
                b.rest = 0;
                b.target = null;
                b.vx = rand(-400, 400) * dp;
                b.vy = -350 * dp;
                Sfx.play(Sfx.TWINKLE, 1.2f, 0.6f, 60);
                return;
            }
        }
        plant(x, y, false);
        Sfx.play(Sfx.BLOOP, 0.7f, 0.6f, 60);
    }
}
