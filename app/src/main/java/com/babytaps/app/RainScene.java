package com.babytaps.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.SparseArray;

import java.util.ArrayList;

/**
 * Smiling clouds. Touch the sky and the nearest cloud floats to the finger and rains;
 * raindrops make puddle rings and little flowers pop up, and after enough rain a rainbow shows.
 */
public class RainScene extends SceneView {
    private static class Cloud {
        float x, y, tx, size;
        int owner = -1;
        float rainT;
    }

    private static class Drop {
        float x, y, vy;
    }

    private static class Ring {
        float x, y, life;
    }

    private static class Sprout {
        float x, grow;
        int color;
    }

    private final Cloud[] clouds = new Cloud[3];
    private final ArrayList<Drop> drops = new ArrayList<Drop>();
    private final ArrayList<Ring> rings = new ArrayList<Ring>();
    private final ArrayList<Sprout> sprouts = new ArrayList<Sprout>();
    private final SparseArray<Cloud> held = new SparseArray<Cloud>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private float wet, rainbow;

    public RainScene(Context c) {
        super(c);
        for (int i = 0; i < clouds.length; i++) clouds[i] = new Cloud();
    }

    private float ground() {
        return getHeight() * 0.8f;
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        for (int i = 0; i < clouds.length; i++) {
            Cloud c = clouds[i];
            c.x = c.tx = w * (0.2f + 0.3f * i);
            c.y = h * (0.16f + 0.06f * (i % 2));
            c.size = Math.min(w, h) / (360f * dp) * (i == 1 ? 1.15f : 1f);
        }
    }

    @Override
    protected void update(float dt) {
        float g = ground();
        boolean raining = false;
        for (Cloud c : clouds) {
            c.x += (c.tx - c.x) * Math.min(1f, dt * 3);
            if (c.owner >= 0) {
                raining = true;
                c.rainT -= dt;
                while (c.rainT <= 0) {
                    c.rainT += 0.035f;
                    Drop d = new Drop();
                    d.x = c.x + rand(-50, 50) * dp * c.size;
                    d.y = c.y + 20 * dp * c.size;
                    d.vy = rand(350, 500) * dp;
                    drops.add(d);
                }
            } else if (Math.abs(c.tx - c.x) < 2 * dp) {
                c.tx += (float) Math.sin(time * 0.3f + c.y) * 0.2f * dp;
            }
        }
        if (raining) wet = Math.min(1f, wet + dt * 0.12f);
        else wet = Math.max(0f, wet - dt * 0.03f);
        float target = wet > 0.5f && !raining ? 1f : (wet > 0.8f ? 0.7f : 0f);
        rainbow += (target - rainbow) * Math.min(1f, dt * 0.8f);

        for (int i = drops.size() - 1; i >= 0; i--) {
            Drop d = drops.get(i);
            d.vy += 600 * dp * dt;
            d.y += d.vy * dt;
            if (d.y >= g + rand(0, getHeight() * 0.15f)) {
                drops.remove(i);
                if (rings.size() < 40) {
                    Ring r = new Ring();
                    r.x = d.x;
                    r.y = d.y;
                    r.life = 1f;
                    rings.add(r);
                }
                Sfx.play(Sfx.DRIP, Sfx.note(rnd, 0.9f), 0.35f, 90);
                if (rnd.nextInt(45) == 0 && sprouts.size() < 30) {
                    Sprout s = new Sprout();
                    s.x = d.x;
                    s.color = rnd.nextInt(7);
                    sprouts.add(s);
                }
            }
        }
        for (int i = rings.size() - 1; i >= 0; i--) {
            Ring r = rings.get(i);
            r.life -= dt * 1.5f;
            if (r.life <= 0) rings.remove(i);
        }
        for (Sprout s : sprouts) s.grow = Math.min(1f, s.grow + dt * 0.8f);
    }

    @Override
    protected void render(Canvas c) {
        int w = getWidth(), h = getHeight();
        float g = ground();
        int skyTop = blend(0xFF8FD3FF, 0xFF9AA5B8, wet * 0.6f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(skyTop);
        c.drawRect(0, 0, w, g, paint);
        // sun peeks out when it is not raining
        paint.setColor(withAlpha(0xFFFFD43B, 1f - wet * 0.7f));
        c.drawCircle(w * 0.88f, h * 0.12f, 36 * dp, paint);

        if (rainbow > 0.02f) {
            int[] cols = {0xFFFF6B6B, 0xFFFFA94D, 0xFFFFE066, 0xFF69DB7C, 0xFF4DABF7, 0xFF9775FA};
            paint.setStyle(Paint.Style.STROKE);
            float band = 12 * dp;
            paint.setStrokeWidth(band);
            for (int k = 0; k < cols.length; k++) {
                float rad = Math.min(w, h) * 0.55f - k * band;
                oval.set(w / 2f - rad, g - rad, w / 2f + rad, g + rad);
                paint.setColor(withAlpha(cols[k], rainbow * 0.85f));
                c.drawArc(oval, 180, 180, false, paint);
            }
            paint.setStyle(Paint.Style.FILL);
        }

        paint.setColor(blend(0xFF8CE99A, 0xFF69DB7C, wet));
        c.drawRect(0, g, w, h, paint);

        for (Sprout s : sprouts) {
            float sh = 34 * dp * s.grow;
            paint.setColor(0xFF2F9E44);
            c.drawRect(s.x - 1.5f * dp, g + 30 * dp - sh, s.x + 1.5f * dp, g + 30 * dp, paint);
            if (s.grow > 0.5f) {
                float fr = 9 * dp * (s.grow - 0.5f) * 2;
                paint.setColor(ShapeArt.COLORS[s.color]);
                for (int k = 0; k < 5; k++) {
                    double a = k * Math.PI * 2 / 5;
                    c.drawCircle(s.x + (float) Math.cos(a) * fr, g + 30 * dp - sh + (float) Math.sin(a) * fr, fr * 0.7f, paint);
                }
                paint.setColor(0xFFFFE066);
                c.drawCircle(s.x, g + 30 * dp - sh, fr * 0.6f, paint);
            }
        }

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2 * dp);
        for (Ring r : rings) {
            paint.setColor(withAlpha(0xFFFFFFFF, r.life * 0.8f));
            float rad = (1 - r.life) * 22 * dp + 3 * dp;
            oval.set(r.x - rad, r.y - rad * 0.35f, r.x + rad, r.y + rad * 0.35f);
            c.drawOval(oval, paint);
        }
        paint.setStrokeWidth(3 * dp);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(0xCC4DABF7);
        for (Drop d : drops) c.drawLine(d.x, d.y - 10 * dp, d.x, d.y, paint);
        paint.setStyle(Paint.Style.FILL);

        for (Cloud cl : clouds) drawCloud(c, cl);
    }

    private void drawCloud(Canvas c, Cloud cl) {
        float s = cl.size * dp;
        boolean rain = cl.owner >= 0;
        paint.setColor(rain ? 0xFFDEE2E6 : 0xFFFFFFFF);
        c.drawCircle(cl.x - 40 * s, cl.y + 5 * s, 30 * s, paint);
        c.drawCircle(cl.x, cl.y - 12 * s, 42 * s, paint);
        c.drawCircle(cl.x + 42 * s, cl.y + 4 * s, 32 * s, paint);
        oval.set(cl.x - 70 * s, cl.y - 5 * s, cl.x + 74 * s, cl.y + 30 * s);
        c.drawRoundRect(oval, 18 * s, 18 * s, paint);
        paint.setColor(0xFF1D1D35);
        float blink = (time + cl.y) % 4f < 0.12f ? 0.2f : 1f;
        oval.set(cl.x - 18 * s, cl.y - 2 * s - 4 * s * blink, cl.x - 10 * s, cl.y - 2 * s + 4 * s * blink);
        c.drawOval(oval, paint);
        oval.set(cl.x + 10 * s, cl.y - 2 * s - 4 * s * blink, cl.x + 18 * s, cl.y - 2 * s + 4 * s * blink);
        c.drawOval(oval, paint);
        paint.setColor(0x66FF8787);
        c.drawCircle(cl.x - 26 * s, cl.y + 8 * s, 6 * s, paint);
        c.drawCircle(cl.x + 26 * s, cl.y + 8 * s, 6 * s, paint);
        paint.setColor(0xFF1D1D35);
        if (rain) {
            c.drawCircle(cl.x, cl.y + 12 * s, 5 * s, paint);
        } else {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2.5f * s);
            oval.set(cl.x - 8 * s, cl.y + 2 * s, cl.x + 8 * s, cl.y + 14 * s);
            c.drawArc(oval, 20, 140, false, paint);
            paint.setStyle(Paint.Style.FILL);
        }
    }

    private static int blend(int a, int b, float t) {
        t = clamp(t, 0, 1);
        int r = (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * t);
        int g = (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * t);
        int bl = (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t);
        return Color.rgb(r, g, bl);
    }

    @Override
    protected void onDown(int id, float x, float y) {
        Cloud best = null;
        float bd = Float.MAX_VALUE;
        for (Cloud c : clouds) {
            if (c.owner >= 0) continue;
            float d = Math.abs(c.x - x);
            if (d < bd) {
                bd = d;
                best = c;
            }
        }
        if (best == null) return;
        best.owner = id;
        best.tx = x;
        best.rainT = 0;
        held.put(id, best);
        Sfx.play(Sfx.BLOOP, 0.8f, 0.4f, 100);
    }

    @Override
    protected void onMove(int id, float x, float y) {
        Cloud c = held.get(id);
        if (c != null) c.tx = x;
    }

    @Override
    protected void onUp(int id, float x, float y) {
        Cloud c = held.get(id);
        if (c != null) {
            c.owner = -1;
            held.remove(id);
        }
    }
}
