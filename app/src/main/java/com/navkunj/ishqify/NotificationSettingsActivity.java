package com.navkunj.ishqify;

import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

public class NotificationSettingsActivity extends AppCompatActivity {

    private static final int REQUEST_NOTIFICATIONS = 3001;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notification_settings);
        MotionUtils.applyScreenTransition(this);
        AppearanceManager.applyGlobalWallpaper(this, findViewById(R.id.notificationBg));
        AppearanceManager.tintOverlay(this, findViewById(R.id.notificationThemeOverlay));

        findViewById(R.id.btnBackNotifications).setOnClickListener(v -> finish());
        MotionUtils.addPressScale(findViewById(R.id.btnBackNotifications));

        SoulNotificationHelper.createChannels(this);
        bindPreferences();
        bindTestButton();
        requestNotificationPermissionIfNeeded();
        runEntranceAnimation();
    }

    private void bindPreferences() {
        bindSwitch(R.id.prefChatNotifications, NotificationPreferences.CHAT_NOTIFICATIONS,
                "Chat Notifications", "Controls alerts for real messages from your partner.");
        bindSwitch(R.id.prefActivityNotifications, NotificationPreferences.ACTIVITY_NOTIFICATIONS,
                "Activity Notifications", "Controls shared memories and important couple activity.");
        bindSwitch(R.id.prefRomanticNotifications, NotificationPreferences.ROMANTIC_NOTIFICATIONS,
                "Romantic Notifications", "Controls love quotes, reminders, and waiting-for-you alerts.");
        bindSwitch(R.id.prefNotificationSound, NotificationPreferences.NOTIFICATION_SOUND,
                "Notification Sound", "Controls sound globally for N&A notifications.");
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

    private void bindTestButton() {
        TextView button = findViewById(R.id.btnSendTestNotification);
        button.setOnClickListener(v -> {
            if (!SoulNotificationHelper.canNotify(this)) {
                requestNotificationPermissionIfNeeded();
                Toast.makeText(this, "Allow notification permission first.", Toast.LENGTH_SHORT).show();
                return;
            }
            SoulNotificationHelper.showTestNotification(this);
            Toast.makeText(this, "Test notification sent.", Toast.LENGTH_SHORT).show();
        });
        MotionUtils.addPressScale(button);
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return;
        }

        if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFICATIONS);
        }
    }

    private void runEntranceAnimation() {
        View[] views = {
                findViewById(R.id.notificationHeader),
                findViewById(R.id.prefChatNotifications),
                findViewById(R.id.prefActivityNotifications),
                findViewById(R.id.prefRomanticNotifications),
                findViewById(R.id.prefNotificationSound),
                findViewById(R.id.btnSendTestNotification)
        };
        MotionUtils.revealStaggered(views, 90, 28);
    }

    @Override
    public void finish() {
        super.finish();
        MotionUtils.applyBackTransition(this);
    }
}
