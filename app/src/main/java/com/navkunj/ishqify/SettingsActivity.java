package com.navkunj.ishqify;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class SettingsActivity extends AppCompatActivity {

    private String currentUser;
    private ImageView settingsAvatar;
    private TextView settingsTitle;
    private TextView settingsSubtitle;
    private DatabaseReference profileReference;
    private ValueEventListener profileListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        MotionUtils.applyScreenTransition(this);

        currentUser = AppIdentity.getUser(this);
        if (!AppIdentity.isValidUser(currentUser)) {
            openIdentityScreen();
            return;
        }

        bindHeader();
        bindPersonalizationDashboard();
        bindRows();
        runEntranceAnimation();
    }

    private void bindPersonalizationDashboard() {
        AppearanceManager.Palette palette = AppearanceManager.palette(this);
        TextView themeChip = findViewById(R.id.currentThemeChip);
        TextView themeName = findViewById(R.id.currentThemeName);
        ImageView wallpaperPreview = findViewById(R.id.currentWallpaperPreview);
        TextView wallpaperName = findViewById(R.id.currentWallpaperName);

        AppearanceManager.applyAccentBackground(this, themeChip, 18);
        themeName.setText("Current Theme: " + palette.label);

        String wallpaper = AppearancePreferences.getGlobalWallpaper(this);
        wallpaperPreview.setImageResource(AppearanceManager.wallpaperRes(this, wallpaper));
        wallpaperName.setText("Current Wallpaper: " + AppearanceManager.wallpaperLabel(wallpaper));
    }

    private void bindHeader() {
        ImageView backButton = findViewById(R.id.btnBackSettings);
        settingsAvatar = findViewById(R.id.settingsAvatar);
        settingsTitle = findViewById(R.id.settingsUserTitle);
        settingsSubtitle = findViewById(R.id.settingsUserSubtitle);

        backButton.setOnClickListener(v -> finish());
        MotionUtils.addPressScale(backButton);
        settingsAvatar.setImageResource(AppIdentity.NAV.equals(currentUser) ? R.drawable.boy : R.drawable.girl);
        settingsTitle.setText(currentUser + "'s Settings");
        settingsSubtitle.setText("Signed in as " + currentUser + " | Shared room active");
        profileReference = SharedProfileManager.profileRef(currentUser);
        profileListener = new ValueEventListener() {
            @Override
            public void onDataChange(@androidx.annotation.NonNull DataSnapshot snapshot) {
                if (isFinishing() || (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.JELLY_BEAN_MR1 && isDestroyed())) {
                    return;
                }
                SharedProfileManager.Profile profile = SharedProfileManager.fromSnapshot(currentUser, snapshot);
                settingsTitle.setText(profile.displayName + "'s Settings");
                SharedProfileManager.loadAvatar(SettingsActivity.this, settingsAvatar, profile);
            }

            @Override
            public void onCancelled(@androidx.annotation.NonNull DatabaseError error) {
            }
        };
        profileReference.addValueEventListener(profileListener);
    }

    private void bindRows() {
        bindAction(R.id.rowProfile, "P", "Profile", "Shared names, photos, and profile style",
                () -> startActivity(new Intent(this, ProfileSettingsActivity.class)));
        bindAction(R.id.rowNotifications, "N", "Notifications", "Message, memory, and love alerts",
                () -> startActivity(new Intent(this, NotificationSettingsActivity.class)));
        bindAction(R.id.rowTheme, "T", "Theme & Appearance", "Colors, wallpapers, and personalization",
                () -> startActivity(new Intent(this, AppearanceActivity.class)));
        bindAction(R.id.rowMemories, "M", "Memories", "Memory display, activity alerts and album preferences",
                () -> startActivity(new Intent(this, MemoriesSettingsActivity.class)));
        bindAction(R.id.rowChatSettings, "C", "Chat Settings", "Typing, media, wallpapers and message preferences",
                () -> startActivity(new Intent(this, ChatSettingsActivity.class)));
        bindAction(R.id.rowAbout, "i", "About", "Open the hidden creator vault",
                () -> startActivity(new Intent(this, AboutActivity.class)));

        View logout = findViewById(R.id.rowLogout);
        fillRow(logout, "×", "Logout", "Sign out only on this device");
        logout.setOnClickListener(v -> confirmLogout());
        MotionUtils.addPressScale(logout);
    }

    private void bindPlaceholder(int rowId, String icon, String title, String subtitle, String message) {
        View row = findViewById(rowId);
        fillRow(row, icon, title, subtitle);
        row.setOnClickListener(v -> Toast.makeText(this, message, Toast.LENGTH_SHORT).show());
        MotionUtils.addPressScale(row);
    }

    private void bindAction(int rowId, String icon, String title, String subtitle, Runnable action) {
        View row = findViewById(rowId);
        fillRow(row, icon, title, subtitle);
        row.setOnClickListener(v -> action.run());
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
                findViewById(R.id.personalizationDashboard),
                findViewById(R.id.rowProfile),
                findViewById(R.id.rowNotifications),
                findViewById(R.id.rowTheme),
                findViewById(R.id.rowMemories),
                findViewById(R.id.rowChatSettings),
                findViewById(R.id.rowAbout),
                findViewById(R.id.rowLogout)
        };
        MotionUtils.revealStaggered(rows, 120, 45);
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle("Logout?")
                .setMessage("This only logs out this device. Chats, memories, and Firebase data will stay safe.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Logout", (dialog, which) -> logout())
                .show();
    }

    private void logout() {
        LoveNotificationScheduler.cancel(this);
        AppIdentity.logout(this);
        ChatSession.clear(this);
        openIdentityScreen();
    }

    private void openIdentityScreen() {
        Intent intent = new Intent(this, IdentityActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    public void finish() {
        super.finish();
        MotionUtils.applyBackTransition(this);
    }

    @Override
    protected void onDestroy() {
        if (profileReference != null && profileListener != null) {
            profileReference.removeEventListener(profileListener);
        }
        super.onDestroy();
    }
}
