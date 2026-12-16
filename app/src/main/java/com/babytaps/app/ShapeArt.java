package com.babytaps.app;

import android.graphics.Canvas;
import android.graphics.CornerPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** Draws the friendly shapes with faces, in unit size (radius about 1). Callers translate and scale. */
public final class ShapeArt {
    public static final int CIRCLE = 0, STAR = 1, HEART = 2, SQUARE = 3, TRIANGLE = 4, FLOWER = 5;
    public static final int COUNT = 6;
    public static final int[] COLORS = {0xFFFF5A5F, 0xFFFFC234, 0xFFFF7EB6, 0xFF4DABF7, 0xFF51CF66, 0xFF9775FA, 0xFFFFA94D, 0xFF3BC9DB};

    private final Path[] shapes = new Path[COUNT];
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private final CornerPathEffect corners = new CornerPathEffect(0.25f);

    public ShapeArt() {
        Path p = new Path();
        p.addCircle(0, 0, 1f, Path.Direction.CW);
        shapes[CIRCLE] = p;
        shapes[STAR] = SceneView.makeStar(5, 1.15f, 0.6f);
        p = new Path();
        p.moveTo(0, 0.95f);
        p.cubicTo(-1.5f, -0.05f, -0.95f, -1.2f, 0, -0.5f);
        p.cubicTo(0.95f, -1.2f, 1.5f, -0.05f, 0, 0.95f);
        p.close();
        shapes[HEART] = p;
        p = new Path();
        p.addRoundRect(new RectF(-0.9f, -0.9f, 0.9f, 0.9f), 0.3f, 0.3f, Path.Direction.CW);
        shapes[SQUARE] = p;
        p = new Path();
        p.moveTo(0, -1.1f);
        p.lineTo(1f, 0.75f);
        p.lineTo(-1f, 0.75f);
        p.close();
        shapes[TRIANGLE] = p;
        p = new Path();
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            p.addCircle((float) Math.cos(a) * 0.62f, (float) Math.sin(a) * 0.62f, 0.45f, Path.Direction.CW);
        }
        shapes[FLOWER] = p;
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
    }

    /**
     * @param eyesClosed draw blinking / happy closed eyes
     * @param lookX      pupil offset, -1..1
     * @param bigSmile   open, bigger smile
     */
    public void draw(Canvas c, int type, int color, boolean eyesClosed, float lookX, float lookY, boolean bigSmile) {
        Path p = shapes[type];
        boolean rounded = type == STAR || type == TRIANGLE;
        fill.setPathEffect(rounded ? corners : null);
        fill.setColor(color);
        c.drawPath(p, fill);
        line.setPathEffect(rounded ? corners : null);
        line.setStrokeWidth(0.06f);
        line.setColor(0x33000000);
        c.drawPath(p, line);
        line.setPathEffect(null);
        fill.setPathEffect(null);
        if (type == FLOWER) {
            fill.setColor(0xFFFFE8A3);
            c.drawCircle(0, 0, 0.62f, fill);
        }
        fill.setColor(0x55FFFFFF);
        oval.set(-0.55f, -0.75f, -0.05f, -0.45f);
        if (type != TRIANGLE) c.drawOval(oval, fill);

        float fy = type == TRIANGLE ? 0.2f : (type == HEART ? -0.05f : 0f);
        float fs = type == STAR ? 0.8f : 1f;
        fill.setColor(0x55FF6B8A);
        c.drawCircle(-0.42f * fs, fy + 0.2f, 0.12f * fs, fill);
        c.drawCircle(0.42f * fs, fy + 0.2f, 0.12f * fs, fill);
        float lx = SceneView.clamp(lookX, -1, 1) * 0.06f, ly = SceneView.clamp(lookY, -1, 1) * 0.06f;
        for (int s = -1; s <= 1; s += 2) {
            float ex = s * 0.28f * fs, ey = fy - 0.12f;
            if (eyesClosed) {
                line.setColor(0xFF2B2B3A);
                line.setStrokeWidth(0.07f);
                c.drawLine(ex - 0.1f * fs, ey, ex + 0.1f * fs, ey, line);
            } else {
                fill.setColor(0xFFFFFFFF);
                c.drawCircle(ex, ey, 0.17f * fs, fill);
                fill.setColor(0xFF2B2B3A);
                c.drawCircle(ex + lx, ey + ly, 0.09f * fs, fill);
            }
        }
        line.setColor(0xFF2B2B3A);
        line.setStrokeWidth(0.07f);
        float m = bigSmile ? 0.25f : 0.18f;
        oval.set(-m * fs, fy - 0.05f, m * fs, fy + 0.3f);
        c.drawArc(oval, 20, 140, false, line);
    }
}
