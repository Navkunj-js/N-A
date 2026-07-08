package com.navkunj.ishqify;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

public class MemoriesSettingsActivity extends AppCompatActivity {

    private static final String PREFS = "memories_settings";
    private static final String KEY_ALBUM_ANIMATIONS = "album_animations";
    private static final String KEY_SHOW_CREATOR = "show_creator";
    private static final String KEY_HIGH_QUALITY_UPLOADS = "high_quality_uploads";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_memories_settings);
        MotionUtils.applyScreenTransition(this);

        AppearanceManager.applyGlobalWallpaper(this, findViewById(R.id.memoriesSettingsBg));
        AppearanceManager.tintOverlay(this, findViewById(R.id.memoriesSettingsOverlay));

        findViewById(R.id.btnBackMemoriesSettings).setOnClickListener(v -> finish());
        MotionUtils.addPressScale(findViewById(R.id.btnBackMemoriesSettings));

        bindSwitch(R.id.prefMemoryActivityAlerts,
                "Memory Activity Alerts",
                "Notify when your partner adds or updates a memory.",
                NotificationPreferences.ACTIVITY_NOTIFICATIONS,
                true,
                true);

        bindSwitch(R.id.prefMemoryAlbumAnimations,
                "Album Animations",
                "Keep smooth swipe and card animations on the Memories screen.",
                KEY_ALBUM_ANIMATIONS,
                true,
                false);

        bindSwitch(R.id.prefMemoryCreatorLabels,
                "Creator Labels",
                "Show who added each memory in the shared album.",
                KEY_SHOW_CREATOR,
                true,
                false);

        bindSwitch(R.id.prefMemoryHighQuality,
                "High Quality Uploads",
                "Prefer clearer memory photos when uploading.",
                KEY_HIGH_QUALITY_UPLOADS,
                true,
                false);

        MotionUtils.revealStaggered(new View[]{
                findViewById(R.id.memoriesSettingsHeader),
                findViewById(R.id.prefMemoryActivityAlerts),
                findViewById(R.id.prefMemoryAlbumAnimations),
                findViewById(R.id.prefMemoryCreatorLabels),
                findViewById(R.id.prefMemoryHighQuality)
        }, 100, 34);
    }

    private void bindSwitch(int rowId, String title, String description, String key, boolean defaultValue, boolean notificationPreference) {
        View row = findViewById(rowId);
        TextView titleView = row.findViewById(R.id.prefTitle);
        TextView descriptionView = row.findViewById(R.id.prefDescription);
        SwitchCompat switchView = row.findViewById(R.id.prefSwitch);

        titleView.setText(title);
        descriptionView.setText(description);
        switchView.setChecked(notificationPreference
                ? NotificationPreferences.isEnabled(this, key)
                : prefs().getBoolean(key, defaultValue));
        switchView.setThumbTintList(AppearanceManager.accentTint(this));
        switchView.setTrackTintList(AppearanceManager.accentTint(this));
        switchView.setOnCheckedChangeListener((buttonView, checked) -> {
            if (notificationPreference) {
                NotificationPreferences.setEnabled(this, key, checked);
            } else {
                prefs().edit().putBoolean(key, checked).apply();
            }
        });

        row.setOnClickListener(v -> switchView.setChecked(!switchView.isChecked()));
        MotionUtils.addPressScale(row);
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    @Override
    public void finish() {
        super.finish();
        MotionUtils.applyBackTransition(this);
    }
}
