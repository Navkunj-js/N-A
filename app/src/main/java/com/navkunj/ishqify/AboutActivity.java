package com.navkunj.ishqify;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.os.Bundle;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class AboutActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);
        overridePendingTransition(R.anim.about_enter, R.anim.about_hold);

        findViewById(R.id.btnCloseAbout).setOnClickListener(v -> finish());
        MotionUtils.addPressScale(findViewById(R.id.btnCloseAbout));

        bindCopy();
        runCinematicReveal();
    }

    private void bindCopy() {
        ((TextView) findViewById(R.id.aboutCreatorName)).setText("NAV");
        ((TextView) findViewById(R.id.aboutStory)).setText(
                "Some apps are assembled. This one was chased.\n\n"
                        + "Every glow, tiny animation, private shortcut, memory card, chat bubble, and late-night idea was shaped by NAV so N&A could feel less like software and more like a small universe only two people know how to enter.");
        ((TextView) findViewById(R.id.aboutSignature)).setText("Designed, developed, imagined, polished, broken, fixed, and loved into existence by NAV.");
    }

    private void runCinematicReveal() {
        View[] views = {
                findViewById(R.id.aboutSeal),
                findViewById(R.id.aboutTitle),
                findViewById(R.id.aboutCreatorCard),
                findViewById(R.id.aboutStoryCard),
                findViewById(R.id.aboutSignatureCard)
        };

        for (int i = 0; i < views.length; i++) {
            View view = views[i];
            view.setAlpha(0f);
            view.setTranslationY(dp(28));
            view.setScaleX(0.96f);
            view.setScaleY(0.96f);

            AnimatorSet set = new AnimatorSet();
            set.playTogether(
                    ObjectAnimator.ofFloat(view, View.ALPHA, 0f, 1f),
                    ObjectAnimator.ofFloat(view, View.TRANSLATION_Y, dp(28), 0f),
                    ObjectAnimator.ofFloat(view, View.SCALE_X, 0.96f, 1f),
                    ObjectAnimator.ofFloat(view, View.SCALE_Y, 0.96f, 1f)
            );
            set.setStartDelay(180L + (i * 120L));
            set.setDuration(620L);
            set.setInterpolator(new DecelerateInterpolator());
            set.start();
        }

        View pulse = findViewById(R.id.aboutSeal);
        pulse.animate()
                .scaleX(1.045f)
                .scaleY(1.045f)
                .setStartDelay(1100L)
                .setDuration(1300L)
                .withEndAction(() -> pulse.animate().scaleX(1f).scaleY(1f).setDuration(1300L).start())
                .start();
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(R.anim.about_hold, R.anim.about_exit);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
