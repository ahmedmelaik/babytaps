package com.babytaps.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.util.SparseArray;

/** Beach sand: fingers dig grooves into the sand, which slowly smooths itself out again. */
public class SandScene extends SceneView {
    private Bitmap base, drawing;
    private Canvas drawCanvas;
    private float scale = 1f;
    private final Rect dst = new Rect();
    private final Paint bmpPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint fadePaint = new Paint();
    private final Paint ridge = stroke(0xAAFFF4DA);
    private final Paint shadow = stroke(0x998A6534);
    private final Paint groove = stroke(0xD8C49D63);
    private final Paint grain = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float fadeAcc;

    private static class Stroke {
        Path path = new Path();
        float lx, ly, sx, sy;
        int segments;
    }

    private final SparseArray<Stroke> strokes = new SparseArray<Stroke>();

    private static final int MAXG = 300;
    private final float[] gx = new float[MAXG], gy = new float[MAXG], gvx = new float[MAXG], gvy = new float[MAXG], gl = new float[MAXG];
    private int gcount;

    public SandScene(Context c) {
        super(c);
        float d = getResources().getDisplayMetrics().density;
        ridge.setStrokeWidth(32 * d);
        shadow.setStrokeWidth(27 * d);
        groove.setStrokeWidth(21 * d);
        fadePaint.setAlpha(6);
    }

    private static Paint stroke(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        return p;
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        scale = Math.min(1f, 1280f / Math.max(w, h));
        int bw = Math.max(1, (int) (w * scale)), bh = Math.max(1, (int) (h * scale));
        int[] px = new int[bw * bh];
        for (int y = 0; y < bh; y++) {
            for (int x = 0; x < bw; x++) {
                float v = (float) (Math.sin(x * 0.012 + y * 0.005) * 7 + Math.sin(y * 0.017 - x * 0.004) * 5);
                int n = rnd.nextInt(24) - 12;
                int k = rnd.nextInt(60);
                if (k == 0) n -= 35; else if (k == 1) n += 25;
                int r = clampI((int) (234 + n + v)), g = clampI((int) (203 + n + v)), b = clampI((int) (146 + n * 0.8f + v));
                px[y * bw + x] = 0xFF000000 | (r << 16) | (g << 8) | b;
            }
        }
        base = Bitmap.createBitmap(px, bw, bh, Bitmap.Config.ARGB_8888);
        drawing = base.copy(Bitmap.Config.ARGB_8888, true);
        drawCanvas = new Canvas(drawing);
        dst.set(0, 0, w, h);
        decorate();
    }

    /** A few shells and a starfish pressed into the sand. */
    private void decorate() {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Path star = makeStar(5, 1f, 0.5f);
        p.setPathEffect(new android.graphics.CornerPathEffect(0.25f));
        float w = getWidth(), h = getHeight();
        for (int i = 0; i < 3; i++) {
            drawCanvas.save();
            drawCanvas.scale(scale, scale);
            drawCanvas.translate(rand(0.08f, 0.92f) * w, rand(0.1f, 0.9f) * h);
            drawCanvas.rotate(rand(0, 360));
            float s = rand(20, 32) * dp;
            drawCanvas.scale(s, s);
            p.setColor(i == 0 ? 0xFFFF8A65 : (i == 1 ? 0xFFF6B5C4 : 0xFFFFB74D));
            if (i == 1) {
                p.setPathEffect(null);
                drawCanvas.drawCircle(0, 0, 0.8f, p);
                p.setColor(0x66FFFFFF);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(0.08f);
                for (int k = -2; k <= 2; k++) drawCanvas.drawLine(0, 0.75f, k * 0.3f, -0.7f, p);
                p.setStyle(Paint.Style.FILL);
                p.setPathEffect(new android.graphics.CornerPathEffect(0.25f));
            } else {
                drawCanvas.drawPath(star, p);
            }
            drawCanvas.restore();
        }
        base = drawing.copy(Bitmap.Config.ARGB_8888, false);
    }

    private static int clampI(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }

    private void drawGroove(Canvas c, Path p) {
        float o = 2.5f * dp;
        c.save();
        c.translate(-o, -o);
        c.drawPath(p, ridge);
        c.restore();
        c.save();
        c.translate(o, o);
        c.drawPath(p, shadow);
        c.restore();
        c.drawPath(p, groove);
    }

    private void commit(Stroke s) {
        if (drawCanvas == null) return;
        drawCanvas.save();
        drawCanvas.scale(scale, scale);
        drawGroove(drawCanvas, s.path);
        drawCanvas.restore();
    }

    @Override
    protected void update(float dt) {
        fadeAcc += dt;
        if (fadeAcc > 0.12f && drawCanvas != null) {
            fadeAcc = 0;
            drawCanvas.drawBitmap(base, 0, 0, fadePaint);
        }
        for (int i = 0; i < gcount; i++) {
            gl[i] -= dt;
            if (gl[i] <= 0) {
                int l = --gcount;
                gx[i] = gx[l]; gy[i] = gy[l]; gvx[i] = gvx[l]; gvy[i] = gvy[l]; gl[i] = gl[l];
                i--;
                continue;
            }
            gvy[i] += 900 * dp * dt;
            gx[i] += gvx[i] * dt;
            gy[i] += gvy[i] * dt;
        }
    }

    @Override
    protected void render(Canvas c) {
        if (drawing == null) return;
        c.drawBitmap(drawing, null, dst, bmpPaint);
        for (int i = 0; i < strokes.size(); i++) drawGroove(c, strokes.valueAt(i).path);
        for (int i = 0; i < gcount; i++) {
            grain.setColor(withAlpha(0xFF9C7440, Math.min(1f, gl[i] * 2)));
            c.drawCircle(gx[i], gy[i], 2.2f * dp, grain);
        }
    }

    private void spray(float x, float y, int n) {
        for (int k = 0; k < n && gcount < MAXG; k++) {
            int i = gcount++;
            gx[i] = x + rand(-10, 10) * dp;
            gy[i] = y + rand(-10, 10) * dp;
            gvx[i] = rand(-140, 140) * dp;
            gvy[i] = rand(-260, -60) * dp;
            gl[i] = rand(0.3f, 0.6f);
        }
    }

    @Override
    protected void onDown(int id, float x, float y) {
        Stroke s = new Stroke();
        s.path.moveTo(x, y);
        s.path.lineTo(x + 0.5f, y);
        s.lx = s.sx = x;
        s.ly = s.sy = y;
        strokes.put(id, s);
        spray(x, y, 10);
        Sfx.play(Sfx.SAND, 1f, 0.7f, 80);
    }

    @Override
    protected void onMove(int id, float x, float y) {
        Stroke s = strokes.get(id);
        if (s == null) return;
        float dx = x - s.lx, dy = y - s.ly;
        if (dx * dx + dy * dy < (4 * dp) * (4 * dp)) return;
        float mx = (x + s.lx) / 2, my = (y + s.ly) / 2;
        s.path.quadTo(s.lx, s.ly, mx, my);
        s.lx = x;
        s.ly = y;
        s.segments++;
        if (rnd.nextInt(3) == 0) spray(x, y, 1);
        Sfx.play(Sfx.SAND, rand(0.8f, 1.3f), 0.45f, 170);
        if (s.segments > 80) {
            // keep live paths short: bake into the sand and continue
            commit(s);
            Stroke n = new Stroke();
            n.path.moveTo(mx, my);
            n.path.lineTo(x, y);
            n.lx = x;
            n.ly = y;
            strokes.put(id, n);
        }
    }

    @Override
    protected void onUp(int id, float x, float y) {
        Stroke s = strokes.get(id);
        if (s == null) return;
        s.path.lineTo(x, y);
        commit(s);
        strokes.remove(id);
    }
}
