package com.navkunj.ishqify;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class ChatSettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_settings);
        MotionUtils.applyScreenTransition(this);

        AppearanceManager.applyGlobalWallpaper(this, findViewById(R.id.chatSettingsBg));
        AppearanceManager.tintOverlay(this, findViewById(R.id.chatSettingsOverlay));

        findViewById(R.id.btnBackChatSettings).setOnClickListener(v -> finish());
        MotionUtils.addPressScale(findViewById(R.id.btnBackChatSettings));

        bindRows();
        runEntranceAnimation();
    }

    private void bindRows() {
        bindAction(R.id.rowChatThemes, "T", "Chat Themes", "Choose romantic colors for your chat bubbles",
                () -> startActivity(new Intent(this, ChatThemesActivity.class)));

        bindAction(R.id.rowChatWallpapers, "W", "Chat Wallpapers", "Set a special background for your private space",
                () -> startActivity(new Intent(this, ChatWallpapersActivity.class)));

        bindAction(R.id.rowMessageAppearance, "A", "Message Appearance", "Text size and bubble style",
                () -> ChatOptionListActivity.openMessageAppearance(this));
        bindAction(R.id.rowChatNotifications, "N", "Notifications", "Customize alerts for new messages",
                () -> startActivity(new Intent(this, ChatNotificationsActivity.class)));
    }

    private void bindAction(int rowId, String icon, String title, String subtitle, Runnable action) {
        View row = findViewById(rowId);
        fillRow(row, icon, title, subtitle);
        row.setOnClickListener(v -> action.run());
        MotionUtils.addPressScale(row);
    }

    private void bindPlaceholder(int rowId, String icon, String title, String subtitle, String message) {
        View row = findViewById(rowId);
        fillRow(row, icon, title, subtitle);
        row.setOnClickListener(v -> Toast.makeText(this, message, Toast.LENGTH_SHORT).show());
        MotionUtils.addPressScale(row);
    }

    private void fillRow(View row, String icon, String title, String subtitle) {
        TextView iconView = row.findViewById(R.id.settingsRowIcon);
        TextView titleView = row.findViewById(R.id.settingsRowTitle);
        TextView subtitleView = row.findViewById(R.id.settingsRowSubtitle);
        iconView.setText(icon);
        titleView.setText(title);
        subtitleView.setText(subtitle);
        AppearanceManager.applyAccentBackground(this, iconView);
    }

    private void runEntranceAnimation() {
        View[] rows = {
                findViewById(R.id.rowChatThemes),
                findViewById(R.id.rowChatWallpapers),
                findViewById(R.id.rowMessageAppearance),
                findViewById(R.id.rowChatNotifications)
        };
        MotionUtils.revealStaggered(rows, 100, 35);
    }

    @Override
    public void finish() {
        super.finish();
        MotionUtils.applyBackTransition(this);
    }
}
