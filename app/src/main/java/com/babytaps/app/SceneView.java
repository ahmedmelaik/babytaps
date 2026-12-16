package com.babytaps.app;

import android.content.Context;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;

import java.util.Random;

/** Base class for every play screen: runs a frame loop and hands out multi-touch events. */
public abstract class SceneView extends View {
    protected final float dp;
    protected final Random rnd = new Random();
    protected float time;
    private long lastNanos;
    private boolean running;

    public SceneView(Context c) {
        super(c);
        dp = getResources().getDisplayMetrics().density;
        setHapticFeedbackEnabled(false);
        setSoundEffectsEnabled(false);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        running = true;
        lastNanos = 0;
        invalidate();
    }

    @Override
    protected void onDetachedFromWindow() {
        running = false;
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas c) {
        long now = System.nanoTime();
        float dt = lastNanos == 0 ? 1f / 60f : Math.min(0.05f, (now - lastNanos) / 1e9f);
        lastNanos = now;
        if (getWidth() > 0 && getHeight() > 0) {
            time += dt;
            update(dt);
            render(c);
        }
        if (running) postInvalidateOnAnimation();
    }

    protected abstract void update(float dt);

    protected abstract void render(Canvas c);

    protected void onDown(int id, float x, float y) { }

    protected void onMove(int id, float x, float y) { }

    protected void onUp(int id, float x, float y) { }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                int i = e.getActionIndex();
                onDown(e.getPointerId(i), e.getX(i), e.getY(i));
                break;
            }
            case MotionEvent.ACTION_MOVE:
                for (int i = 0; i < e.getPointerCount(); i++) {
                    onMove(e.getPointerId(i), e.getX(i), e.getY(i));
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP: {
                int i = e.getActionIndex();
                onUp(e.getPointerId(i), e.getX(i), e.getY(i));
                break;
            }
            case MotionEvent.ACTION_CANCEL:
                for (int i = 0; i < e.getPointerCount(); i++) {
                    onUp(e.getPointerId(i), e.getX(i), e.getY(i));
                }
                break;
            default:
                break;
        }
        return true;
    }

    protected float rand(float a, float b) {
        return a + rnd.nextFloat() * (b - a);
    }

    protected static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    protected static int withAlpha(int color, float a) {
        int al = (int) (clamp(a, 0f, 1f) * ((color >>> 24) & 0xFF));
        return (al << 24) | (color & 0x00FFFFFF);
    }

    /** A star shaped path centred on 0,0 with the given outer radius. */
    protected static android.graphics.Path makeStar(int points, float outer, float inner) {
        android.graphics.Path p = new android.graphics.Path();
        int n = points * 2;
        for (int i = 0; i < n; i++) {
            double ang = -Math.PI / 2 + i * Math.PI / points;
            float r = (i % 2 == 0) ? outer : inner;
            float x = (float) (Math.cos(ang) * r);
            float y = (float) (Math.sin(ang) * r);
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        p.close();
        return p;
    }
}
