package com.navkunj.ishqify;

import android.content.Context;

import com.google.firebase.database.FirebaseDatabase;

public final class SharedRoomMembership {

    private SharedRoomMembership() {
    }

    public static void ensure(Context context) {
        Context appContext = context.getApplicationContext();
        String user = AppIdentity.getUser(appContext);
        if (!AppIdentity.isValidUser(user)) return;

        ChatSession.startSharedRoom(appContext, user);
        FirebaseDatabase.getInstance()
                .getReference("rooms")
                .child(ChatSession.getSharedRoomId())
                .child("members")
                .child(DeviceIdentity.getOrCreate(appContext))
                .setValue(user);
    }
}
