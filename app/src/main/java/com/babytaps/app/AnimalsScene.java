package com.babytaps.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;

/** Peekaboo: tap a bush and a friendly animal pops out, waves hello, then hides again. */
public class AnimalsScene extends SceneView {
    private static final int CAT = 0, DOG = 1, BEAR = 2, CHICK = 3, FROG = 4, SHEEP = 5;
    private static final int[] COLORS = {0xFFFFA94D, 0xFFC68B59, 0xFF9C6B4A, 0xFFFFD43B, 0xFF69DB7C, 0xFFF6E3CF};
    private static final float[] VOICE = {1.5f, 1.0f, 0.6f, 1.9f, 0.75f, 0.85f};

    private static class Spot {
        float x, y, r;
        int animal;
        float t = -1; // seconds since it popped up, -1 = hidden
        float shake;
    }

    private final Spot[] spots = new Spot[6];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bg = new Paint();
    private final RectF oval = new RectF();
    private final Path path = new Path();
    private int nextAnimal;

    public AnimalsScene(Context c) {
        super(c);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < 6; i++) {
            spots[i] = new Spot();
            spots[i].animal = i;
        }
        nextAnimal = rnd.nextInt(6);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        bg.setShader(new LinearGradient(0, 0, 0, h, new int[]{0xFF8FD3FF, 0xFFD3F0FF, 0xFFA8E6A1, 0xFF6CC56A}, new float[]{0f, 0.45f, 0.46f, 1f}, Shader.TileMode.CLAMP));
        boolean wide = w >= h;
        int cols = wide ? 3 : 2, rows = wide ? 2 : 3;
        float cw = w / (float) cols, rh = h / (float) rows;
        for (int i = 0; i < 6; i++) {
            Spot s = spots[i];
            s.x = cw * (i % cols + 0.5f);
            s.y = rh * (i / cols + 0.5f) + rh * 0.2f;
            s.r = Math.min(cw, rh) * 0.32f;
        }
    }

    @Override
    protected void update(float dt) {
        for (Spot s : spots) {
            if (s.t >= 0) {
                s.t += dt;
                if (s.t > 3.2f) s.t = -1;
            }
            s.shake = Math.max(0, s.shake - dt * 3);
        }
    }

    /** 0 hidden, 1 fully up, with a springy overshoot. */
    private static float rise(float t) {
        if (t < 0) return 0;
        if (t < 0.35f) {
            float k = t / 0.35f;
            return k * k * (3 - 2 * k) * 1.15f;
        }
        if (t < 0.55f) return 1.15f - 0.15f * (t - 0.35f) / 0.2f;
        if (t < 2.7f) return 1f;
        float k = Math.min(1f, (t - 2.7f) / 0.4f);
        return 1f - k * k;
    }

    @Override
    protected void render(Canvas c) {
        c.drawRect(0, 0, getWidth(), getHeight(), bg);
        // sun
        paint.setColor(0xFFFFE066);
        c.drawCircle(getWidth() - 60 * dp, 60 * dp, 34 * dp, paint);
        paint.setColor(0x44FFE066);
        c.drawCircle(getWidth() - 60 * dp, 60 * dp, 34 * dp + (float) Math.sin(time * 2) * 6 * dp + 12 * dp, paint);

        for (Spot s : spots) {
            float up = rise(s.t);
            if (up > 0) {
                c.save();
                c.clipRect(s.x - s.r * 3, s.y - s.r * 4, s.x + s.r * 3, s.y + s.r * 0.2f);
                float headY = s.y + s.r * 0.6f - up * s.r * 1.6f;
                float tilt = s.t > 0.5f && s.t < 2.6f ? (float) Math.sin((s.t - 0.5f) * 6) * 10 : 0;
                c.translate(s.x, headY);
                c.rotate(tilt);
                c.scale(s.r * 0.85f, s.r * 0.85f);
                drawAnimal(c, s.animal, s.t > 0.4f && s.t < 2.6f);
                c.restore();
            }
            drawBush(c, s);
        }
    }

    private void drawBush(Canvas c, Spot s) {
        float sh = s.shake * (float) Math.sin(s.shake * 40) * s.r * 0.06f;
        float r = s.r;
        float x = s.x + sh, y = s.y;
        paint.setColor(0xFF2F9E44);
        c.drawCircle(x - r * 0.75f, y + r * 0.1f, r * 0.55f, paint);
        c.drawCircle(x + r * 0.75f, y + r * 0.1f, r * 0.55f, paint);
        c.drawCircle(x, y - r * 0.15f, r * 0.7f, paint);
        c.drawCircle(x - r * 0.4f, y + r * 0.3f, r * 0.6f, paint);
        c.drawCircle(x + r * 0.4f, y + r * 0.3f, r * 0.6f, paint);
        paint.setColor(0xFF40C057);
        c.drawCircle(x - r * 0.3f, y - r * 0.25f, r * 0.35f, paint);
        c.drawCircle(x + r * 0.45f, y - r * 0.05f, r * 0.3f, paint);
        // little flowers on the bush
        paint.setColor(0xFFFFFFFF);
        c.drawCircle(x - r * 0.6f, y + r * 0.2f, r * 0.08f, paint);
        c.drawCircle(x + r * 0.2f, y - r * 0.5f, r * 0.08f, paint);
        paint.setColor(0xFFFF8FAB);
        c.drawCircle(x + r * 0.7f, y + r * 0.35f, r * 0.08f, paint);
    }

    /** Animal head of radius 1 centred at 0,0. */
    private void drawAnimal(Canvas c, int type, boolean happy) {
        int col = COLORS[type];
        int dark = darken(col);
        line.setColor(0xFF2B2B3A);
        line.setStrokeWidth(0.07f);
        // ears and things behind the head
        switch (type) {
            case CAT:
                paint.setColor(col);
                tri(c, -0.85f, -0.35f, -0.75f, -1.25f, -0.2f, -0.8f);
                tri(c, 0.85f, -0.35f, 0.75f, -1.25f, 0.2f, -0.8f);
                paint.setColor(0xFFFFC9D6);
                tri(c, -0.7f, -0.5f, -0.68f, -1.0f, -0.35f, -0.75f);
                tri(c, 0.7f, -0.5f, 0.68f, -1.0f, 0.35f, -0.75f);
                break;
            case BEAR:
                paint.setColor(col);
                c.drawCircle(-0.72f, -0.72f, 0.36f, paint);
                c.drawCircle(0.72f, -0.72f, 0.36f, paint);
                paint.setColor(0xFFE0B48F);
                c.drawCircle(-0.72f, -0.72f, 0.18f, paint);
                c.drawCircle(0.72f, -0.72f, 0.18f, paint);
                break;
            case SHEEP:
                // floppy ears, then a fluffy wool cloud around the face
                paint.setColor(0xFFB08A6E);
                c.save();
                c.rotate(-25, -1.0f, -0.25f);
                oval.set(-1.45f, -0.45f, -0.75f, -0.05f);
                c.drawOval(oval, paint);
                c.restore();
                c.save();
                c.rotate(25, 1.0f, -0.25f);
                oval.set(0.75f, -0.45f, 1.45f, -0.05f);
                c.drawOval(oval, paint);
                c.restore();
                paint.setColor(0xFFE9ECEF);
                for (int k = 0; k < 9; k++) {
                    double a = Math.PI * (1.05 + k * 0.1);
                    c.drawCircle((float) Math.cos(a) * 0.95f, (float) Math.sin(a) * 0.95f - 0.05f, 0.36f, paint);
                }
                paint.setColor(0xFFFFFFFF);
                for (int k = 0; k < 9; k++) {
                    double a = Math.PI * (1.05 + k * 0.1);
                    c.drawCircle((float) Math.cos(a) * 0.9f, (float) Math.sin(a) * 0.9f - 0.1f, 0.3f, paint);
                }
                break;
            case FROG:
                paint.setColor(col);
                c.drawCircle(-0.45f, -0.75f, 0.38f, paint);
                c.drawCircle(0.45f, -0.75f, 0.38f, paint);
                break;
            default:
                break;
        }
        // head
        paint.setColor(col);
        if (type == FROG) {
            oval.set(-1.1f, -0.85f, 1.1f, 0.85f);
            c.drawOval(oval, paint);
        } else {
            c.drawCircle(0, 0, 1f, paint);
        }
        if (type == DOG) {
            paint.setColor(dark);
            c.save();
            c.rotate(20, -0.9f, -0.3f);
            oval.set(-1.25f, -0.6f, -0.7f, 0.5f);
            c.drawOval(oval, paint);
            c.restore();
            c.save();
            c.rotate(-20, 0.9f, -0.3f);
            oval.set(0.7f, -0.6f, 1.25f, 0.5f);
            c.drawOval(oval, paint);
            c.restore();
        }
        if (type == CHICK) {
            line.setColor(0xFFF59F00);
            c.drawArc(new RectF(-0.25f, -1.35f, 0.05f, -0.9f), 200, 160, false, line);
            c.drawArc(new RectF(-0.05f, -1.4f, 0.25f, -0.9f), 200, 160, false, line);
            line.setColor(0xFF2B2B3A);
        }
        // eyes
        float ey = type == FROG ? -0.75f : -0.2f;
        float ex = type == FROG ? 0.45f : 0.35f;
        for (int s = -1; s <= 1; s += 2) {
            if (happy && type != FROG) {
                oval.set(s * ex - 0.14f, ey - 0.1f, s * ex + 0.14f, ey + 0.14f);
                c.drawArc(oval, 200, 140, false, line);
            } else {
                paint.setColor(0xFFFFFFFF);
                c.drawCircle(s * ex, ey, 0.2f, paint);
                paint.setColor(0xFF2B2B3A);
                c.drawCircle(s * ex, ey + 0.03f, 0.11f, paint);
                paint.setColor(0xFFFFFFFF);
                c.drawCircle(s * ex + 0.04f, ey - 0.02f, 0.04f, paint);
            }
        }
        // cheeks
        paint.setColor(0x66FF6B8A);
        c.drawCircle(-0.6f, 0.2f, 0.15f, paint);
        c.drawCircle(0.6f, 0.2f, 0.15f, paint);
        // snout / beak / nose
        switch (type) {
            case CAT:
                paint.setColor(0xFFFF8FAB);
                tri(c, -0.1f, 0.08f, 0.1f, 0.08f, 0, 0.2f);
                line.setStrokeWidth(0.04f);
                for (int s = -1; s <= 1; s += 2) {
                    c.drawLine(s * 0.3f, 0.2f, s * 0.95f, 0.1f, line);
                    c.drawLine(s * 0.3f, 0.28f, s * 0.95f, 0.35f, line);
                }
                line.setStrokeWidth(0.07f);
                smile(c, 0.22f, 0.18f);
                break;
            case DOG:
            case BEAR:
                paint.setColor(type == DOG ? 0xFFF1D3B3 : 0xFFE0B48F);
                oval.set(-0.42f, 0.0f, 0.42f, 0.6f);
                c.drawOval(oval, paint);
                paint.setColor(0xFF2B2B3A);
                oval.set(-0.15f, 0.08f, 0.15f, 0.26f);
                c.drawOval(oval, paint);
                smile(c, 0.4f, 0.16f);
                if (type == DOG && happy) {
                    paint.setColor(0xFFFF6B8A);
                    oval.set(-0.1f, 0.45f, 0.1f, 0.75f);
                    c.drawOval(oval, paint);
                }
                break;
            case CHICK:
                paint.setColor(0xFFFF922B);
                tri(c, -0.18f, 0.05f, 0.18f, 0.05f, 0, 0.35f);
                break;
            case FROG:
                line.setStrokeWidth(0.08f);
                oval.set(-0.6f, -0.4f, 0.6f, 0.35f);
                c.drawArc(oval, 25, 130, false, line);
                line.setStrokeWidth(0.07f);
                break;
            case SHEEP:
                // a little tuft of wool on the forehead, a soft nose and a smile
                paint.setColor(0xFFFFFFFF);
                c.drawCircle(-0.22f, -0.78f, 0.24f, paint);
                c.drawCircle(0.22f, -0.78f, 0.24f, paint);
                c.drawCircle(0f, -0.9f, 0.26f, paint);
                paint.setColor(0xFF8F5E4A);
                oval.set(-0.16f, 0.12f, 0.16f, 0.3f);
                c.drawOval(oval, paint);
                smile(c, 0.42f, 0.16f);
                break;
            default:
                break;
        }
    }

    private void smile(Canvas c, float y, float w) {
        oval.set(-w, y - w * 0.8f, w, y + w * 0.8f);
        c.drawArc(oval, 20, 140, false, line);
    }

    private void tri(Canvas c, float ax, float ay, float bx, float by, float cx, float cy) {
        path.reset();
        path.moveTo(ax, ay);
        path.lineTo(bx, by);
        path.lineTo(cx, cy);
        path.close();
        c.drawPath(path, paint);
    }

    private static int darken(int c) {
        int r = (int) (((c >> 16) & 0xFF) * 0.8f), g = (int) (((c >> 8) & 0xFF) * 0.8f), b = (int) ((c & 0xFF) * 0.8f);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    @Override
    protected void onDown(int id, float x, float y) {
        for (Spot s : spots) {
            float dx = x - s.x, dy = y - (s.y - s.r * 0.6f);
            float rr = s.r * 1.6f;
            if (dx * dx + dy * dy < rr * rr) {
                s.shake = 1f;
                if (s.t < 0 || s.t > 2.7f) {
                    s.animal = nextAnimal;
                    nextAnimal = (nextAnimal + 1 + rnd.nextInt(5)) % 6;
                    s.t = 0;
                    if (!Sfx.playAnimal(s.animal)) Sfx.play(Sfx.BOING, VOICE[s.animal], 0.8f, 0);
                    Sfx.play(Sfx.CHIME, Sfx.note(rnd, 0.75f), 0.3f, 0);
                } else {
                    s.t = Math.min(s.t, 0.6f); // stay up longer when tapped again
                    Sfx.play(Sfx.POP, VOICE[s.animal], 0.7f, 80);
                }
                return;
            }
        }
        Sfx.play(Sfx.SAND, 1.2f, 0.4f, 120);
    }
}
