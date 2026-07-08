package com.navkunj.ishqify;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.Nullable;

public class AboutConstellationView extends View {

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint starPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pulsePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] stars = new float[54];
    private float progress;
    private ValueAnimator animator;

    public AboutConstellationView(Context context) {
        super(context);
        init();
    }

    public AboutConstellationView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setLayerType(LAYER_TYPE_SOFTWARE, null);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        linePaint.setStrokeWidth(dp(1.4f));
        linePaint.setColor(Color.argb(90, 255, 218, 237));

        glowPaint.setStyle(Paint.Style.STROKE);
        glowPaint.setStrokeCap(Paint.Cap.ROUND);
        glowPaint.setStrokeWidth(dp(7f));
        glowPaint.setColor(Color.argb(36, 255, 125, 181));
        glowPaint.setMaskFilter(new android.graphics.BlurMaskFilter(dp(14f), android.graphics.BlurMaskFilter.Blur.NORMAL));

        starPaint.setStyle(Paint.Style.FILL);
        starPaint.setColor(Color.argb(170, 255, 236, 247));

        pulsePaint.setStyle(Paint.Style.FILL);
        pulsePaint.setColor(Color.argb(210, 255, 140, 195));
        pulsePaint.setShadowLayer(dp(14f), 0, 0, Color.argb(160, 255, 98, 170));

        for (int i = 0; i < stars.length; i += 3) {
            stars[i] = ((i * 37) % 100) / 100f;
            stars[i + 1] = ((i * 61 + 23) % 100) / 100f;
            stars[i + 2] = 0.5f + (((i * 17) % 40) / 40f);
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(5200L);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(animation -> {
            progress = (float) animation.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) animator.cancel();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        for (int i = 0; i < stars.length; i += 3) {
            float x = stars[i] * w;
            float y = stars[i + 1] * h;
            float twinkle = (float) (0.45f + 0.55f * Math.sin((progress * 6.28f) + i));
            starPaint.setAlpha((int) (70 + 100 * twinkle));
            canvas.drawCircle(x, y, dp(stars[i + 2]), starPaint);
        }

        Path orbit = new Path();
        orbit.moveTo(w * 0.12f, h * 0.56f);
        orbit.cubicTo(w * 0.30f, h * 0.30f, w * 0.43f, h * 0.75f, w * 0.50f, h * 0.49f);
        orbit.cubicTo(w * 0.58f, h * 0.20f, w * 0.74f, h * 0.64f, w * 0.88f, h * 0.40f);
        canvas.drawPath(orbit, glowPaint);
        canvas.drawPath(orbit, linePaint);

        float pulseX = w * (0.12f + (0.76f * progress));
        float pulseY = (float) (h * (0.50f + 0.11f * Math.sin(progress * Math.PI * 4f)));
        float radius = dp(3.2f + 2.2f * (float) Math.sin(progress * Math.PI * 2f));
        canvas.drawCircle(pulseX, pulseY, radius, pulsePaint);

        float heartBeat = 1f + 0.08f * (float) Math.sin(progress * Math.PI * 8f);
        drawHeart(canvas, w * 0.50f, h * 0.50f, dp(18f) * heartBeat);
    }

    private void drawHeart(Canvas canvas, float cx, float cy, float size) {
        Path heart = new Path();
        heart.moveTo(cx, cy + size * 0.45f);
        heart.cubicTo(cx - size * 1.45f, cy - size * 0.45f, cx - size * 0.72f, cy - size * 1.35f, cx, cy - size * 0.55f);
        heart.cubicTo(cx + size * 0.72f, cy - size * 1.35f, cx + size * 1.45f, cy - size * 0.45f, cx, cy + size * 0.45f);
        canvas.drawPath(heart, glowPaint);
        canvas.drawPath(heart, linePaint);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
