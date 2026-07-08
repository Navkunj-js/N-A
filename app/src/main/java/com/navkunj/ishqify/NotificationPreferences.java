package com.navkunj.ishqify;

import android.content.Context;
import android.content.SharedPreferences;

public final class NotificationPreferences {

    public static final String CHAT_NOTIFICATIONS = "chat_notifications";
    public static final String ACTIVITY_NOTIFICATIONS = "activity_notifications";
    public static final String ROMANTIC_NOTIFICATIONS = "romantic_notifications";
    public static final String NOTIFICATION_SOUND = "notification_sound";

    // Backward-compatible aliases used by existing notification call sites.
    public static final String CHAT_NEW_MESSAGE = CHAT_NOTIFICATIONS;
    public static final String MEMORY_ADDED = ACTIVITY_NOTIFICATIONS;
    public static final String MEMORY_UPDATED = ACTIVITY_NOTIFICATIONS;
    public static final String MEMORY_DELETED = ACTIVITY_NOTIFICATIONS;

    private static final String PREFS = "ishqify_notification_preferences";

    private NotificationPreferences() {
    }

    public static boolean isEnabled(Context context, String key) {
        return prefs(context).getBoolean(key, true);
    }

    public static void setEnabled(Context context, String key, boolean enabled) {
        prefs(context).edit().putBoolean(key, enabled).apply();
        LoveNotificationScheduler.syncForCurrentUser(context);
    }

    public static boolean isChatEnabled(Context context) {
        return isEnabled(context, CHAT_NOTIFICATIONS);
    }

    public static boolean isActivityEnabled(Context context) {
        return isEnabled(context, ACTIVITY_NOTIFICATIONS);
    }

    public static boolean isRomanticEnabled(Context context) {
        return isEnabled(context, ROMANTIC_NOTIFICATIONS);
    }

    public static boolean isSoundEnabled(Context context) {
        return isEnabled(context, NOTIFICATION_SOUND);
    }

    public static boolean anyRelationshipNotificationEnabled(Context context) {
        return isRomanticEnabled(context);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
