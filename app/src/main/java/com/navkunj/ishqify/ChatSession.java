package com.navkunj.ishqify;

import android.content.Context;
import android.content.SharedPreferences;

public final class ChatSession {

    private static final String PREFS_NAME = "soulsync_chat_session";
    private static final String KEY_ROOM_ID = "room_id";
    private static final String KEY_DISPLAY_NAME = "display_name";

    private ChatSession() {
    }

    public static void save(Context context, String roomId, String displayName) {
        preferences(context).edit()
                .putString(KEY_ROOM_ID, roomId)
                .putString(KEY_DISPLAY_NAME, displayName)
                .apply();
    }

    public static String getRoomId(Context context) {
        return preferences(context).getString(KEY_ROOM_ID, "");
    }

    public static String getDisplayName(Context context) {
        return preferences(context).getString(KEY_DISPLAY_NAME, "Partner");
    }

    public static boolean isPaired(Context context) {
        return !getRoomId(context).isEmpty();
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
