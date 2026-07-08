package com.navkunj.ishqify;

import android.content.Context;

import com.google.firebase.database.FirebaseDatabase;

public final class PresenceManager {

    private PresenceManager() {
    }

    public static void updateNow(Context context) {
        Context appContext = context.getApplicationContext();
        String user = AppIdentity.getUser(appContext);
        if (!AppIdentity.isValidUser(user)) return;

        String roomId = ChatSession.getRoomId(appContext);
        if (roomId == null || roomId.isEmpty()) {
            roomId = ChatSession.getSharedRoomId();
        }

        FirebaseDatabase.getInstance()
                .getReference("rooms")
                .child(roomId)
                .child("presence")
                .child(user)
                .setValue(System.currentTimeMillis());
    }
}
