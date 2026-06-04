package com.navkunj.ishqify;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class RainView extends View {

    private static final int   PARTICLE_COUNT = 28;
    private static final long  FRAME_MS       = 40;
    private static final float PETAL_RATIO    = 0.55f;

    private static final int[] PETAL_COLORS = {
            0x99E87090,
            0x88C05070,
            0x77F0A0B8,
            0x66FFB3D0,
            0xAAE8C0D0,
    };

    private static final int DROP_COLOR = 0x44FFB3D0;

    private final List<Particle> particles = new ArrayList<>();
    private final Paint          paint     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random         rng       = new Random();

    // FIX 1: Handler mein Looper.getMainLooper() pass karo — deprecation fix
    private final Handler handler = new Handler(Looper.getMainLooper());

    private int W, H;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            for (int i = 0; i < particles.size(); i++) {
                Particle p = particles.get(i);
                p.step(H);
                // FIX 2: Screen se neeche gaye to respawn karo upar se
                if (p.y > H + 60) {
                    particles.set(i, spawnParticle(false));
                }
            }
            invalidate();
            handler.postDelayed(this, FRAME_MS);
        }
    };

    public RainView(Context ctx) {
        super(ctx); init();
    }
    public RainView(Context ctx, AttributeSet a) {
        super(ctx, a); init();
    }
    public RainView(Context ctx, AttributeSet a, int s) {
        super(ctx, a, s); init();
    }

    private void init() {
        setWillNotDraw(false);
        setClickable(false);
        setFocusable(false);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        handler.post(tick);
    }

    @Override
    protected void onDetachedFromWindow() {
        handler.removeCallbacks(tick);
        super.onDetachedFromWindow();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        W = w; H = h;
        particles.clear();
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            particles.add(spawnParticle(true));
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        for (Particle p : particles) p.draw(canvas, paint);
    }

    private Particle spawnParticle(boolean randomY) {
        boolean isPetal = rng.nextFloat() < PETAL_RATIO;
        float x = rng.nextFloat() * W;
        float y = randomY ? rng.nextFloat() * H : -40f;
        if (isPetal) {
            return new Petal(x, y, rng, W, PETAL_COLORS[rng.nextInt(PETAL_COLORS.length)]);
        } else {
            return new Drop(x, y, rng, DROP_COLOR);
        }
    }

    // ── Base class ────────────────────────────────────────────────────────────
    private abstract static class Particle {
        float x, y;
        abstract void step(int H);
        abstract void draw(Canvas c, Paint p);
    }

    // ── Petal ─────────────────────────────────────────────────────────────────
    private static class Petal extends Particle {
        private final float size, speedY, drift, driftFreq, rotSpeed;
        private       float angle, age;
        private final int   color, W;

        Petal(float x, float y, Random rng, int W, int color) {
            this.x        = x;
            this.y        = y;
            this.W        = W;
            this.color    = color;
            this.size     = 7f  + rng.nextFloat() * 10f;
            this.speedY   = 1.2f + rng.nextFloat() * 2.2f;
            this.drift    = 18f + rng.nextFloat() * 24f;
            this.driftFreq= 0.015f + rng.nextFloat() * 0.025f;
            this.angle    = rng.nextFloat() * 360f;
            this.rotSpeed = (rng.nextFloat() - 0.5f) * 3f;
            this.age      = rng.nextFloat() * 200f;
        }

        @Override void step(int H) {
            age   += 1f;
            y     += speedY;
            x     += (float)(Math.sin(age * driftFreq) * drift * 0.04f);
            angle += rotSpeed;
            if (x < -size) x += W + size * 2;
            if (x > W + size) x -= W + size * 2;
        }

        @Override void draw(Canvas c, Paint p) {
            p.setColor(color);
            p.setStyle(Paint.Style.FILL);
            c.save();
            c.translate(x, y);
            c.rotate(angle);
            Path path = new Path();
            path.moveTo(0, -size);
            path.cubicTo( size * 0.8f, -size * 0.5f,  size * 0.6f,  size * 0.5f, 0, size * 0.3f);
            path.cubicTo(-size * 0.6f,  size * 0.5f, -size * 0.8f, -size * 0.5f, 0, -size);
            c.drawPath(path, p);
            c.restore();
        }
    }

    // ── Raindrop ──────────────────────────────────────────────────────────────
    private static class Drop extends Particle {
        private final float len, speedY, angle;
        private final int   color;

        Drop(float x, float y, Random rng, int color) {
            this.x      = x;
            this.y      = y;
            this.color  = color;
            this.len    = 14f + rng.nextFloat() * 18f;
            this.speedY = 8f  + rng.nextFloat() * 12f;
            this.angle  = (float)(Math.toRadians(-10 + rng.nextFloat() * 8));
        }

        @Override void step(int H) {
            y += speedY;
            x += (float)(Math.sin(angle) * speedY * 0.3f);
        }

        @Override void draw(Canvas c, Paint p) {
            p.setColor(color);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.5f);
            p.setStrokeCap(Paint.Cap.ROUND);
            float dx = (float)(Math.sin(angle) * len);
            float dy = (float)(Math.cos(angle) * len);
            c.drawLine(x, y, x + dx, y + dy, p);
        }
    }
}