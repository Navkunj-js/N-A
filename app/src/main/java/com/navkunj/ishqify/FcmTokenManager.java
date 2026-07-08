package com.navkunj.ishqify;

import android.content.Context;
import android.util.Log;

import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.HashMap;
import java.util.Map;

public final class FcmTokenManager {

    private static final String TAG = "FcmTokenManager";

    private FcmTokenManager() {
    }

    public static void syncToken(Context context) {
        Context appContext = context.getApplicationContext();
        String user = AppIdentity.getUser(appContext);
        if (!AppIdentity.isValidUser(user)) {
            return;
        }

        FirebaseMessaging.getInstance().getToken()
                .addOnSuccessListener(token -> saveToken(appContext, token))
                .addOnFailureListener(error -> Log.w(TAG, "FCM token fetch failed", error));
    }

    public static void saveToken(Context context, String token) {
        if (token == null || token.trim().isEmpty()) {
            return;
        }

        Context appContext = context.getApplicationContext();
        String user = AppIdentity.getUser(appContext);
        if (!AppIdentity.isValidUser(user)) {
            return;
        }

        String roomId = ChatSession.getRoomId(appContext);
        if (roomId == null || roomId.isEmpty()) {
            roomId = ChatSession.getSharedRoomId();
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("user", user);
        payload.put("token", token);
        payload.put("updatedAt", System.currentTimeMillis());

        FirebaseDatabase.getInstance()
                .getReference("rooms")
                .child(roomId)
                .child("fcmTokens")
                .child(DeviceIdentity.getOrCreate(appContext))
                .setValue(payload)
                .addOnFailureListener(error -> Log.w(TAG, "FCM token save failed", error));
    }
}
