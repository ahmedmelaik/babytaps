package com.babytaps.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;

import java.io.File;
import java.util.ArrayList;

/** Family photos float around like cards; touching one brings it big to the middle. */
public class PhotosScene extends SceneView {
    private static class Card {
        Bitmap bmp;
        float x, y, vx, vy, rot, vr;
        float zoom; // 0 = floating, 1 = big in the middle
        boolean focused;
    }

    private static class Heart {
        float x, y, vx, vy, life, size;
        int color;
    }

    private static final int[] HEARTS = {0xFFFF6B8A, 0xFFFFC234, 0xFF74C0FC, 0xFFB197FC, 0xFF69DB7C};

    private final ArrayList<Card> cards = new ArrayList<Card>();
    private final ArrayList<Heart> hearts = new ArrayList<Heart>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bg = new Paint();
    private final RectF rect = new RectF();
    private final Path heart = new Path();
    private float base;

    public PhotosScene(Context c) {
        super(c);
        text.setTextAlign(Paint.Align.CENTER);
        text.setFakeBoldText(true);
        heart.moveTo(0, 0.9f);
        heart.cubicTo(-1.5f, -0.1f, -0.9f, -1.2f, 0, -0.45f);
        heart.cubicTo(0.9f, -1.2f, 1.5f, -0.1f, 0, 0.9f);
        heart.close();
        File[] files = PhotoStore.list(c);
        for (File f : files) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = files.length > 6 ? 2 : 1;
            Bitmap b = BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            if (b == null) continue;
            Card k = new Card();
            k.bmp = b;
            cards.add(k);
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        bg.setShader(new LinearGradient(0, 0, w, h, 0xFFFFF0F6, 0xFFE7F5FF, Shader.TileMode.CLAMP));
        base = Math.min(w, h) * (cards.size() > 4 ? 0.28f : 0.36f);
        for (Card k : cards) {
            if (k.x == 0) {
                k.x = rand(base * 0.6f, w - base * 0.6f);
                k.y = rand(base * 0.6f, h - base * 0.6f);
                float a = rand(0, 6.28f);
                k.vx = (float) Math.cos(a) * 30 * dp;
                k.vy = (float) Math.sin(a) * 30 * dp;
                k.rot = rand(-12, 12);
                k.vr = rand(-4, 4);
            }
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        for (Card k : cards) k.bmp.recycle();
        cards.clear();
    }

    private float cardW(Card k, float s) {
        float ar = k.bmp.getWidth() / (float) k.bmp.getHeight();
        return ar >= 1 ? s : s * ar;
    }

    private float cardH(Card k, float s) {
        float ar = k.bmp.getWidth() / (float) k.bmp.getHeight();
        return ar >= 1 ? s / ar : s;
    }

    @Override
    protected void update(float dt) {
        int w = getWidth(), h = getHeight();
        for (Card k : cards) {
            k.zoom += ((k.focused ? 1f : 0f) - k.zoom) * Math.min(1f, dt * 7);
            if (k.focused) continue;
            k.x += k.vx * dt;
            k.y += k.vy * dt;
            k.rot += k.vr * dt;
            float hw = cardW(k, base) / 2, hh = cardH(k, base) / 2;
            if (k.x < hw) { k.x = hw; k.vx = Math.abs(k.vx); }
            if (k.x > w - hw) { k.x = w - hw; k.vx = -Math.abs(k.vx); }
            if (k.y < hh) { k.y = hh; k.vy = Math.abs(k.vy); }
            if (k.y > h - hh) { k.y = h - hh; k.vy = -Math.abs(k.vy); }
            if (Math.abs(k.rot) > 14) k.vr = -Math.signum(k.rot) * Math.abs(k.vr);
        }
        for (int i = hearts.size() - 1; i >= 0; i--) {
            Heart t = hearts.get(i);
            t.life -= dt;
            t.vy -= 60 * dp * dt;
            t.x += t.vx * dt;
            t.y += t.vy * dt;
            if (t.life <= 0) hearts.remove(i);
        }
    }

    @Override
    protected void render(Canvas c) {
        int w = getWidth(), h = getHeight();
        c.drawRect(0, 0, w, h, bg);
        if (cards.isEmpty()) {
            text.setColor(0xFF5C5F8A);
            text.setTextSize(80 * dp);
            c.drawText("📷", w / 2f, h / 2f - 20 * dp, text);
            text.setTextSize(20 * dp);
            c.drawText(L.t("ضيف صور العيلة من قائمة الأهل", "Add family photos from the parent menu"), w / 2f, h / 2f + 40 * dp, text);
            return;
        }
        Card front = null;
        for (Card k : cards) {
            if (k.zoom > 0.01f && (front == null || k.zoom > front.zoom)) front = k;
        }
        for (Card k : cards) if (k != front) drawCard(c, k);
        if (front != null) {
            paint.setColor(withAlpha(0xFF000000, 0.35f * front.zoom));
            c.drawRect(0, 0, w, h, paint);
            drawCard(c, front);
        }
        for (Heart t : hearts) {
            paint.setColor(withAlpha(t.color, Math.min(1f, t.life)));
            c.save();
            c.translate(t.x, t.y);
            c.scale(t.size, t.size);
            c.drawPath(heart, paint);
            c.restore();
        }
    }

    private void drawCard(Canvas c, Card k) {
        int w = getWidth(), h = getHeight();
        float z = k.zoom;
        float s = base + (Math.min(w, h) * 0.85f - base) * z;
        float cx = k.x + (w / 2f - k.x) * z, cy = k.y + (h / 2f - k.y) * z;
        float pw = cardW(k, s), ph = cardH(k, s);
        float frame = 8 * dp;
        c.save();
        c.translate(cx, cy);
        c.rotate(k.rot * (1 - z));
        paint.setColor(0x33000000);
        rect.set(-pw / 2 - frame + 4 * dp, -ph / 2 - frame + 6 * dp, pw / 2 + frame + 4 * dp, ph / 2 + frame + 6 * dp);
        c.drawRoundRect(rect, 10 * dp, 10 * dp, paint);
        paint.setColor(0xFFFFFFFF);
        rect.set(-pw / 2 - frame, -ph / 2 - frame, pw / 2 + frame, ph / 2 + frame);
        c.drawRoundRect(rect, 10 * dp, 10 * dp, paint);
        rect.set(-pw / 2, -ph / 2, pw / 2, ph / 2);
        c.drawBitmap(k.bmp, null, rect, paint);
        c.restore();
    }

    private void burst(float x, float y) {
        for (int i = 0; i < 10; i++) {
            Heart t = new Heart();
            double a = rnd.nextFloat() * Math.PI * 2;
            float sp = rand(100, 300) * dp;
            t.x = x;
            t.y = y;
            t.vx = (float) Math.cos(a) * sp;
            t.vy = (float) Math.sin(a) * sp - 100 * dp;
            t.life = rand(1f, 1.6f);
            t.size = rand(10, 18) * dp;
            t.color = HEARTS[rnd.nextInt(HEARTS.length)];
            hearts.add(t);
        }
    }

    @Override
    protected void onDown(int id, float x, float y) {
        for (Card k : cards) {
            if (k.focused) {
                k.focused = false;
                Sfx.play(Sfx.BLOOP, 0.8f, 0.5f, 60);
                return;
            }
        }
        for (int i = cards.size() - 1; i >= 0; i--) {
            Card k = cards.get(i);
            float hw = cardW(k, base) / 2 + 10 * dp, hh = cardH(k, base) / 2 + 10 * dp;
            if (Math.abs(x - k.x) < hw && Math.abs(y - k.y) < hh) {
                k.focused = true;
                cards.remove(i);
                cards.add(k);
                burst(x, y);
                Sfx.play(Sfx.CHIME, Sfx.note(rnd, 0.75f), 0.7f, 60);
                Voice.play();
                return;
            }
        }
        burst(x, y);
        Sfx.play(Sfx.TWINKLE, Sfx.note(rnd, 0.8f), 0.5f, 80);
    }
}
