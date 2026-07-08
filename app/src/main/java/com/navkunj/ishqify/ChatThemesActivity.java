package com.navkunj.ishqify;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class ChatThemesActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_themes);
        MotionUtils.applyScreenTransition(this);

        AppearanceManager.applyGlobalWallpaper(this, findViewById(R.id.chatThemesBg));
        AppearanceManager.tintOverlay(this, findViewById(R.id.chatThemesOverlay));

        findViewById(R.id.btnBackChatThemes).setOnClickListener(v -> finish());
        MotionUtils.addPressScale(findViewById(R.id.btnBackChatThemes));

        bindChatThemeCards();
        runEntranceAnimation();
    }

    private void bindChatThemeCards() {
        LinearLayout list = findViewById(R.id.chatThemeList);
        list.removeAllViews();
        String[] labels = {"Pink Love", "Rose Red", "Lavender", "Purple Dream", "Ocean Blue", "Sunset Orange", "Dark Romantic"};
        String[] values = {
                AppearancePreferences.THEME_LOVE_PINK,
                AppearancePreferences.THEME_ROSE_RED,
                AppearancePreferences.THEME_LAVENDER,
                AppearancePreferences.THEME_PURPLE_DREAM,
                AppearancePreferences.THEME_OCEAN_BLUE,
                AppearancePreferences.THEME_SUNSET,
                AppearancePreferences.THEME_DARK_ROMANTIC
        };
        for (int i = 0; i < values.length; i++) {
            list.addView(createChatThemeCard(labels[i], values[i]));
        }
    }

    private View createChatThemeCard(String label, String value) {
        AppearanceManager.Palette palette = AppearanceManager.paletteFor(value);
        LinearLayout row = baseCard();
        TextView swatch = new TextView(this);
        swatch.setWidth(dp(48));
        swatch.setHeight(dp(48));
        GradientDrawable swatchBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{palette.background, palette.primary, palette.secondary});
        swatchBg.setCornerRadius(dp(16));
        swatch.setBackground(swatchBg);
        row.addView(swatch);

        String subtitle = value.equals(AppearancePreferences.getChatTheme(this)) ? "Selected for chat" : "Tap to apply to chat only";
        row.addView(cardText(label, subtitle));
        row.setOnClickListener(v -> {
            AppearancePreferences.setChatTheme(this, value);
            bindChatThemeCards();
            Toast.makeText(this, label + " applied to chat", Toast.LENGTH_SHORT).show();
        });
        MotionUtils.addPressScale(row);
        return row;
    }

    private LinearLayout baseCard() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, dp(10));
        row.setLayoutParams(params);
        AppearanceManager.applyAccentStroke(this, row);
        return row;
    }

    private TextView cardText(String title, String subtitle) {
        TextView text = new TextView(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        params.setMargins(dp(14), 0, 0, 0);
        text.setLayoutParams(params);
        text.setText(title + "\n" + subtitle);
        text.setTextColor(Color.WHITE);
        text.setTextSize(15f);
        return text;
    }

    private void runEntranceAnimation() {
        View[] views = {
                findViewById(R.id.chatThemeList)
        };
        MotionUtils.revealStaggered(views, 100, 34);
    }

    @Override
    public void finish() {
        super.finish();
        MotionUtils.applyBackTransition(this);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
