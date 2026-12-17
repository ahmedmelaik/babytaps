package com.babytaps.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

import java.util.ArrayList;

/** Little smiling cars drive along two roads. Touch a car and it beeps and hops; touch the road for a new car. */
public class CarsScene extends SceneView {
    private static class Car {
        float x, speed, hop, hopV, wheel, size;
        int lane, color, type; // type 0 car, 1 bus, 2 truck
        float honk;
    }

    private final ArrayList<Car> cars = new ArrayList<Car>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private float spawn;

    public CarsScene(Context c) {
        super(c);
    }

    private float laneY(int lane) {
        return getHeight() * (lane == 0 ? 0.55f : 0.82f);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        cars.clear();
        add(0, w * 0.3f);
        add(1, w * 0.6f);
    }

    private Car add(int lane, float x) {
        Car c = new Car();
        c.lane = lane;
        c.x = x;
        c.speed = (lane == 0 ? 1 : -1) * rand(70, 120) * dp;
        c.color = rnd.nextInt(7);
        c.type = rnd.nextInt(5) == 0 ? 1 : (rnd.nextInt(4) == 0 ? 2 : 0);
        c.size = (lane == 0 ? 0.85f : 1f) * Math.min(getWidth(), getHeight()) / (360f * dp);
        cars.add(c);
        return c;
    }

    @Override
    protected void update(float dt) {
        spawn -= dt;
        if (spawn <= 0 && cars.size() < 6) {
            spawn = rand(2.5f, 4.5f);
            int lane = rnd.nextInt(2);
            add(lane, lane == 0 ? -120 * dp : getWidth() + 120 * dp);
        }
        for (int i = cars.size() - 1; i >= 0; i--) {
            Car c = cars.get(i);
            c.x += c.speed * dt;
            c.wheel += c.speed * dt / (10 * dp * c.size);
            c.hopV -= 1600 * dp * dt;
            c.hop = Math.max(0, c.hop + c.hopV * dt);
            if (c.hop == 0) c.hopV = 0;
            c.honk = Math.max(0, c.honk - dt);
            if (c.x < -250 * dp || c.x > getWidth() + 250 * dp) cars.remove(i);
        }
    }

    @Override
    protected void render(Canvas c) {
        int w = getWidth(), h = getHeight();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF99E9F2);
        c.drawRect(0, 0, w, h * 0.42f, paint);
        paint.setColor(0xFFFFE066);
        c.drawCircle(w * 0.12f, h * 0.12f, 34 * dp, paint);
        paint.setColor(0xFFFFFFFF);
        float cx = (time * 8 * dp) % (w + 300 * dp) - 150 * dp;
        c.drawCircle(cx, h * 0.15f, 30 * dp, paint);
        c.drawCircle(cx + 35 * dp, h * 0.13f, 40 * dp, paint);
        c.drawCircle(cx + 72 * dp, h * 0.15f, 28 * dp, paint);
        paint.setColor(0xFF8CE99A);
        c.drawRect(0, h * 0.42f, w, h, paint);
        // little trees
        for (int k = 0; k < 6; k++) {
            float tx = w * (k + 0.5f) / 6f;
            paint.setColor(0xFFA0785A);
            c.drawRect(tx - 4 * dp, h * 0.36f, tx + 4 * dp, h * 0.43f, paint);
            paint.setColor(0xFF40C057);
            c.drawCircle(tx, h * 0.34f, 18 * dp, paint);
        }
        for (int lane = 0; lane < 2; lane++) {
            float y = laneY(lane);
            float rh = h * 0.13f;
            paint.setColor(0xFF495057);
            c.drawRect(0, y - rh * 0.55f, w, y + rh * 0.45f, paint);
            paint.setColor(0xFFFFFFFF);
            float off = (time * 60 * dp * (lane == 0 ? 1 : -1)) % (60 * dp);
            for (float x = -60 * dp + off; x < w + 60 * dp; x += 60 * dp) {
                c.drawRect(x, y - 2 * dp, x + 30 * dp, y + 2 * dp, paint);
            }
        }
        for (int lane = 0; lane < 2; lane++) {
            for (Car car : cars) if (car.lane == lane) drawCar(c, car);
        }
    }

    private void drawCar(Canvas c, Car car) {
        float s = car.size * dp;
        float base = laneY(car.lane) + 18 * s - car.hop;
        c.save();
        c.translate(car.x, base);
        if (car.speed < 0) c.scale(-1, 1);
        float len = car.type == 1 ? 110 : (car.type == 2 ? 95 : 75);
        int col = ShapeArt.COLORS[car.color];
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x33000000);
        r.set(-len * 0.55f * s, -4 * s + car.hop, len * 0.55f * s, 4 * s + car.hop);
        c.drawOval(r, paint);
        paint.setColor(col);
        if (car.type == 0) {
            r.set(-len / 2 * s, -32 * s, len / 2 * s, -8 * s);
            c.drawRoundRect(r, 10 * s, 10 * s, paint);
            r.set(-len * 0.3f * s, -52 * s, len * 0.25f * s, -26 * s);
            c.drawRoundRect(r, 12 * s, 12 * s, paint);
            paint.setColor(0xFFD0EBFF);
            r.set(-len * 0.24f * s, -47 * s, len * 0.18f * s, -30 * s);
            c.drawRoundRect(r, 6 * s, 6 * s, paint);
        } else if (car.type == 1) {
            r.set(-len / 2 * s, -62 * s, len / 2 * s, -8 * s);
            c.drawRoundRect(r, 12 * s, 12 * s, paint);
            paint.setColor(0xFFD0EBFF);
            for (int k = 0; k < 4; k++) {
                float x0 = (-len / 2 + 10 + k * 22) * s;
                r.set(x0, -54 * s, x0 + 16 * s, -38 * s);
                c.drawRoundRect(r, 4 * s, 4 * s, paint);
            }
        } else {
            r.set(-len / 2 * s, -58 * s, len * 0.15f * s, -8 * s);
            c.drawRoundRect(r, 8 * s, 8 * s, paint);
            paint.setColor(0xFFFFFFFF);
            r.set(len * 0.18f * s, -44 * s, len / 2 * s, -8 * s);
            c.drawRoundRect(r, 10 * s, 10 * s, paint);
            paint.setColor(0xFFD0EBFF);
            r.set(len * 0.24f * s, -40 * s, len * 0.44f * s, -28 * s);
            c.drawRoundRect(r, 4 * s, 4 * s, paint);
        }
        // face on the front
        float fx = len * 0.38f * s, fy = -22 * s;
        paint.setColor(0xFF1D1D35);
        c.drawCircle(fx - 6 * s, fy, 2.6f * s, paint);
        c.drawCircle(fx + 4 * s, fy, 2.6f * s, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2 * s);
        paint.setStrokeCap(Paint.Cap.ROUND);
        r.set(fx - 7 * s, fy - 2 * s, fx + 5 * s, fy + 8 * s);
        c.drawArc(r, 20, 140, false, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFFFE066);
        c.drawCircle(len / 2 * s - 2 * s, -16 * s, 4 * s, paint);
        // wheels
        for (int k = 0; k < 2; k++) {
            float wx = (k == 0 ? -len * 0.3f : len * 0.3f) * s;
            paint.setColor(0xFF212529);
            c.drawCircle(wx, -8 * s, 11 * s, paint);
            paint.setColor(0xFFCED4DA);
            c.drawCircle(wx, -8 * s, 5 * s, paint);
            paint.setColor(0xFF212529);
            float a = car.wheel * (car.speed < 0 ? -1 : 1);
            c.drawCircle(wx + (float) Math.cos(a) * 3 * s, -8 * s + (float) Math.sin(a) * 3 * s, 1.5f * s, paint);
        }
        // honk notes
        if (car.honk > 0) {
            paint.setColor(withAlpha(0xFFFF5A5F, car.honk * 1.5f));
            paint.setTextSize(22 * s);
            c.drawText("♪", len / 2 * s + 6 * s, -50 * s - (1 - car.honk) * 30 * s, paint);
        }
        c.restore();
    }

    @Override
    protected void onDown(int id, float x, float y) {
        for (int i = cars.size() - 1; i >= 0; i--) {
            Car car = cars.get(i);
            float s = car.size * dp;
            float cy = laneY(car.lane) - 12 * s;
            if (Math.abs(x - car.x) < 70 * s && Math.abs(y - cy) < 50 * s) {
                if (car.hop == 0) car.hopV = 420 * dp;
                car.honk = 0.8f;
                Sfx.play(Sfx.HORN, car.type == 1 ? 0.8f : (car.type == 2 ? 0.7f : 1.1f), 0.8f, 150);
                return;
            }
        }
        if (cars.size() < 9) {
            int lane = y < (laneY(0) + laneY(1)) / 2 ? 0 : 1;
            Car car = add(lane, x);
            car.hop = 1;
            car.hopV = 300 * dp;
            Sfx.play(Sfx.BOING, 1.1f, 0.5f, 80);
        }
    }
}
