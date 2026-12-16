package com.babytaps.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** The small, faint parent button in the top corner. Holding it fills the ring. */
public class GateView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arc = new RectF();
    private final float dp;
    private float progress;

    public GateView(Context c) {
        super(c);
        dp = getResources().getDisplayMetrics().density;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    public void setProgress(float p) {
        progress = p;
        invalidate();
    }

    public float centerX() {
        return getWidth() - 34 * dp;
    }

    public float centerY() {
        return 34 * dp;
    }

    @Override
    protected void onDraw(Canvas c) {
        float cx = centerX(), cy = centerY(), r = 13 * dp;
        paint.setStrokeWidth(2 * dp);
        paint.setColor(0x33000000);
        c.drawCircle(cx, cy, r + 1 * dp, paint);
        paint.setColor(0x55FFFFFF);
        c.drawCircle(cx, cy, r, paint);
        if (progress > 0) {
            paint.setStrokeWidth(6 * dp);
            paint.setColor(0xEEFFFFFF);
            arc.set(cx - r * 1.6f, cy - r * 1.6f, cx + r * 1.6f, cy + r * 1.6f);
            c.drawArc(arc, -90, 360 * Math.min(1f, progress), false, paint);
        }
    }
}
