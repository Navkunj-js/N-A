package com.navkunj.ishqify;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

public class ChatNotificationsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_notifications);
        MotionUtils.applyScreenTransition(this);

        AppearanceManager.applyGlobalWallpaper(this, findViewById(R.id.chatNotifBg));
        AppearanceManager.tintOverlay(this, findViewById(R.id.chatNotifOverlay));

        findViewById(R.id.btnBackChatNotif).setOnClickListener(v -> finish());
        MotionUtils.addPressScale(findViewById(R.id.btnBackChatNotif));

        bindPreferences();
        runEntranceAnimation();
    }

    private void bindPreferences() {
        bindSwitch(R.id.prefChatNotificationsOnly, NotificationPreferences.CHAT_NOTIFICATIONS,
                "Chat Notifications", "Controls alerts for real messages from your partner.");
    }

    private void bindSwitch(int rowId, String key, String title, String description) {
        View row = findViewById(rowId);
        TextView titleView = row.findViewById(R.id.prefTitle);
        TextView descriptionView = row.findViewById(R.id.prefDescription);
        SwitchCompat switchView = row.findViewById(R.id.prefSwitch);

        titleView.setText(title);
        descriptionView.setText(description);
        switchView.setChecked(NotificationPreferences.isEnabled(this, key));
        switchView.setThumbTintList(AppearanceManager.accentTint(this));
        switchView.setTrackTintList(AppearanceManager.accentTint(this));
        switchView.setOnCheckedChangeListener((buttonView, isChecked) ->
                NotificationPreferences.setEnabled(this, key, isChecked));

        row.setOnClickListener(v -> switchView.setChecked(!switchView.isChecked()));
        MotionUtils.addPressScale(row);
    }

    private void runEntranceAnimation() {
        View[] views = {
                findViewById(R.id.prefChatNotificationsOnly)
        };
        MotionUtils.revealStaggered(views, 100, 34);
    }

    @Override
    public void finish() {
        super.finish();
        MotionUtils.applyBackTransition(this);
    }
}
