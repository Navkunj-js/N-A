package com.navkunj.ishqify;

import android.app.Activity;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.RecyclerView;

public final class MotionUtils {

    private MotionUtils() {
    }

    public static void applyScreenTransition(Activity activity) {
        activity.overridePendingTransition(R.anim.screen_enter, R.anim.screen_exit);
    }

    public static void applyBackTransition(Activity activity) {
        activity.overridePendingTransition(R.anim.screen_pop_enter, R.anim.screen_pop_exit);
    }

    public static void prepareReveal(View view, float translationDp) {
        view.setAlpha(0f);
        view.setTranslationY(dp(view, translationDp));
    }

    public static void reveal(View view, long delayMs) {
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(delayMs)
                .setDuration(420)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    public static void revealStaggered(View[] views, long firstDelayMs, long stepMs) {
        for (int i = 0; i < views.length; i++) {
            if (views[i] == null) continue;
            prepareReveal(views[i], 18f);
            reveal(views[i], firstDelayMs + (i * stepMs));
        }
    }

    public static void addPressScale(View view) {
        view.setOnTouchListener((v, event) -> {
            if (!v.isEnabled()) return false;
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                v.animate()
                        .alpha(0.78f)
                        .translationY(dp(v, 1.5f))
                        .setDuration(90)
                        .start();
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                v.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(140)
                        .start();
            }
            return false;
        });
    }

    public static void setupRecyclerMotion(RecyclerView recyclerView) {
        DefaultItemAnimator animator = new DefaultItemAnimator();
        animator.setAddDuration(220);
        animator.setChangeDuration(160);
        animator.setMoveDuration(180);
        animator.setRemoveDuration(160);
        animator.setSupportsChangeAnimations(false);
        recyclerView.setItemAnimator(animator);
    }

    private static float dp(View view, float value) {
        return value * view.getResources().getDisplayMetrics().density;
    }
}
