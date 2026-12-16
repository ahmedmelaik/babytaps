package com.babytaps.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.SparseArray;

/** Finger painting with glowing rainbow light that slowly fades away. */
public class PaintScene extends SceneView {
    private static final int MAX = 1200;
    private static final float LIFE = 7f;
    private final float[] x0 = new float[MAX], y0 = new float[MAX], x1 = new float[MAX], y1 = new float[MAX], age = new float[MAX];
    private final int[] col = new int[MAX];
    private int head, count;

    private static final int MAXS = 200;
    private final float[] sx = new float[MAXS], sy = new float[MAXS], sl = new float[MAXS];
    private int scount;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] hsv = {0, 0.85f, 1f};
    private float hue;
    private final SparseArray<float[]> last = new SparseArray<float[]>();

    public PaintScene(Context c) {
        super(c);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStyle(Paint.Style.STROKE);
    }

    private void addSeg(float ax, float ay, float bx, float by) {
        hue = (hue + 4) % 360;
        hsv[0] = hue;
        int i = (head + count) % MAX;
        if (count == MAX) head = (head + 1) % MAX; else count++;
        x0[i] = ax; y0[i] = ay; x1[i] = bx; y1[i] = by; age[i] = 0;
        col[i] = Color.HSVToColor(hsv);
    }

    @Override
    protected void update(float dt) {
        for (int k = 0; k < count; k++) age[(head + k) % MAX] += dt;
        while (count > 0 && age[head] > LIFE) {
            head = (head + 1) % MAX;
            count--;
        }
        for (int i = 0; i < scount; i++) {
            sl[i] -= dt;
            if (sl[i] <= 0) {
                int l = --scount;
                sx[i] = sx[l]; sy[i] = sy[l]; sl[i] = sl[l];
                i--;
            }
        }
    }

    @Override
    protected void render(Canvas c) {
        c.drawColor(0xFF0E0B26);
        float[] widths = {48 * dp, 24 * dp, 8 * dp};
        float[] alphas = {0.18f, 1f, 0.7f};
        for (int pass = 0; pass < 3; pass++) {
            paint.setStrokeWidth(widths[pass]);
            for (int k = 0; k < count; k++) {
                int i = (head + k) % MAX;
                float fade = age[i] < LIFE - 2 ? 1f : (LIFE - age[i]) / 2f;
                int color = pass == 2 ? 0xFFFFFFFF : col[i];
                paint.setColor(withAlpha(color, alphas[pass] * fade));
                c.drawLine(x0[i], y0[i], x1[i], y1[i], paint);
            }
        }
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < scount; i++) {
            paint.setColor(withAlpha(0xFFFFFFFF, sl[i] / 0.8f));
            c.drawCircle(sx[i], sy[i], 2.5f * dp, paint);
        }
        paint.setStyle(Paint.Style.STROKE);
    }

    private void sparkle(float x, float y) {
        if (scount >= MAXS) return;
        sx[scount] = x + rand(-30, 30) * dp;
        sy[scount] = y + rand(-30, 30) * dp;
        sl[scount] = 0.8f;
        scount++;
    }

    @Override
    protected void onDown(int id, float x, float y) {
        last.put(id, new float[]{x, y});
        addSeg(x, y, x + 0.5f, y);
        for (int k = 0; k < 6; k++) sparkle(x, y);
        Sfx.play(Sfx.CHIME, Sfx.note(rnd, 0.75f), 0.5f, 80);
    }

    @Override
    protected void onMove(int id, float x, float y) {
        float[] l = last.get(id);
        if (l == null) return;
        float dx = x - l[0], dy = y - l[1];
        if (dx * dx + dy * dy < (5 * dp) * (5 * dp)) return;
        addSeg(l[0], l[1], x, y);
        l[0] = x;
        l[1] = y;
        if (rnd.nextInt(3) == 0) sparkle(x, y);
        Sfx.play(Sfx.TWINKLE, 0.5f + (hue / 360f) * 1.2f, 0.25f, 150);
    }

    @Override
    protected void onUp(int id, float x, float y) {
        last.remove(id);
    }
}
