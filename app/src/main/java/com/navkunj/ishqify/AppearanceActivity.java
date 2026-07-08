package com.navkunj.ishqify;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

public class AppearanceActivity extends AppCompatActivity {

    private TextView previewAccent;
    private TextView previewThemeName;
    private LinearLayout previewHome;
    private LinearLayout previewChat;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_appearance);
        MotionUtils.applyScreenTransition(this);

        AppearanceManager.applyGlobalWallpaper(this, findViewById(R.id.appearanceBg));
        AppearanceManager.tintOverlay(this, findViewById(R.id.appearanceOverlay));

        previewAccent = findViewById(R.id.previewAccent);
        previewThemeName = findViewById(R.id.previewThemeName);
        previewHome = findViewById(R.id.previewHome);
        previewChat = findViewById(R.id.previewChat);

        findViewById(R.id.btnBackAppearance).setOnClickListener(v -> finish());
        MotionUtils.addPressScale(findViewById(R.id.btnBackAppearance));

        bindRows();
        updatePreview(AppearancePreferences.getTheme(this));
        runEntranceAnimation();
    }

    private void bindRows() {
        bindThemeCards();
        bindWallpaperCards();
    }

    private void bindThemeCards() {
        LinearLayout list = findViewById(R.id.themeList);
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
            list.addView(createThemeCard(labels[i], values[i]));
        }
    }

    private View createThemeCard(String label, String value) {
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

        TextView title = cardText(label, value.equals(AppearancePreferences.getTheme(this)) ? "Selected" : "Tap to apply");
        row.addView(title);
        row.setOnClickListener(v -> confirmTheme(label, value));
        MotionUtils.addPressScale(row);
        return row;
    }

    private void bindWallpaperCards() {
        LinearLayout list = findViewById(R.id.wallpaperList);
        list.removeAllViews();
        String[] values = {
                AppearancePreferences.WALL_DEFAULT_ROMANTIC,
                AppearancePreferences.WALL_1,
                AppearancePreferences.WALL_2,
                AppearancePreferences.WALL_3,
                AppearancePreferences.WALL_4,
                AppearancePreferences.WALL_5,
                AppearancePreferences.WALL_6
        };
        for (String value : values) {
            list.addView(createWallpaperCard(value));
        }
    }

    private View createWallpaperCard(String value) {
        LinearLayout row = baseCard();
        ImageView preview = new ImageView(this);
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(dp(70), dp(52));
        preview.setLayoutParams(previewParams);
        preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        preview.setImageResource(AppearanceManager.wallpaperRes(this, value));
        row.addView(preview);

        String subtitle = value.equals(AppearancePreferences.getGlobalWallpaper(this)) ? "Selected globally" : "Tap to apply globally";
        row.addView(cardText(AppearanceManager.wallpaperLabel(value), subtitle));
        row.setOnClickListener(v -> {
            AppearancePreferences.setGlobalWallpaper(this, value);
            AppearanceManager.applyGlobalWallpaper(this, findViewById(R.id.appearanceBg));
            bindWallpaperCards();
            Toast.makeText(this, AppearanceManager.wallpaperLabel(value) + " applied", Toast.LENGTH_SHORT).show();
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

    private void showThemeChooser() {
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

        int selected = indexOf(values, AppearancePreferences.getTheme(this));
        new AlertDialog.Builder(this)
                .setTitle("Choose Theme")
                .setSingleChoiceItems(labels, selected, (dialog, which) -> {
                    dialog.dismiss();
                    confirmTheme(labels[which], values[which]);
                })
                .show();
    }

    private void confirmTheme(String label, String value) {
        updatePreview(value);
        new AlertDialog.Builder(this)
                .setTitle("Apply " + label + "?")
                .setMessage("Preview updated above. Apply this romantic mood across N&A?")
                .setNegativeButton("Cancel", (dialog, which) -> updatePreview(AppearancePreferences.getTheme(this)))
                .setPositiveButton("Apply", (dialog, which) -> {
                    AppearancePreferences.setTheme(this, value);
                    AppearanceManager.tintOverlay(this, findViewById(R.id.appearanceOverlay));
                    updatePreview(value);
                    bindThemeCards();
                    bindWallpaperCards();
                    Toast.makeText(this, label + " applied", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void bindAction(int rowId, String icon, String title, String subtitle, Runnable action) {
        View row = findViewById(rowId);
        fillRow(row, icon, title, subtitle);
        row.setOnClickListener(v -> action.run());
        MotionUtils.addPressScale(row);
    }

    private void fillRow(View row, String icon, String title, String subtitle) {
        ((TextView) row.findViewById(R.id.settingsRowIcon)).setText(icon);
        ((TextView) row.findViewById(R.id.settingsRowTitle)).setText(title);
        ((TextView) row.findViewById(R.id.settingsRowSubtitle)).setText(subtitle);
        AppearanceManager.applyAccentBackground(this, row.findViewById(R.id.settingsRowIcon));
    }

    private void updatePreview(String theme) {
        AppearanceManager.Palette palette = AppearanceManager.paletteFor(theme);
        previewThemeName.setText(palette.label);
        previewThemeName.setTextColor(palette.secondary);
        previewAccent.setBackgroundColor(palette.primary);
        previewHome.setBackgroundColor(palette.background);
        previewChat.setBackgroundColor(palette.overlay);
    }

    private void runEntranceAnimation() {
        View[] views = {
                findViewById(R.id.appearanceHeader),
                findViewById(R.id.themePreviewCard),
                findViewById(R.id.themeList),
                findViewById(R.id.wallpaperList)
        };
        MotionUtils.revealStaggered(views, 95, 34);
    }

    private int indexOf(String[] values, String current) {
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(current)) return i;
        }
        return 0;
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
