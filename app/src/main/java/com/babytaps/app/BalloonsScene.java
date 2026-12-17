package com.babytaps.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;

import java.util.ArrayList;

/** Balloons float up into the sky. Touch one and it pops into confetti, and its colour is spoken. */
public class BalloonsScene extends SceneView {
    private static class Balloon {
        float x, y, r, phase, speed;
        int color;
        float grow;
    }

    private static class Bit {
        float x, y, vx, vy, rot, vr, life;
        int color;
    }

    private final ArrayList<Balloon> balloons = new ArrayList<Balloon>();
    private final ArrayList<Bit> bits = new ArrayList<Bit>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private final Path path = new Path();
    private Shader sky;
    private float spawn;

    public BalloonsScene(Context c) {
        super(c);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        sky = new LinearGradient(0, 0, 0, h, 0xFF74C0FC, 0xFFD0EBFF, Shader.TileMode.CLAMP);
        balloons.clear();
        for (int i = 0; i < 6; i++) add(rand(0.1f, 0.9f) * w, rand(0.3f, 1.1f) * h, 1f);
    }

    private void add(float x, float y, float grow) {
        Balloon b = new Balloon();
        b.x = x;
        b.y = y;
        b.r = rand(38, 56) * dp;
        b.phase = rand(0, 6.28f);
        b.speed = rand(35, 60) * dp;
        b.color = rnd.nextInt(7);
        b.grow = grow;
        balloons.add(b);
    }

    @Override
    protected void update(float dt) {
        spawn -= dt;
        if (spawn <= 0 && balloons.size() < 9) {
            spawn = rand(1.2f, 2.2f);
            add(rand(0.1f, 0.9f) * getWidth(), getHeight() + 80 * dp, 1f);
        }
        for (int i = balloons.size() - 1; i >= 0; i--) {
            Balloon b = balloons.get(i);
            b.grow = Math.min(1f, b.grow + dt * 3);
            b.y -= b.speed * dt;
            b.x += (float) Math.sin(time * 1.2f + b.phase) * 18 * dp * dt;
            if (b.y < -b.r * 3) balloons.remove(i);
        }
        for (int i = bits.size() - 1; i >= 0; i--) {
            Bit p = bits.get(i);
            p.vy += 320 * dp * dt;
            p.vx *= 1 - dt * 1.5f;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.rot += p.vr * dt;
            p.life -= dt;
            if (p.life <= 0) bits.remove(i);
        }
    }

    @Override
    protected void render(Canvas c) {
        paint.setShader(sky);
        c.drawRect(0, 0, getWidth(), getHeight(), paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xCCFFFFFF);
        float cx = (time * 10 * dp) % (getWidth() + 300 * dp) - 150 * dp;
        c.drawCircle(cx, getHeight() * 0.2f, 40 * dp, paint);
        c.drawCircle(cx + 45 * dp, getHeight() * 0.18f, 55 * dp, paint);
        c.drawCircle(cx + 95 * dp, getHeight() * 0.21f, 38 * dp, paint);
        paint.setColor(0xFF8CE99A);
        oval.set(-getWidth() * 0.2f, getHeight() * 0.88f, getWidth() * 1.2f, getHeight() * 1.3f);
        c.drawOval(oval, paint);

        for (Balloon b : balloons) {
            float r = b.r * b.grow;
            float sway = (float) Math.sin(time * 1.2f + b.phase);
            // string
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.5f * dp);
            paint.setColor(0x99555577);
            path.reset();
            path.moveTo(b.x, b.y + r * 1.15f);
            path.quadTo(b.x - sway * 14 * dp, b.y + r * 1.9f, b.x + sway * 6 * dp, b.y + r * 2.6f);
            c.drawPath(path, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(ShapeArt.COLORS[b.color]);
            oval.set(b.x - r, b.y - r * 1.15f, b.x + r, b.y + r * 1.15f);
            c.drawOval(oval, paint);
            path.reset();
            path.moveTo(b.x, b.y + r * 1.1f);
            path.lineTo(b.x - r * 0.15f, b.y + r * 1.3f);
            path.lineTo(b.x + r * 0.15f, b.y + r * 1.3f);
            path.close();
            c.drawPath(path, paint);
            paint.setColor(0x66FFFFFF);
            oval.set(b.x - r * 0.6f, b.y - r * 0.8f, b.x - r * 0.2f, b.y - r * 0.2f);
            c.drawOval(oval, paint);
            // a small smile
            paint.setColor(0xAA1D1D35);
            c.drawCircle(b.x - r * 0.28f, b.y - r * 0.05f, r * 0.08f, paint);
            c.drawCircle(b.x + r * 0.28f, b.y - r * 0.05f, r * 0.08f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(r * 0.07f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            oval.set(b.x - r * 0.25f, b.y - r * 0.05f, b.x + r * 0.25f, b.y + r * 0.35f);
            c.drawArc(oval, 20, 140, false, paint);
            paint.setStyle(Paint.Style.FILL);
        }
        for (Bit p : bits) {
            paint.setColor(withAlpha(ShapeArt.COLORS[p.color], Math.min(1f, p.life * 2)));
            c.save();
            c.translate(p.x, p.y);
            c.rotate(p.rot);
            c.drawRect(-5 * dp, -3 * dp, 5 * dp, 3 * dp, paint);
            c.restore();
        }
    }

    @Override
    protected void onDown(int id, float x, float y) {
        for (int i = balloons.size() - 1; i >= 0; i--) {
            Balloon b = balloons.get(i);
            float dx = x - b.x, dy = y - b.y, rr = b.r * 1.3f + 12 * dp;
            if (dx * dx + dy * dy < rr * rr) {
                balloons.remove(i);
                for (int k = 0; k < 26; k++) {
                    Bit p = new Bit();
                    p.x = b.x;
                    p.y = b.y;
                    double a = rand(0, 6.28f);
                    float sp = rand(120, 320) * dp;
                    p.vx = (float) Math.cos(a) * sp;
                    p.vy = (float) Math.sin(a) * sp - 120 * dp;
                    p.rot = rand(0, 360);
                    p.vr = rand(-400, 400);
                    p.life = rand(0.9f, 1.5f);
                    p.color = k % 3 == 0 ? rnd.nextInt(7) : b.color;
                    bits.add(p);
                }
                Sfx.play(Sfx.POP, rand(0.8f, 1.1f), 1f, 30);
                Sfx.sayColor(b.color);
                return;
            }
        }
        if (balloons.size() < 14) {
            add(x, y, 0.1f);
            Sfx.play(Sfx.BLOOP, Sfx.note(rnd, 0.9f), 0.5f, 80);
        }
    }
}
