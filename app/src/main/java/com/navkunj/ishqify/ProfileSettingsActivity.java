package com.navkunj.ishqify;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

public class ProfileSettingsActivity extends AppCompatActivity {

    private final Map<String, PreviewCard> cards = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_settings);
        MotionUtils.applyScreenTransition(this);

        findViewById(R.id.btnBackProfile).setOnClickListener(v -> finish());
        MotionUtils.addPressScale(findViewById(R.id.btnBackProfile));

        setupCard(AppIdentity.NAV, findViewById(R.id.cardNavProfile));
        setupCard(AppIdentity.ANU, findViewById(R.id.cardAnuProfile));
        SharedProfileManager.ensureDefaults();
        MotionUtils.revealStaggered(new View[]{
                findViewById(R.id.profileHeader),
                findViewById(R.id.cardNavProfile),
                findViewById(R.id.cardAnuProfile)
        }, 110, 45);
    }

    private void setupCard(String role, View root) {
        PreviewCard card = new PreviewCard(root);
        cards.put(role, card);
        card.title.setText(role + " Profile");
        card.name.setText(role);
        card.photo.setImageResource(AppIdentity.NAV.equals(role) ? R.drawable.boy : R.drawable.girl);
        root.setOnClickListener(v -> {
            Intent intent = new Intent(this, ProfileDetailActivity.class);
            intent.putExtra(ProfileDetailActivity.EXTRA_ROLE, role);
            startActivity(intent);
            MotionUtils.applyScreenTransition(this);
        });
        MotionUtils.addPressScale(root);

        SharedProfileManager.profileRef(role).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                SharedProfileManager.Profile profile = SharedProfileManager.fromSnapshot(role, snapshot);
                bindCard(role, profile);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }

    private void bindCard(String role, SharedProfileManager.Profile profile) {
        PreviewCard card = cards.get(role);
        if (card == null || profile == null) return;
        card.name.setText(profile.displayName);
        card.note.setText("Tap to edit profile picture, name, and font style");
        applyFontStyle(card.name, profile.fontStyle);
        SharedProfileManager.loadAvatar(this, card.photo, profile);
    }

    private void applyFontStyle(TextView textView, String fontStyle) {
        if ("Romantic".equals(fontStyle)) textView.setTypeface(android.graphics.Typeface.create("cursive", android.graphics.Typeface.NORMAL));
        else if ("Elegant".equals(fontStyle)) textView.setTypeface(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD);
        else if ("Soft".equals(fontStyle)) textView.setTypeface(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.ITALIC);
        else textView.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.NORMAL);
    }

    @Override
    public void finish() {
        super.finish();
        MotionUtils.applyBackTransition(this);
    }

    private static final class PreviewCard {
        final ImageView photo;
        final TextView title;
        final TextView name;
        final TextView note;

        PreviewCard(View root) {
            photo = root.findViewById(R.id.profilePreviewPhoto);
            title = root.findViewById(R.id.profilePreviewTitle);
            name = root.findViewById(R.id.profilePreviewName);
            note = root.findViewById(R.id.profilePreviewNote);
        }
    }
}
