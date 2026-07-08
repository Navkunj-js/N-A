package com.navkunj.ishqify;

import android.content.Context;

public final class NotificationRequestWriter {

    private NotificationRequestWriter() {
    }

    public static void requestChatPush(Context context, String roomId) {
        String sender = AppIdentity.getUser(context);
        if (!AppIdentity.isValidUser(sender)) return;
        SupabaseNotificationClient.sendNewMessage(context, roomId);
    }

    public static void requestMemoryPush(Context context, String roomId, String action, String title) {
        String sender = AppIdentity.getUser(context);
        if (!AppIdentity.isValidUser(sender)) return;
        SupabaseNotificationClient.sendMemoryUpdate(context, roomId);
    }

    public static void requestWaitingPush(Context context, String roomId, String offlinePartner, String waitingPartner) {
        SupabaseNotificationClient.sendWaitingForYou(context, roomId, waitingPartner, offlinePartner);
    }
}
