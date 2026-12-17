package com.babytaps.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;

/** Shown when play time is over: a calm, dim night scene that ignores touches. */
public class SleepScene extends SceneView {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bg = new Paint();
    private final float[] sx = new float[60], sy = new float[60], sp = new float[60];

    public SleepScene(Context c) {
        super(c);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setFakeBoldText(true);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        bg.setShader(new LinearGradient(0, 0, 0, h, 0xFF060818, 0xFF141B3D, Shader.TileMode.CLAMP));
        for (int i = 0; i < sx.length; i++) {
            sx[i] = rand(0, w);
            sy[i] = rand(0, h);
            sp[i] = rand(0, 6.28f);
        }
    }

    @Override
    protected void update(float dt) {
    }

    @Override
    protected void render(Canvas c) {
        int w = getWidth(), h = getHeight();
        c.drawRect(0, 0, w, h, bg);
        for (int i = 0; i < sx.length; i++) {
            paint.setColor(withAlpha(0xFFFFFFFF, 0.25f + 0.2f * (float) Math.sin(time * 0.8f + sp[i])));
            c.drawCircle(sx[i], sy[i], 1.5f * dp, paint);
        }
        float cx = w / 2f, cy = h / 2f - 20 * dp, r = Math.min(w, h) * 0.16f;
        paint.setColor(0x22FFF3BF);
        c.drawCircle(cx, cy, r * 1.5f, paint);
        paint.setColor(0xFFFFF3BF);
        c.drawCircle(cx, cy, r, paint);
        paint.setColor(0xFF0B1030);
        c.drawCircle(cx + r * 0.45f, cy - r * 0.25f, r * 0.9f, paint);
        // floating Z's
        for (int k = 0; k < 3; k++) {
            float t = (time * 0.4f + k / 3f) % 1f;
            paint.setColor(withAlpha(0xFFB197FC, t < 0.8f ? 1f : (1 - t) / 0.2f));
            paint.setTextSize((18 + 22 * t) * dp);
            c.drawText("z", cx + r * 0.6f + t * r, cy - r * 0.6f - t * r * 1.2f, paint);
        }
        paint.setColor(0x88FFFFFF);
        paint.setTextSize(22 * dp);
        c.drawText(L.t("تصبح على خير 🌙", "Good night 🌙"), cx, cy + r * 1.9f, paint);
    }
}
