package com.navkunj.ishqify;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class LoveLineView extends View {

    private static final long PULSE_DURATION_MS = 2600L;
    private static final long HEARTBEAT_DURATION_MS = 1400L;

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sparkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint heartPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Path pathMeasurePath = new Path();
    private final RectF heartBounds = new RectF();
    private final List<Spark> sparks = new ArrayList<>();
    private final Random random = new Random();

    private final ValueAnimator travelAnimator = ValueAnimator.ofFloat(0f, 1f);
    private final ValueAnimator heartbeatAnimator = ValueAnimator.ofFloat(0f, 1f);

    private boolean connected = true;
    private float travelProgress = 0f;
    private float heartbeat = 0f;
    private float sparkSeed = 0f;
    private PathMeasure pathMeasure;

    public LoveLineView(Context context) {
        super(context);
        init();
    }

    public LoveLineView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setLayerType(LAYER_TYPE_SOFTWARE, null);

        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        linePaint.setStrokeWidth(dp(2.4f));
        linePaint.setColor(Color.parseColor("#FFFF7DB8"));
        linePaint.setShadowLayer(dp(6f), 0f, 0f, Color.parseColor("#88FF69B4"));

        glowPaint.setStyle(Paint.Style.STROKE);
        glowPaint.setStrokeCap(Paint.Cap.ROUND);
        glowPaint.setStrokeJoin(Paint.Join.ROUND);
        glowPaint.setStrokeWidth(dp(8.5f));
        glowPaint.setColor(Color.parseColor("#22FF8BC5"));
        glowPaint.setShadowLayer(dp(12f), 0f, 0f, Color.parseColor("#55FF8BC5"));

        sparkPaint.setStyle(Paint.Style.FILL);
        sparkPaint.setColor(Color.parseColor("#CCFFFFFF"));
        sparkPaint.setShadowLayer(dp(4f), 0f, 0f, Color.parseColor("#88FFB3D1"));

        heartPaint.setStyle(Paint.Style.STROKE);
        heartPaint.setStrokeWidth(dp(2.0f));
        heartPaint.setStrokeCap(Paint.Cap.ROUND);
        heartPaint.setStrokeJoin(Paint.Join.ROUND);
        heartPaint.setColor(Color.parseColor("#FFFF8BC5"));
        heartPaint.setShadowLayer(dp(8f), 0f, 0f, Color.parseColor("#AAFF69B4"));

        travelAnimator.setDuration(PULSE_DURATION_MS);
        travelAnimator.setRepeatCount(ValueAnimator.INFINITE);
        travelAnimator.setInterpolator(new LinearInterpolator());
        travelAnimator.addUpdateListener(animation -> {
            travelProgress = (float) animation.getAnimatedValue();
            maybeSpawnSpark();
            invalidate();
        });

        heartbeatAnimator.setDuration(HEARTBEAT_DURATION_MS);
        heartbeatAnimator.setRepeatCount(ValueAnimator.INFINITE);
        heartbeatAnimator.setInterpolator(new LinearInterpolator());
        heartbeatAnimator.addUpdateListener(animation -> {
            float fraction = (float) animation.getAnimatedValue();
            heartbeat = (float) (Math.sin(fraction * Math.PI * 2f) * 0.5f + 0.5f);
            invalidate();
        });
    }

    public void setConnected(boolean connected) {
        if (this.connected == connected) return;
        this.connected = connected;
        animate().alpha(connected ? 1f : 0.12f).setDuration(280L).start();
        if (connected) {
            if (!travelAnimator.isStarted()) travelAnimator.start();
            if (!heartbeatAnimator.isStarted()) heartbeatAnimator.start();
        } else {
            travelAnimator.cancel();
            heartbeatAnimator.cancel();
            sparks.clear();
        }
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (connected) {
            if (!travelAnimator.isStarted()) travelAnimator.start();
            if (!heartbeatAnimator.isStarted()) heartbeatAnimator.start();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        travelAnimator.cancel();
        heartbeatAnimator.cancel();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        rebuildPath(w, h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (getWidth() <= 0 || getHeight() <= 0) return;

        if (connected) {
            drawConnected(canvas);
        } else {
            drawDisconnected(canvas);
        }

        drawSparks(canvas);
    }

    private void drawConnected(Canvas canvas) {
        if (pathMeasure == null) return;

        canvas.drawPath(path, glowPaint);
        canvas.drawPath(path, linePaint);

        float[] pos = new float[2];
        float[] tan = new float[2];
        float end = pathMeasure.getLength() * travelProgress;
        pathMeasure.getPosTan(end, pos, tan);
        drawTravelPulse(canvas, pos[0], pos[1], tan[0], tan[1]);

        float centerX = getWidth() / 2f;
        float centerY = getHeight() / 2f;
        drawCenterHeart(canvas, centerX, centerY);
    }

    private void drawDisconnected(Canvas canvas) {
        if (pathMeasure == null) return;
        Paint brokenGlow = new Paint(glowPaint);
        brokenGlow.setColor(Color.parseColor("#12FFFFFF"));
        brokenGlow.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT);
        canvas.drawPath(path, brokenGlow);

        Paint brokenLine = new Paint(linePaint);
        brokenLine.setColor(Color.parseColor("#77FFFFFF"));
        brokenLine.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT);

        float leftStop = getWidth() * 0.43f;
        float rightStart = getWidth() * 0.57f;

        Path broken = new Path();
        broken.moveTo(dp(2f), getHeight() / 2f);
        broken.lineTo(leftStop, getHeight() / 2f);
        canvas.drawPath(broken, brokenLine);

        Path brokenRight = new Path();
        brokenRight.moveTo(rightStart, getHeight() / 2f);
        brokenRight.lineTo(getWidth() - dp(2f), getHeight() / 2f);
        canvas.drawPath(brokenRight, brokenLine);

        drawBrokenHeart(canvas, getWidth() / 2f, getHeight() / 2f);
    }

    private void drawTravelPulse(Canvas canvas, float x, float y, float dx, float dy) {
        float scale = 0.75f + (heartbeat * 0.35f);
        float radius = dp(5.2f) * scale;
        canvas.drawCircle(x, y, radius, sparkPaint);
        canvas.drawCircle(x, y, radius * 1.7f, glowPaint);
        sparkPaint.setAlpha(255);
    }

    private void drawCenterHeart(Canvas canvas, float centerX, float centerY) {
        float beat = 1f + (heartbeat * 0.08f);
        float halfW = dp(18f) * beat;
        float halfH = dp(15f) * beat;

        Path heart = new Path();
        heart.moveTo(centerX, centerY + halfH * 0.75f);
        heart.cubicTo(centerX - halfW * 0.95f, centerY - halfH * 0.35f,
                centerX - halfW * 0.95f, centerY - halfH * 1.0f,
                centerX, centerY - halfH * 0.25f);
        heart.cubicTo(centerX + halfW * 0.95f, centerY - halfH * 1.0f,
                centerX + halfW * 0.95f, centerY - halfH * 0.35f,
                centerX, centerY + halfH * 0.75f);
        heart.close();

        Paint heartGlow = new Paint(heartPaint);
        heartGlow.setStrokeWidth(dp(6f));
        heartGlow.setColor(Color.parseColor("#33FF7DB8"));
        canvas.drawPath(heart, heartGlow);
        canvas.drawPath(heart, heartPaint);
    }

    private void drawBrokenHeart(Canvas canvas, float centerX, float centerY) {
        Path heart = new Path();
        float halfW = dp(14f);
        float halfH = dp(12f);
        heart.moveTo(centerX, centerY + halfH * 0.72f);
        heart.cubicTo(centerX - halfW * 0.9f, centerY - halfH * 0.35f,
                centerX - halfW * 0.9f, centerY - halfH * 1.0f,
                centerX, centerY - halfH * 0.22f);
        heart.cubicTo(centerX + halfW * 0.9f, centerY - halfH * 1.0f,
                centerX + halfW * 0.9f, centerY - halfH * 0.35f,
                centerX, centerY + halfH * 0.72f);
        canvas.drawPath(heart, heartPaint);

        Paint splitPaint = new Paint(heartPaint);
        splitPaint.setColor(Color.parseColor("#CCFFFFFF"));
        splitPaint.setStrokeWidth(dp(2.4f));
        canvas.drawLine(centerX - dp(3f), centerY - dp(2f), centerX + dp(2f), centerY + dp(4f), splitPaint);
        canvas.drawLine(centerX + dp(2f), centerY - dp(2f), centerX - dp(3f), centerY + dp(4f), splitPaint);
    }

    private void drawSparks(Canvas canvas) {
        if (sparks.isEmpty()) return;
        for (int i = sparks.size() - 1; i >= 0; i--) {
            Spark spark = sparks.get(i);
            spark.paint.setAlpha((int) (255 * spark.alpha));
            canvas.drawCircle(spark.x, spark.y, spark.radius, spark.paint);
            spark.y -= spark.speed;
            spark.alpha -= 0.02f;
            spark.radius += 0.08f;
            if (spark.alpha <= 0f) {
                sparks.remove(i);
            }
        }
        invalidate();
    }

    private void maybeSpawnSpark() {
        if (!connected || getWidth() <= 0 || getHeight() <= 0) return;
        if (random.nextFloat() > 0.18f) return;
        float centerX = getWidth() / 2f;
        float centerY = getHeight() / 2f;
        float offsetX = (random.nextFloat() - 0.5f) * dp(18f);
        float offsetY = (random.nextFloat() - 0.5f) * dp(10f);
        Paint spark = new Paint(sparkPaint);
        spark.setColor(Color.parseColor(random.nextBoolean() ? "#FFFF8BC5" : "#FFFCE5F0"));
        sparks.add(new Spark(centerX + offsetX, centerY + offsetY, dp(1.2f), 0.88f, spark, dp(0.18f)));
        if (sparks.size() > 10) {
            sparks.remove(0);
        }
        sparkSeed = (sparkSeed + 1f) % 1f;
    }

    private void rebuildPath(int width, int height) {
        path.reset();
        pathMeasurePath.reset();

        float left = dp(2f);
        float right = width - dp(2f);
        float baseline = height / 2f;
        float heartStart = width * 0.42f;
        float heartEnd = width * 0.58f;
        float heartMid = (heartStart + heartEnd) / 2f;

        path.moveTo(left, baseline);
        addECGSlope(path, width * 0.18f, baseline, baseline);
        addSharpPulse(path, width * 0.27f, baseline, true);
        addSharpPulse(path, width * 0.30f, baseline, false);
        path.lineTo(heartStart - dp(8f), baseline);

        heartBounds.set(heartStart, baseline - dp(16f), heartEnd, baseline + dp(16f));
        addHeartPath(path, heartBounds);

        path.lineTo(heartEnd + dp(8f), baseline);
        addSharpPulse(path, width * 0.70f, baseline, true);
        addSharpPulse(path, width * 0.73f, baseline, false);
        addECGSlope(path, width * 0.82f, baseline, baseline);
        path.lineTo(right, baseline);

        pathMeasurePath.addPath(path);
        pathMeasure = new PathMeasure(pathMeasurePath, false);
    }

    private void addHeartPath(Path target, RectF bounds) {
        float cx = bounds.centerX();
        float cy = bounds.centerY();
        float w = bounds.width() / 2f;
        float h = bounds.height() / 2f;
        target.cubicTo(cx - w * 0.92f, cy - h * 1.05f,
                cx - w * 1.05f, cy - h * 0.15f,
                cx, cy + h * 0.85f);
        target.cubicTo(cx + w * 1.05f, cy - h * 0.15f,
                cx + w * 0.92f, cy - h * 1.05f,
                cx, cy - h * 0.35f);
    }

    private void addECGSlope(Path target, float x, float y, float baseY) {
        target.lineTo(x, baseY);
    }

    private void addSharpPulse(Path target, float x, float baseY, boolean up) {
        float peak = up ? baseY - dp(12f) : baseY + dp(12f);
        float far = up ? baseY + dp(18f) : baseY - dp(18f);
        target.lineTo(x - dp(7f), baseY);
        target.lineTo(x, peak);
        target.lineTo(x + dp(6f), far);
        target.lineTo(x + dp(10f), baseY);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private static final class Spark {
        float x;
        float y;
        float radius;
        float alpha;
        final Paint paint;
        final float speed;

        Spark(float x, float y, float radius, float alpha, Paint paint, float speed) {
            this.x = x;
            this.y = y;
            this.radius = radius;
            this.alpha = alpha;
            this.paint = paint;
            this.speed = speed;
        }
    }
}
