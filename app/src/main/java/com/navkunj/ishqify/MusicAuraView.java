package com.navkunj.ishqify;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.Nullable;

/**
 * Animated ambient aura behind the music player.
 * Animation pauses when music is paused (saves battery).
 */
public class MusicAuraView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private ValueAnimator animator;
    private float progress;
    private boolean playing = false;

    // Waveform bar counts and cached metrics
    private static final int BAR_COUNT = 18;

    public MusicAuraView(Context context) { super(context); }
    public MusicAuraView(Context context, @Nullable AttributeSet attrs) { super(context, attrs); }

    /** Call this whenever play/pause state changes. */
    public void setPlaying(boolean isPlaying) {
        playing = isPlaying;
        if (playing) {
            if (animator != null && !animator.isRunning()) animator.start();
        } else {
            // Pause the animator to save CPU/battery — don't cancel so it resumes smoothly
            if (animator != null && animator.isRunning()) animator.pause();
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(7000L);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(animation -> {
            progress = (float) animation.getAnimatedValue();
            invalidate();
        });
        // Start paused — will be kicked off when playback begins
        animator.start();
        if (!playing) animator.pause();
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
        if (w == 0 || h == 0) return;

        // Ambient orbs — soft radial gradients
        drawOrb(canvas, w * (0.18f + 0.06f * wave(0)),   h * 0.18f,              w * 0.42f, Color.argb(110, 255, 90, 170));
        drawOrb(canvas, w * (0.82f + 0.04f * wave(2)),   h * 0.36f,              w * 0.48f, Color.argb(95,  140, 95, 255));
        drawOrb(canvas, w * 0.50f,                        h * (0.86f + 0.04f * wave(4)), w * 0.60f, Color.argb(70,  255, 184, 114));

        // Waveform bars — scale amplitude based on play state for visual feedback
        float amplitudeScale = playing ? 1f : 0.25f;
        paint.setShader(null);
        paint.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < BAR_COUNT; i++) {
            float x      = (w / (float)(BAR_COUNT + 1)) * (i + 1);
            float height = (dp(14) + dp(34) * Math.abs(wave(i * 0.37f))) * amplitudeScale;
            paint.setColor(Color.argb(playing ? (60 + (i % 4) * 18) : 30, 255, 230, 245));
            paint.setStrokeWidth(dp(2));
            canvas.drawLine(x, h * 0.52f - height, x, h * 0.52f + height, paint);
        }
    }

    private void drawOrb(Canvas canvas, float cx, float cy, float radius, int inner) {
        paint.setShader(new RadialGradient(cx, cy, radius, inner, Color.TRANSPARENT, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, radius, paint);
    }

    private float wave(float offset) {
        return (float) Math.sin((progress * Math.PI * 2f) + offset);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
