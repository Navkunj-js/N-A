package com.navkunj.ishqify;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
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

public class ChatWallpapersActivity extends AppCompatActivity {

    private final ActivityResultLauncher<String[]> imagePicker =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) return;
                saveGalleryWallpaper(uri);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_wallpapers);
        MotionUtils.applyScreenTransition(this);

        AppearanceManager.applyGlobalWallpaper(this, findViewById(R.id.chatWallpapersBg));
        AppearanceManager.tintOverlay(this, findViewById(R.id.chatWallpapersOverlay));

        findViewById(R.id.btnBackChatWallpapers).setOnClickListener(v -> finish());
        MotionUtils.addPressScale(findViewById(R.id.btnBackChatWallpapers));

        bindRows();
        runEntranceAnimation();
    }

    private void bindRows() {
        bindAction(R.id.rowChatGalleryWallpaper, "G", "Chat Gallery Wallpaper", "Use your own photo or remove chat wallpaper", 
                () -> showWallpaperChooser());
        bindChatWallpaperCards();
    }

    private void bindChatWallpaperCards() {
        LinearLayout list = findViewById(R.id.chatWallpaperList);
        list.removeAllViews();
        String[] values = {
                AppearancePreferences.WALL_1,
                AppearancePreferences.WALL_2,
                AppearancePreferences.WALL_3,
                AppearancePreferences.WALL_4,
                AppearancePreferences.WALL_5,
                AppearancePreferences.WALL_6
        };
        for (String value : values) {
            list.addView(createChatWallpaperCard(value));
        }
    }

    private View createChatWallpaperCard(String value) {
        LinearLayout row = baseCard();
        ImageView preview = new ImageView(this);
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(dp(70), dp(52));
        preview.setLayoutParams(previewParams);
        preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        preview.setImageResource(AppearanceManager.wallpaperRes(this, value));
        row.addView(preview);

        boolean selected = AppearancePreferences.WALLPAPER_BUILT_IN.equals(AppearancePreferences.getChatWallpaperType(this))
                && value.equals(AppearancePreferences.getChatWallpaper(this));
        row.addView(cardText(AppearanceManager.wallpaperLabel(value), selected ? "Selected for chat" : "Tap to apply to chat only"));
        row.setOnClickListener(v -> {
            AppearancePreferences.setChatBuiltInWallpaper(this, value);
            bindChatWallpaperCards();
            Toast.makeText(this, AppearanceManager.wallpaperLabel(value) + " applied to chat", Toast.LENGTH_SHORT).show();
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

    private void showWallpaperChooser() {
        String[] options = {"Choose From Gallery", "Remove Chat Wallpaper"};
        new AlertDialog.Builder(this)
                .setTitle("Chat Wallpaper")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) imagePicker.launch(new String[]{"image/*"});
                    if (which == 1) removeWallpaper();
                })
                .show();
    }

    private void saveGalleryWallpaper(Uri uri) {
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) {
        }

        AppearancePreferences.setChatGalleryWallpaper(this, uri.toString());
        bindChatWallpaperCards();
        Toast.makeText(this, "Chat wallpaper saved", Toast.LENGTH_SHORT).show();
    }

    private void removeWallpaper() {
        AppearancePreferences.removeChatWallpaper(this);
        bindChatWallpaperCards();
        Toast.makeText(this, "Wallpaper removed", Toast.LENGTH_SHORT).show();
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

    private void runEntranceAnimation() {
        View[] views = {
                findViewById(R.id.rowChatGalleryWallpaper),
                findViewById(R.id.chatWallpaperList)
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
