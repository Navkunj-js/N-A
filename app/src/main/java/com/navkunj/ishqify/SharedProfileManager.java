package com.navkunj.ishqify;

import android.app.Activity;
import android.content.Context;
import android.os.Build;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public final class SharedProfileManager {

    public interface ProfileCallback {
        void onProfile(Profile profile);
    }

    public interface SaveCallback {
        void onComplete(boolean success, String message);
    }

    public static final class Profile {
        public final String role;
        public final String displayName;
        public final String photoUrl;
        public final String fontStyle;
        public final String bio;

        Profile(String role, String displayName, String photoUrl, String fontStyle, String bio) {
            this.role = role;
            this.displayName = displayName == null || displayName.trim().isEmpty() ? role : displayName;
            this.photoUrl = photoUrl == null ? "" : photoUrl;
            this.fontStyle = fontStyle == null || fontStyle.trim().isEmpty() ? "Default" : fontStyle;
            this.bio = bio == null ? "" : bio;
        }
    }

    private SharedProfileManager() {
    }

    public static DatabaseReference profileRef(String role) {
        return FirebaseDatabase.getInstance().getReference("profiles").child(role);
    }

    public static void ensureDefaults() {
        ensureDefault(AppIdentity.NAV);
        ensureDefault(AppIdentity.ANU);
    }

    public static void ensureDefault(String role) {
        profileRef(role).get().addOnSuccessListener(snapshot -> {
            if (!snapshot.exists()) updateProfile(role, role, "", "Default", "");
        });
    }

    public static void updateProfile(String role, String displayName, String photoUrl, String fontStyle, String bio) {
        updateProfile(role, displayName, photoUrl, fontStyle, bio, null);
    }

    public static void updateProfile(String role, String displayName, String photoUrl, String fontStyle, String bio, SaveCallback callback) {
        Map<String, Object> values = new HashMap<>();
        values.put("displayName", displayName == null || displayName.trim().isEmpty() ? role : displayName.trim());
        values.put("photoUrl", photoUrl == null ? "" : photoUrl);
        values.put("fontStyle", fontStyle == null || fontStyle.trim().isEmpty() ? "Default" : fontStyle);
        values.put("bio", bio == null ? "" : bio.trim());
        values.put("updatedAt", System.currentTimeMillis());
        profileRef(role).updateChildren(values, (error, ref) -> {
            if (callback == null) return;
            if (error == null) callback.onComplete(true, "Saved");
            else callback.onComplete(false, error.getMessage());
        });
    }

    public static Profile fromSnapshot(String role, DataSnapshot snapshot) {
        return new Profile(
                role,
                snapshot.child("displayName").getValue(String.class),
                snapshot.child("photoUrl").getValue(String.class),
                snapshot.child("fontStyle").getValue(String.class),
                snapshot.child("bio").getValue(String.class));
    }

    public static void loadAvatar(Context context, ImageView imageView, Profile profile) {
        if (imageView == null || profile == null) return;
        int fallback = AppIdentity.NAV.equals(profile.role) ? R.drawable.boy : R.drawable.girl;
        if (context instanceof Activity) {
            Activity activity = (Activity) context;
            if (activity.isFinishing() || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && activity.isDestroyed())) {
                return;
            }
        }
        if (profile.photoUrl.isEmpty()) {
            imageView.setImageResource(fallback);
            return;
        }
        Glide.with(context).load(profile.photoUrl).placeholder(fallback).error(fallback).circleCrop().into(imageView);
    }
}
