package com.babytaps.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.SparseIntArray;

import java.util.ArrayList;

/** A rainbow xylophone: every bar plays a note, sliding a finger across plays a little tune. */
public class XyloScene extends SceneView {
    private static final int[] COLORS = {0xFFFF5A5F, 0xFFFF922B, 0xFFFFD43B, 0xFF51CF66, 0xFF22B8CF, 0xFF4C6EF5, 0xFF9775FA, 0xFFF06595};
    private static final float[] RATES = {1f, 1.125f, 1.25f, 1.3333f, 1.5f, 1.6667f, 1.875f, 2f};
    private static final String[] NOTES = {"♪", "♫", "♩", "♬"};

    private final RectF[] bars = new RectF[8];
    private final float[] wobble = new float[8];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bg = new Paint();
    private final RectF tmp = new RectF();
    private final SparseIntArray lastBar = new SparseIntArray();
    private boolean vertical;

    private static class Note {
        float x, y, vx, life, rot;
        int color;
        String s;
    }

    private final ArrayList<Note> notes = new ArrayList<Note>();

    public XyloScene(Context c) {
        super(c);
        text.setTextAlign(Paint.Align.CENTER);
        text.setFakeBoldText(true);
        for (int i = 0; i < 8; i++) bars[i] = new RectF();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        bg.setShader(new LinearGradient(0, 0, 0, h, 0xFFFFF0D6, 0xFFF5D7A8, Shader.TileMode.CLAMP));
        vertical = h > w * 1.1f; // portrait phones: bars stacked top to bottom
        float pad = Math.min(w, h) * 0.06f;
        for (int i = 0; i < 8; i++) {
            float k = 1f - i * 0.06f; // bars get shorter as the note gets higher
            if (!vertical) {
                float slot = (w - pad * 2) / 8f;
                float bw = slot * 0.8f;
                float x = pad + slot * i + (slot - bw) / 2;
                float bh = (h - pad * 2) * k;
                bars[i].set(x, (h - bh) / 2, x + bw, (h + bh) / 2);
            } else {
                float slot = (h - pad * 2) / 8f;
                float bh = slot * 0.8f;
                float y = pad + slot * i + (slot - bh) / 2;
                float bw = (w - pad * 2) * k;
                bars[i].set((w - bw) / 2, y, (w + bw) / 2, y + bh);
            }
        }
    }

    @Override
    protected void update(float dt) {
        for (int i = 0; i < 8; i++) wobble[i] = Math.max(0, wobble[i] - dt * 2.2f);
        for (int i = notes.size() - 1; i >= 0; i--) {
            Note n = notes.get(i);
            n.life -= dt;
            n.y -= 120 * dp * dt;
            n.x += (n.vx + (float) Math.sin(n.life * 5) * 30 * dp) * dt;
            if (n.life <= 0) notes.remove(i);
        }
    }

    @Override
    protected void render(Canvas c) {
        c.drawRect(0, 0, getWidth(), getHeight(), bg);
        // two wooden rails under the bars
        paint.setColor(0xFFB07A45);
        float rw = 10 * dp;
        if (!vertical) {
            float top = bars[0].top + bars[0].height() * 0.18f, bot = bars[0].bottom - bars[0].height() * 0.18f;
            float top2 = bars[7].top + bars[7].height() * 0.18f, bot2 = bars[7].bottom - bars[7].height() * 0.18f;
            drawRail(c, bars[0].left, top, bars[7].right, top2, rw);
            drawRail(c, bars[0].left, bot, bars[7].right, bot2, rw);
        } else {
            float l = bars[0].left + bars[0].width() * 0.18f, r = bars[0].right - bars[0].width() * 0.18f;
            float l2 = bars[7].left + bars[7].width() * 0.18f, r2 = bars[7].right - bars[7].width() * 0.18f;
            drawRail(c, l, bars[0].top, l2, bars[7].bottom, rw);
            drawRail(c, r, bars[0].top, r2, bars[7].bottom, rw);
        }
        for (int i = 0; i < 8; i++) {
            RectF b = bars[i];
            float wv = wobble[i] * (float) Math.sin(wobble[i] * 30) * 0.05f;
            c.save();
            c.scale(1 + wv, 1 - wv, b.centerX(), b.centerY());
            float r = Math.min(b.width(), b.height()) * 0.25f;
            paint.setColor(0x33000000);
            tmp.set(b.left + 3 * dp, b.top + 5 * dp, b.right + 3 * dp, b.bottom + 5 * dp);
            c.drawRoundRect(tmp, r, r, paint);
            paint.setColor(wobble[i] > 0.5f ? lighten(COLORS[i]) : COLORS[i]);
            c.drawRoundRect(b, r, r, paint);
            paint.setColor(0x44FFFFFF);
            if (!vertical) tmp.set(b.left + b.width() * 0.15f, b.top + r * 0.4f, b.left + b.width() * 0.4f, b.bottom - r * 0.4f);
            else tmp.set(b.left + r * 0.4f, b.top + b.height() * 0.15f, b.right - r * 0.4f, b.top + b.height() * 0.4f);
            c.drawRoundRect(tmp, r * 0.5f, r * 0.5f, paint);
            // pegs
            paint.setColor(0xFFDEE2E6);
            float pr = Math.min(b.width(), b.height()) * 0.09f;
            if (!vertical) {
                c.drawCircle(b.centerX(), b.top + b.height() * 0.18f, pr, paint);
                c.drawCircle(b.centerX(), b.bottom - b.height() * 0.18f, pr, paint);
            } else {
                c.drawCircle(b.left + b.width() * 0.18f, b.centerY(), pr, paint);
                c.drawCircle(b.right - b.width() * 0.18f, b.centerY(), pr, paint);
            }
            c.restore();
        }
        for (Note n : notes) {
            text.setColor(withAlpha(n.color, Math.min(1f, n.life)));
            text.setTextSize(44 * dp);
            c.save();
            c.rotate(n.rot, n.x, n.y);
            c.drawText(n.s, n.x, n.y, text);
            c.restore();
        }
    }

    private void drawRail(Canvas c, float x0, float y0, float x1, float y1, float w) {
        paint.setStrokeWidth(w);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(0xFFB07A45);
        c.drawLine(x0, y0, x1, y1, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private static int lighten(int c) {
        int r = Math.min(255, ((c >> 16) & 0xFF) + 50), g = Math.min(255, ((c >> 8) & 0xFF) + 50), b = Math.min(255, (c & 0xFF) + 50);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private int barAt(float x, float y) {
        for (int i = 0; i < 8; i++) {
            RectF b = bars[i];
            float m = 8 * dp;
            if (x >= b.left - m && x <= b.right + m && y >= b.top - m && y <= b.bottom + m) return i;
        }
        return -1;
    }

    private void strike(int i, float x, float y) {
        wobble[i] = 1f;
        Sfx.play(Sfx.XYLO, RATES[i], 0.9f, 0);
        Note n = new Note();
        n.x = x;
        n.y = y;
        n.vx = rand(-40, 40) * dp;
        n.life = 1.6f;
        n.rot = rand(-20, 20);
        n.color = COLORS[i];
        n.s = NOTES[rnd.nextInt(NOTES.length)];
        notes.add(n);
        if (notes.size() > 40) notes.remove(0);
    }

    @Override
    protected void onDown(int id, float x, float y) {
        int i = barAt(x, y);
        lastBar.put(id, i);
        if (i >= 0) strike(i, x, y);
    }

    @Override
    protected void onMove(int id, float x, float y) {
        int i = barAt(x, y);
        if (i != lastBar.get(id, -1)) {
            lastBar.put(id, i);
            if (i >= 0) strike(i, x, y);
        }
    }

    @Override
    protected void onUp(int id, float x, float y) {
        lastBar.delete(id);
    }
}
