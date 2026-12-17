package com.babytaps.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;

import java.util.ArrayList;

/** Night sky: every tap sends a little rocket up that bursts into soft, colourful sparks. */
public class FireworksScene extends SceneView {
    private static class Rocket {
        float x, y, tx, ty, hue;
    }

    private static class Spark {
        float x, y, vx, vy, life, max, hue;
        float px, py;
    }

    private final ArrayList<Rocket> rockets = new ArrayList<Rocket>();
    private final ArrayList<Spark> sparks = new ArrayList<Spark>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] hsv = {0, 0.7f, 1};
    private final float[][] stars = new float[70][3];
    private Shader sky;
    private Path hills;
    private float idle;

    public FireworksScene(Context c) {
        super(c);
        for (float[] s : stars) {
            s[0] = rnd.nextFloat();
            s[1] = rnd.nextFloat() * 0.75f;
            s[2] = rnd.nextFloat() * 6f;
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        sky = new LinearGradient(0, 0, 0, h, 0xFF0B0B2E, 0xFF2A1B5C, Shader.TileMode.CLAMP);
        hills = new Path();
        hills.moveTo(0, h);
        hills.lineTo(0, h * 0.9f);
        for (int i = 0; i <= 8; i++) {
            float x = w * i / 8f;
            hills.quadTo(x - w / 16f, h * (i % 2 == 0 ? 0.84f : 0.88f), x, h * 0.9f);
        }
        hills.lineTo(w, h);
        hills.close();
    }

    private void launch(float tx, float ty) {
        Rocket r = new Rocket();
        r.x = tx + rand(-40, 40) * dp;
        r.y = getHeight();
        r.tx = tx;
        r.ty = Math.min(ty, getHeight() * 0.8f);
        r.hue = rand(0, 360);
        rockets.add(r);
        Sfx.play(Sfx.WHOOSH, rand(0.9f, 1.2f), 0.5f, 120);
    }

    private void burst(Rocket r) {
        int n = 46;
        int style = rnd.nextInt(3);
        for (int k = 0; k < n; k++) {
            Spark s = new Spark();
            s.x = s.px = r.tx;
            s.y = s.py = r.ty;
            double a = k * Math.PI * 2 / n + rand(-0.05f, 0.05f);
            float sp = (style == 1 ? (k % 2 == 0 ? 260 : 150) : rand(140, 280)) * dp;
            s.vx = (float) Math.cos(a) * sp;
            s.vy = (float) Math.sin(a) * sp;
            s.max = s.life = rand(1.1f, 1.8f);
            s.hue = style == 2 ? (r.hue + k * 8) % 360 : r.hue + rand(-15, 15);
            sparks.add(s);
        }
        Sfx.play(Sfx.CRACKLE, rand(0.85f, 1.15f), 0.8f, 80);
    }

    @Override
    protected void update(float dt) {
        idle += dt;
        if (idle > 4f && getWidth() > 0) {
            idle = 1.5f;
            launch(rand(0.2f, 0.8f) * getWidth(), rand(0.2f, 0.45f) * getHeight());
        }
        for (int i = rockets.size() - 1; i >= 0; i--) {
            Rocket r = rockets.get(i);
            r.y -= 700 * dp * dt;
            r.x += (r.tx - r.x) * Math.min(1f, dt * 4);
            if (r.y <= r.ty) {
                rockets.remove(i);
                burst(r);
            }
        }
        for (int i = sparks.size() - 1; i >= 0; i--) {
            Spark s = sparks.get(i);
            s.px = s.x;
            s.py = s.y;
            s.vx *= 1 - dt * 1.6f;
            s.vy = s.vy * (1 - dt * 1.6f) + 90 * dp * dt;
            s.x += s.vx * dt;
            s.y += s.vy * dt;
            s.life -= dt;
            if (s.life <= 0) sparks.remove(i);
        }
    }

    @Override
    protected void render(Canvas c) {
        paint.setShader(sky);
        c.drawRect(0, 0, getWidth(), getHeight(), paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        for (float[] s : stars) {
            float a = 0.35f + 0.35f * (float) Math.sin(time * 1.5f + s[2]);
            paint.setColor(withAlpha(Color.WHITE, a));
            c.drawCircle(s[0] * getWidth(), s[1] * getHeight(), 1.6f * dp, paint);
        }
        paint.setColor(0xFFFFF3BF);
        c.drawCircle(getWidth() * 0.85f, getHeight() * 0.14f, 32 * dp, paint);
        paint.setColor(0xFF2A1B5C);
        c.drawCircle(getWidth() * 0.85f + 14 * dp, getHeight() * 0.14f - 8 * dp, 28 * dp, paint);

        paint.setStrokeCap(Paint.Cap.ROUND);
        for (Rocket r : rockets) {
            hsv[0] = r.hue;
            hsv[1] = 0.4f;
            paint.setColor(Color.HSVToColor(hsv));
            c.drawCircle(r.x, r.y, 5 * dp, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3 * dp);
            paint.setColor(0x88FFE8A0);
            c.drawLine(r.x, r.y + 6 * dp, r.x, r.y + 40 * dp, paint);
            paint.setStyle(Paint.Style.FILL);
        }
        for (Spark s : sparks) {
            float a = s.life / s.max;
            hsv[0] = (s.hue + 360) % 360;
            hsv[1] = 0.75f;
            int col = Color.HSVToColor(hsv);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(4 * dp * a + 1 * dp);
            paint.setColor(withAlpha(col, a));
            c.drawLine(s.px - s.vx * 0.05f, s.py - s.vy * 0.05f, s.x, s.y, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(withAlpha(0xFFFFFFFF, a * 0.8f));
            c.drawCircle(s.x, s.y, 2.2f * dp, paint);
        }
        paint.setColor(0xFF120C2C);
        if (hills != null) c.drawPath(hills, paint);
    }

    @Override
    protected void onDown(int id, float x, float y) {
        idle = 0;
        launch(x, y);
    }
}
