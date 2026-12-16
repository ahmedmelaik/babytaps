package com.babytaps.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.SparseIntArray;

import java.util.ArrayList;

/** A big friendly piano. Keys go down and play; hearts and notes float up from them. */
public class PianoScene extends SceneView {
    // semitone offsets from C for the 8 white keys and the 5 black keys
    private static final int[] WHITE_SEMI = {0, 2, 4, 5, 7, 9, 11, 12};
    private static final int[] BLACK_SEMI = {1, 3, 6, 8, 10};
    private static final float[] BLACK_POS = {1, 2, 4, 5, 6}; // sits on the line before white key n
    private static final int[] COLORS = {0xFFFF5A5F, 0xFFFF922B, 0xFFFFD43B, 0xFF51CF66, 0xFF22B8CF, 0xFF4C6EF5, 0xFF9775FA, 0xFFF06595};

    private final RectF[] white = new RectF[8], black = new RectF[5];
    private final float[] whiteDown = new float[8], blackDown = new float[5];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tmp = new RectF();
    private final Path heart = new Path();
    private final SparseIntArray lastKey = new SparseIntArray();
    private float vw, vh;

    private static class Floater {
        float x, y, vx, life, size, rot;
        int color;
        boolean isHeart;
    }

    private final ArrayList<Floater> floats = new ArrayList<Floater>();

    public PianoScene(Context c) {
        super(c);
        for (int i = 0; i < 8; i++) white[i] = new RectF();
        for (int i = 0; i < 5; i++) black[i] = new RectF();
        heart.moveTo(0, 0.9f);
        heart.cubicTo(-1.5f, -0.1f, -0.9f, -1.2f, 0, -0.45f);
        heart.cubicTo(0.9f, -1.2f, 1.5f, -0.1f, 0, 0.9f);
        heart.close();
        text.setTextAlign(Paint.Align.CENTER);
        text.setFakeBoldText(true);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        vw = w;
        vh = h;
        float pad = vh * 0.05f;
        float kw = (vw - pad * 2) / 8f;
        float top = vh * 0.32f, bottom = vh - pad;
        for (int i = 0; i < 8; i++) white[i].set(pad + kw * i + 2 * dp, top, pad + kw * (i + 1) - 2 * dp, bottom);
        float bw = kw * 0.6f, bb = top + (bottom - top) * 0.58f;
        for (int i = 0; i < 5; i++) {
            float cx = pad + kw * BLACK_POS[i];
            black[i].set(cx - bw / 2, top, cx + bw / 2, bb);
        }
    }

    @Override
    protected void update(float dt) {
        for (int i = 0; i < 8; i++) whiteDown[i] = Math.max(0, whiteDown[i] - dt * 3);
        for (int i = 0; i < 5; i++) blackDown[i] = Math.max(0, blackDown[i] - dt * 3);
        for (int i = floats.size() - 1; i >= 0; i--) {
            Floater f = floats.get(i);
            f.life -= dt;
            f.y -= 110 * dp * dt;
            f.x += (f.vx + (float) Math.sin(f.life * 4) * 25 * dp) * dt;
            if (f.life <= 0) floats.remove(i);
        }
    }

    @Override
    protected void render(Canvas c) {
        c.drawColor(0xFFFFF4E6);
        // piano body
        float pad = vh * 0.05f;
        paint.setColor(0xFFE03131);
        tmp.set(pad * 0.5f, vh * 0.2f, vw - pad * 0.5f, vh - pad * 0.4f);
        c.drawRoundRect(tmp, 24 * dp, 24 * dp, paint);
        paint.setColor(0xFFC92A2A);
        tmp.set(pad * 0.5f, vh * 0.2f, vw - pad * 0.5f, vh * 0.3f);
        c.drawRoundRect(tmp, 24 * dp, 24 * dp, paint);
        // little lights on the piano that blink with the keys
        for (int i = 0; i < 8; i++) {
            float lx = white[i].centerX(), ly = vh * 0.25f;
            paint.setColor(whiteDown[i] > 0 ? COLORS[i] : 0x55FFFFFF);
            c.drawCircle(lx, ly, (6 + whiteDown[i] * 6) * dp, paint);
        }
        for (int i = 0; i < 8; i++) {
            RectF k = white[i];
            float down = whiteDown[i] * 6 * dp;
            tmp.set(k.left, k.top + down, k.right, k.bottom + down * 0.3f);
            paint.setColor(0x33000000);
            c.drawRoundRect(k.left + 2 * dp, k.top + 6 * dp, k.right + 2 * dp, k.bottom + 4 * dp, 10 * dp, 10 * dp, paint);
            paint.setColor(whiteDown[i] > 0.3f ? blend(0xFFFFFFFF, COLORS[i], 0.35f) : 0xFFFFFFFF);
            c.drawRoundRect(tmp, 10 * dp, 10 * dp, paint);
            paint.setColor(COLORS[i]);
            tmp.set(k.left + 6 * dp, k.bottom - 34 * dp + down * 0.3f, k.right - 6 * dp, k.bottom - 10 * dp + down * 0.3f);
            c.drawRoundRect(tmp, 8 * dp, 8 * dp, paint);
        }
        for (int i = 0; i < 5; i++) {
            RectF k = black[i];
            float down = blackDown[i] * 5 * dp;
            paint.setColor(blackDown[i] > 0.3f ? 0xFF495057 : 0xFF212529);
            tmp.set(k.left, k.top + down, k.right, k.bottom + down);
            c.drawRoundRect(tmp, 8 * dp, 8 * dp, paint);
            paint.setColor(0x33FFFFFF);
            tmp.set(k.left + 4 * dp, k.top + down + 4 * dp, k.left + 10 * dp, k.bottom + down - 10 * dp);
            c.drawRoundRect(tmp, 3 * dp, 3 * dp, paint);
        }
        for (Floater f : floats) {
            float a = Math.min(1f, f.life);
            if (f.isHeart) {
                paint.setColor(withAlpha(f.color, a));
                c.save();
                c.translate(f.x, f.y);
                c.rotate(f.rot);
                c.scale(f.size, f.size);
                c.drawPath(heart, paint);
                c.restore();
            } else {
                text.setColor(withAlpha(f.color, a));
                text.setTextSize(f.size * 2.4f);
                c.drawText("♪", f.x, f.y, text);
            }
        }
    }

    private static int blend(int a, int b, float t) {
        int r = (int) (((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
        int g = (int) (((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
        int bl = (int) ((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /** Key under a layout point: 0..7 white, 8..12 black, -1 none. Black keys sit on top. */
    private int keyAt(float x, float y) {
        for (int i = 0; i < 5; i++) if (black[i].contains(x, y)) return 8 + i;
        for (int i = 0; i < 8; i++) {
            RectF k = white[i];
            if (x >= k.left - 2 * dp && x <= k.right + 2 * dp && y >= k.top - 20 * dp && y <= k.bottom + 10 * dp) return i;
        }
        return -1;
    }

    private void press(int key, float x, float y) {
        int semi;
        int color;
        if (key < 8) {
            semi = WHITE_SEMI[key];
            whiteDown[key] = 1f;
            color = COLORS[key];
        } else {
            semi = BLACK_SEMI[key - 8];
            blackDown[key - 8] = 1f;
            color = COLORS[(key - 8) * 2 % 8];
        }
        Sfx.play(Sfx.PIANO, (float) Math.pow(2, semi / 12.0), 0.9f, 0);
        Floater f = new Floater();
        f.x = x;
        f.y = Math.min(y, vh * 0.3f);
        f.vx = rand(-30, 30) * dp;
        f.life = 1.8f;
        f.size = rand(14, 22) * dp;
        f.rot = rand(-20, 20);
        f.color = color;
        f.isHeart = rnd.nextBoolean();
        floats.add(f);
        if (floats.size() > 40) floats.remove(0);
    }

    @Override
    protected void onDown(int id, float x, float y) {
        float lx = x, ly = y;
        int k = keyAt(lx, ly);
        lastKey.put(id, k);
        if (k >= 0) press(k, lx, ly);
    }

    @Override
    protected void onMove(int id, float x, float y) {
        float lx = x, ly = y;
        int k = keyAt(lx, ly);
        if (k != lastKey.get(id, -1)) {
            lastKey.put(id, k);
            if (k >= 0) press(k, lx, ly);
        }
    }

    @Override
    protected void onUp(int id, float x, float y) {
        lastKey.delete(id);
    }
}
