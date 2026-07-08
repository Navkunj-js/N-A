package com.navkunj.ishqify;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

public class ProfileDetailActivity extends AppCompatActivity {

    public static final String EXTRA_ROLE = "profile_role";

    private String role;
    private SharedProfileManager.Profile latestProfile;
    private TextView statusText;
    private ProfileEditor editor;

    private final ActivityResultLauncher<String[]> imagePicker =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) uploadProfilePhoto(uri);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_detail);
        MotionUtils.applyScreenTransition(this);

        role = getIntent().getStringExtra(EXTRA_ROLE);
        if (!AppIdentity.isValidUser(role)) role = AppIdentity.NAV;

        statusText = findViewById(R.id.profileDetailStatus);
        ((TextView) findViewById(R.id.profileDetailTitle)).setText(role + " Profile Settings");
        findViewById(R.id.btnBackProfileDetail).setOnClickListener(v -> finish());
        MotionUtils.addPressScale(findViewById(R.id.btnBackProfileDetail));

        editor = new ProfileEditor(findViewById(R.id.profileEditorCard));
        setupEditor();
        listenForProfile();
    }

    private void setupEditor() {
        editor.roleTitle.setText(role + " Profile");
        editor.photo.setImageResource(AppIdentity.NAV.equals(role) ? R.drawable.boy : R.drawable.girl);
        editor.saveButton.setText("Save " + role + " Profile");
        AppearanceManager.applyAccentBackground(this, editor.saveButton);
        MotionUtils.addPressScale(editor.saveButton);
        MotionUtils.addPressScale(editor.photo);

        String[] fonts = {"Default", "Romantic", "Elegant", "Soft"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, fonts);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        editor.fontSpinner.setAdapter(adapter);

        editor.photo.setOnClickListener(v -> imagePicker.launch(new String[]{"image/*"}));
        editor.saveButton.setOnClickListener(v -> saveProfile());
        MotionUtils.revealStaggered(new View[]{findViewById(R.id.profileDetailHeader), findViewById(R.id.profileEditorCard)}, 120, 50);
    }

    private void listenForProfile() {
        SharedProfileManager.profileRef(role).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                latestProfile = SharedProfileManager.fromSnapshot(role, snapshot);
                bindProfile(latestProfile);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                setStatus(error.getMessage());
            }
        });
    }

    private void bindProfile(SharedProfileManager.Profile profile) {
        if (profile == null) return;
        if (!editor.nameInput.hasFocus()) editor.nameInput.setText(profile.displayName);
        setSpinnerValue(editor.fontSpinner, profile.fontStyle);
        applyFontStyle(editor.nameInput, profile.fontStyle);
        SharedProfileManager.loadAvatar(this, editor.photo, profile);
    }

    private void saveProfile() {
        String photoUrl = latestProfile == null ? "" : latestProfile.photoUrl;
        String fontStyle = String.valueOf(editor.fontSpinner.getSelectedItem());
        SharedProfileManager.updateProfile(role,
                editor.nameInput.getText().toString(),
                photoUrl,
                fontStyle,
                latestProfile == null ? "" : latestProfile.bio,
                (success, message) -> runOnUiThread(() -> {
                    if (success) setStatus(role + " profile saved");
                    else setStatus("Save failed: " + message);
                }));
    }

    private void uploadProfilePhoto(Uri uri) {
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) {
        }

        setStatus("Uploading " + role + " photo...");
        editor.uploadHint.setText("Uploading...");
        editor.photo.setAlpha(0.55f);
        CloudinaryUploader.uploadImage(this, uri, "soulsync/profiles/" + role, new CloudinaryUploader.Callback() {
            @Override
            public void onSuccess(String secureUrl) {
                runOnUiThread(() -> {
                    String name = latestProfile == null ? role : latestProfile.displayName;
                    String font = latestProfile == null ? "Default" : latestProfile.fontStyle;
                    String bio = latestProfile == null ? "" : latestProfile.bio;
                    SharedProfileManager.updateProfile(role, name, secureUrl, font, bio,
                            (success, message) -> runOnUiThread(() -> {
                                editor.photo.setAlpha(1f);
                                editor.uploadHint.setText("Tap photo to change");
                                if (success) setStatus(role + " photo updated");
                                else setStatus("Photo save failed: " + message);
                            }));
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    editor.photo.setAlpha(1f);
                    editor.uploadHint.setText("Tap photo to change");
                    setStatus("Upload failed: " + message);
                });
            }
        });
    }

    private void setSpinnerValue(Spinner spinner, String value) {
        if (spinner == null || value == null) return;
        for (int i = 0; i < spinner.getCount(); i++) {
            if (value.equals(spinner.getItemAtPosition(i))) {
                spinner.setSelection(i);
                return;
            }
        }
    }

    private void applyFontStyle(TextView textView, String fontStyle) {
        if ("Romantic".equals(fontStyle)) textView.setTypeface(android.graphics.Typeface.create("cursive", android.graphics.Typeface.NORMAL));
        else if ("Elegant".equals(fontStyle)) textView.setTypeface(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD);
        else if ("Soft".equals(fontStyle)) textView.setTypeface(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.ITALIC);
        else textView.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.NORMAL);
    }

    private void setStatus(String message) {
        if (statusText != null) statusText.setText(message);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void finish() {
        super.finish();
        MotionUtils.applyBackTransition(this);
    }

    private static final class ProfileEditor {
        final ImageView photo;
        final TextView roleTitle;
        final TextView uploadHint;
        final EditText nameInput;
        final Spinner fontSpinner;
        final TextView saveButton;

        ProfileEditor(View root) {
            photo = root.findViewById(R.id.profilePhoto);
            roleTitle = root.findViewById(R.id.profileRoleTitle);
            uploadHint = root.findViewById(R.id.profileUploadHint);
            nameInput = root.findViewById(R.id.profileNameInput);
            fontSpinner = root.findViewById(R.id.profileFontSpinner);
            saveButton = root.findViewById(R.id.profileSaveButton);
        }
    }
}
