package com.babytaps.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.SparseArray;

import java.util.ArrayList;

/** Night sky: every touch bursts into colourful stars, dragging leaves a sparkly trail. */
public class StarsScene extends SceneView {
    private static final int[] COLORS = {0xFFFFE066, 0xFFFF8FAB, 0xFF8FD3FF, 0xFFB69CFF, 0xFF9CFFB0, 0xFFFFB36B, 0xFFFFFFFF};
    private static final int MAX = 700;

    private final Path star = makeStar(5, 1f, 0.45f);
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bg = new Paint();

    private final float[] px = new float[MAX], py = new float[MAX], vx = new float[MAX], vy = new float[MAX];
    private final float[] life = new float[MAX], maxLife = new float[MAX], size = new float[MAX], rot = new float[MAX], vr = new float[MAX];
    private final int[] col = new int[MAX];
    private int count;

    private static final int BG_N = 140;
    private final float[] bx = new float[BG_N], by = new float[BG_N], bs = new float[BG_N], bp = new float[BG_N];

    private static class Big {
        float x, y, t, size, rot;
        int color;
    }

    private final ArrayList<Big> bigs = new ArrayList<Big>();
    private final SparseArray<float[]> lastPos = new SparseArray<float[]>();

    public StarsScene(Context c) {
        super(c);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        bg.setShader(new LinearGradient(0, 0, 0, h, new int[]{0xFF0B1033, 0xFF241A5C, 0xFF3D1F6E}, null, Shader.TileMode.CLAMP));
        for (int i = 0; i < BG_N; i++) {
            bx[i] = rnd.nextFloat() * w;
            by[i] = rnd.nextFloat() * h;
            bs[i] = rand(0.8f, 2.4f) * dp;
            bp[i] = rand(0, 6.28f);
        }
    }

    private void spawn(float x, float y, float svx, float svy, float s, int color, float l) {
        if (count >= MAX) return;
        int i = count++;
        px[i] = x; py[i] = y; vx[i] = svx; vy[i] = svy; size[i] = s; col[i] = color;
        life[i] = l; maxLife[i] = l; rot[i] = rand(0, 360); vr[i] = rand(-240, 240);
    }

    @Override
    protected void update(float dt) {
        float g = 160 * dp;
        float drag = (float) Math.pow(0.35, dt);
        for (int i = 0; i < count; i++) {
            life[i] -= dt;
            if (life[i] <= 0) {
                int l = --count;
                px[i] = px[l]; py[i] = py[l]; vx[i] = vx[l]; vy[i] = vy[l]; size[i] = size[l]; col[i] = col[l];
                life[i] = life[l]; maxLife[i] = maxLife[l]; rot[i] = rot[l]; vr[i] = vr[l];
                i--;
                continue;
            }
            vx[i] *= drag;
            vy[i] = vy[i] * drag + g * dt;
            px[i] += vx[i] * dt;
            py[i] += vy[i] * dt;
            rot[i] += vr[i] * dt;
        }
        for (int i = bigs.size() - 1; i >= 0; i--) {
            Big b = bigs.get(i);
            b.t += dt;
            b.rot += 40 * dt;
            if (b.t > 1.4f) bigs.remove(i);
        }
        // Occasional shooting star so the sky is never fully still.
        if (rnd.nextFloat() < dt * 0.25f) {
            float x = rand(0, getWidth() * 0.6f), y = rand(0, getHeight() * 0.3f);
            for (int k = 0; k < 8; k++) {
                spawn(x - k * 6 * dp, y - k * 3 * dp, 420 * dp, 160 * dp, (5 - k * 0.4f) * dp, 0xFFFFFFFF, 1.1f);
            }
        }
    }

    private void drawStar(Canvas c, float x, float y, float s, float r, int color) {
        paint.setColor(color);
        c.save();
        c.translate(x, y);
        c.rotate(r);
        c.scale(s, s);
        c.drawPath(star, paint);
        c.restore();
    }

    @Override
    protected void render(Canvas c) {
        c.drawRect(0, 0, getWidth(), getHeight(), bg);
        for (int i = 0; i < BG_N; i++) {
            float a = 0.45f + 0.4f * (float) Math.sin(time * 1.7f + bp[i]);
            paint.setColor(withAlpha(0xFFFFFFFF, a));
            c.drawCircle(bx[i], by[i], bs[i], paint);
        }
        for (int i = 0; i < count; i++) {
            float a = life[i] / maxLife[i];
            drawStar(c, px[i], py[i], size[i] * (0.4f + 0.6f * a), rot[i], withAlpha(col[i], a));
        }
        for (int i = 0; i < bigs.size(); i++) {
            Big b = bigs.get(i);
            float t = b.t;
            float s = t < 0.25f ? (t / 0.25f) * 1.25f : 1.25f - 0.25f * Math.min(1f, (t - 0.25f) / 0.4f);
            float a = t < 0.8f ? 1f : 1f - (t - 0.8f) / 0.6f;
            paint.setColor(withAlpha(b.color, 0.25f * a));
            c.drawCircle(b.x, b.y, b.size * s * 1.5f, paint);
            drawStar(c, b.x, b.y, b.size * s, b.rot, withAlpha(b.color, a));
            drawStar(c, b.x, b.y, b.size * s * 0.45f, b.rot, withAlpha(0xFFFFFFFF, a * 0.8f));
        }
    }

    @Override
    protected void onDown(int id, float x, float y) {
        int color = COLORS[rnd.nextInt(COLORS.length)];
        for (int k = 0; k < 22; k++) {
            double ang = rnd.nextFloat() * Math.PI * 2;
            float sp = rand(150, 480) * dp;
            spawn(x, y, (float) Math.cos(ang) * sp, (float) Math.sin(ang) * sp - 120 * dp,
                    rand(7, 16) * dp, COLORS[rnd.nextInt(COLORS.length)], rand(0.9f, 1.7f));
        }
        Big b = new Big();
        b.x = x; b.y = y; b.size = rand(55, 80) * dp; b.color = color; b.rot = rand(-20, 20);
        bigs.add(b);
        if (bigs.size() > 12) bigs.remove(0);
        Sfx.play(Sfx.CHIME, Sfx.note(rnd, 0.75f), 0.8f, 40);
        lastPos.put(id, new float[]{x, y});
    }

    @Override
    protected void onMove(int id, float x, float y) {
        float[] l = lastPos.get(id);
        if (l == null) return;
        float dx = x - l[0], dy = y - l[1];
        if (dx * dx + dy * dy < (14 * dp) * (14 * dp)) return;
        l[0] = x;
        l[1] = y;
        for (int k = 0; k < 2; k++) {
            spawn(x + rand(-8, 8) * dp, y + rand(-8, 8) * dp, rand(-60, 60) * dp, rand(-90, 10) * dp,
                    rand(6, 13) * dp, COLORS[rnd.nextInt(COLORS.length)], rand(0.8f, 1.4f));
        }
        Sfx.play(Sfx.TWINKLE, Sfx.note(rnd, 0.6f), 0.35f, 170);
    }

    @Override
    protected void onUp(int id, float x, float y) {
        lastPos.remove(id);
    }
}
