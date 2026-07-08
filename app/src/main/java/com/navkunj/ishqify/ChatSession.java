package com.navkunj.ishqify;

import android.content.Context;
import android.content.SharedPreferences;

public final class ChatSession {

    private static final String PREFS_NAME = "soulsync_chat_session";
    private static final String KEY_ROOM_ID = "room_id";
    private static final String KEY_DISPLAY_NAME = "display_name";
    private static final String SHARED_ROOM_ID = "fb9f7b77dcb3225b3f4af0f80d9ad2bcc39b8a9bb6a4cedade7b199351204a6d";

    private ChatSession() {
    }

    public static void save(Context context, String roomId, String displayName) {
        preferences(context).edit()
                .putString(KEY_ROOM_ID, roomId)
                .putString(KEY_DISPLAY_NAME, displayName)
                .apply();
    }

    public static void startSharedRoom(Context context, String displayName) {
        save(context, SHARED_ROOM_ID, displayName);
    }

    public static String getSharedRoomId() {
        return SHARED_ROOM_ID;
    }

    public static String getRoomId(Context context) {
        String roomId = preferences(context).getString(KEY_ROOM_ID, "");
        return roomId == null || roomId.isEmpty() ? SHARED_ROOM_ID : roomId;
    }

    public static String getDisplayName(Context context) {
        String savedName = preferences(context).getString(KEY_DISPLAY_NAME, "");
        if (AppIdentity.isValidUser(savedName)) {
            return savedName;
        }
        String currentUser = AppIdentity.getUser(context);
        return AppIdentity.isValidUser(currentUser) ? currentUser : "Partner";
    }

    public static boolean isPaired(Context context) {
        return !getRoomId(context).isEmpty();
    }

    public static void clear(Context context) {
        preferences(context).edit().clear().apply();
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
