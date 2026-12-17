package com.babytaps.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

import java.util.ArrayList;

/** Six big friendly drums. Each one has its own sound, squashes when hit and sends out a ring. */
public class DrumsScene extends SceneView {
    private static final float[] RATES = {0.6f, 0.8f, 1.0f, 1.25f, 1.6f, 1.0f};
    private final float[] squash = new float[6];
    private final float[] cx = new float[6], cy = new float[6];
    private float rad;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();

    private static class Ring {
        float x, y, life;
        int color;
    }

    private final ArrayList<Ring> rings = new ArrayList<Ring>();

    public DrumsScene(Context c) {
        super(c);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        boolean wide = w > h;
        int cols = wide ? 3 : 2, rows = wide ? 2 : 3;
        float cw = w / (float) cols, ch = h / (float) rows;
        rad = Math.min(cw, ch) * 0.36f;
        for (int i = 0; i < 6; i++) {
            cx[i] = cw * (i % cols + 0.5f);
            cy[i] = ch * (i / cols + 0.5f);
        }
    }

    @Override
    protected void update(float dt) {
        for (int i = 0; i < 6; i++) squash[i] = Math.max(0, squash[i] - dt * 4);
        for (int i = rings.size() - 1; i >= 0; i--) {
            Ring g = rings.get(i);
            g.life -= dt * 1.4f;
            if (g.life <= 0) rings.remove(i);
        }
    }

    @Override
    protected void render(Canvas c) {
        c.drawColor(0xFF2B2250);
        paint.setStyle(Paint.Style.STROKE);
        for (Ring g : rings) {
            paint.setStrokeWidth(8 * dp * g.life);
            paint.setColor(withAlpha(g.color, g.life * 0.7f));
            c.drawCircle(g.x, g.y, rad * (1.1f + (1 - g.life) * 0.9f), paint);
        }
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 6; i++) {
            int col = ShapeArt.COLORS[i];
            float sq = (float) Math.sin(squash[i] * Math.PI) * 0.12f;
            float rx = rad * (1 + sq), ry = rad * 0.55f * (1 - sq);
            float x = cx[i], y = cy[i] - rad * 0.2f;
            float body = rad * 0.7f;
            // drum body
            paint.setColor(darker(col));
            r.set(x - rx, y, x + rx, y + body);
            c.drawRect(r, paint);
            r.set(x - rx, y + body - ry, x + rx, y + body + ry);
            c.drawOval(r, paint);
            paint.setColor(0x55FFFFFF);
            for (int k = 0; k < 5; k++) {
                float zx = x - rx + rx * 2 * (k + 0.5f) / 5f;
                c.drawRect(zx - 2 * dp, y + ry * 0.4f, zx + 2 * dp, y + body + ry * 0.6f, paint);
            }
            // drum skin
            paint.setColor(col);
            r.set(x - rx, y - ry, x + rx, y + ry);
            c.drawOval(r, paint);
            paint.setColor(0xFFFFF8E7);
            r.set(x - rx * 0.88f, y - ry * 0.82f, x + rx * 0.88f, y + ry * 0.82f);
            c.drawOval(r, paint);
            // face on the skin
            paint.setColor(0xFF1D1D35);
            boolean hit = squash[i] > 0;
            if (hit) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(3 * dp);
                paint.setStrokeCap(Paint.Cap.ROUND);
                c.drawLine(x - rx * 0.35f, y - ry * 0.15f, x - rx * 0.18f, y - ry * 0.15f, paint);
                c.drawLine(x + rx * 0.18f, y - ry * 0.15f, x + rx * 0.35f, y - ry * 0.15f, paint);
                paint.setStyle(Paint.Style.FILL);
                r.set(x - rx * 0.12f, y + ry * 0.05f, x + rx * 0.12f, y + ry * 0.5f);
                c.drawOval(r, paint);
            } else {
                c.drawCircle(x - rx * 0.27f, y - ry * 0.15f, rad * 0.06f, paint);
                c.drawCircle(x + rx * 0.27f, y - ry * 0.15f, rad * 0.06f, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(3 * dp);
                r.set(x - rx * 0.2f, y - ry * 0.1f, x + rx * 0.2f, y + ry * 0.45f);
                c.drawArc(r, 20, 140, false, paint);
                paint.setStyle(Paint.Style.FILL);
            }
        }
    }

    private static int darker(int c) {
        int r = (int) (((c >> 16) & 0xFF) * 0.75f), g = (int) (((c >> 8) & 0xFF) * 0.75f), b = (int) ((c & 0xFF) * 0.75f);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    @Override
    protected void onDown(int id, float x, float y) {
        int best = 0;
        float bd = Float.MAX_VALUE;
        for (int i = 0; i < 6; i++) {
            float dx = x - cx[i], dy = y - cy[i];
            float d = dx * dx + dy * dy;
            if (d < bd) {
                bd = d;
                best = i;
            }
        }
        squash[best] = 1f;
        Ring g = new Ring();
        g.x = cx[best];
        g.y = cy[best] - rad * 0.2f;
        g.life = 1f;
        g.color = ShapeArt.COLORS[best];
        rings.add(g);
        if (best == 5) Sfx.play(Sfx.SHAKER, 1f, 0.9f, 40);
        else Sfx.play(Sfx.DRUM, RATES[best], 1f, 40);
    }
}
