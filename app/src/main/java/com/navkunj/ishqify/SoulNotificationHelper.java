package com.navkunj.ishqify;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;

public final class SoulNotificationHelper {

    public static final String CHANNEL_CHAT = "soulsync_chat";
    public static final String CHANNEL_MEMORIES = "soulsync_memories";
    public static final String CHANNEL_RELATIONSHIP = "soulsync_relationship";

    private SoulNotificationHelper() {
    }

    public static boolean canNotify(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static void showTestNotification(Context context) {
        showInformationalNotification(
                context,
                CHANNEL_RELATIONSHIP,
                "N&A test",
                "Notifications are ready for your love story.",
                7001,
                NotificationPreferences.isSoundEnabled(context),
                true
        );
    }

    public static void showRelationshipNotification(Context context, String title, String message) {
        showInformationalNotification(
                context,
                CHANNEL_RELATIONSHIP,
                title,
                message,
                (int) (System.currentTimeMillis() % 100000),
                NotificationPreferences.isSoundEnabled(context),
                true
        );
    }

    public static void showChatNotification(Context context, String senderName, String message) {
        if (!NotificationPreferences.isChatEnabled(context)) {
            return;
        }
        String sender = normalizePartnerName(context, senderName);
        showChatNotification(context, sender, chatTitle(sender), chatBody(sender));
    }

    public static void showChatNotification(Context context, String senderName, String title, String body) {
        if (!NotificationPreferences.isChatEnabled(context)) {
            return;
        }
        String sender = normalizePartnerName(context, senderName);
        showScreenNotification(
                context,
                CHANNEL_CHAT,
                isBlank(title) ? chatTitle(sender) : title,
                isBlank(body) ? chatBody(sender) : body,
                ChatActivity.class,
                7101,
                NotificationPreferences.isSoundEnabled(context),
                true
        );
    }

    public static void showMemoryNotification(Context context, String type, String title) {
        if (!NotificationPreferences.isActivityEnabled(context)) {
            return;
        }
        String sender = normalizePartnerName(context, title);

        showScreenNotification(
                context,
                CHANNEL_MEMORIES,
                sender + " Added A Memory \uD83D\uDCF8\u2764",
                "Nav".equals(sender)
                        ? "New memory dekho na Anu \u2728"
                        : "New memory dekho na Nav \u2728",
                MemoriesActivity.class,
                7201,
                NotificationPreferences.isSoundEnabled(context),
                true
        );
    }

    public static void showWaitingNotification(Context context, String waitingPartnerName) {
        if (!NotificationPreferences.isRomanticEnabled(context)) {
            return;
        }

        showScreenNotification(
                context,
                CHANNEL_CHAT,
                waitingPartnerName + " is waiting for you \u2764",
                "Open N&A to continue your chat",
                ChatActivity.class,
                7301,
                NotificationPreferences.isSoundEnabled(context),
                true
        );
    }

    public static void showScreenNotification(Context context,
                                              String channelId,
                                              String title,
                                              String message,
                                              Class<?> target,
                                              int notificationId,
                                              boolean sound,
                                              boolean vibration) {
        Context appContext = context.getApplicationContext();
        if (!canNotify(appContext)) {
            return;
        }

        createChannels(appContext);
        Intent intent = new Intent(appContext, target);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                appContext,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = baseBuilder(appContext, channelId, title, message, sound, vibration)
                .setContentIntent(pendingIntent);

        notify(appContext, notificationId, builder);
    }

    public static void showInformationalNotification(Context context,
                                                     String channelId,
                                                     String title,
                                                     String message,
                                                     int notificationId,
                                                     boolean sound,
                                                     boolean vibration) {
        Context appContext = context.getApplicationContext();
        if (!canNotify(appContext)) {
            return;
        }

        createChannels(appContext);
        NotificationCompat.Builder builder = baseBuilder(appContext, channelId, title, message, sound, vibration);

        notify(appContext, notificationId, builder);
    }

    private static NotificationCompat.Builder baseBuilder(Context appContext,
                                                          String channelId,
                                                          String title,
                                                          String message,
                                                          boolean sound,
                                                          boolean vibration) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(appContext, channelId)
                .setSmallIcon(R.drawable.ic_stat_soulsync)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);
        if (CHANNEL_CHAT.equals(channelId)) {
            builder.setNumber(Math.max(1, UnreadMessageStore.getCount(appContext)));
        } else if (CHANNEL_MEMORIES.equals(channelId)) {
            builder.setNumber(Math.max(1, UnreadMemoryStore.getCount(appContext)));
        }

        if (!sound) {
            builder.setSilent(true);
        }
        if (!vibration) {
            builder.setVibrate(new long[]{0L});
        } else {
            builder.setDefaults(Notification.DEFAULT_VIBRATE);
        }
        return builder;
    }

    private static String normalizePartnerName(Context context, String value) {
        if ("Nav".equals(value) || "Anu".equals(value)) {
            return value;
        }
        String currentUser = AppIdentity.getUser(context);
        if (AppIdentity.isValidUser(currentUser)) {
            return AppIdentity.getPartner(currentUser);
        }
        return "Nav";
    }

    private static String chatTitle(String sender) {
        return "New Message From " + sender + " \u2764";
    }

    private static String chatBody(String sender) {
        return "Nav".equals(sender)
                ? "Nav se baat kar lo madam ji \uD83D\uDC8C"
                : "Anu ka message aaya hai, dekh lo na \uD83D\uDE0A";
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static void notify(Context appContext, int notificationId, NotificationCompat.Builder builder) {
        NotificationManager manager =
                (NotificationManager) appContext.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(notificationId, builder.build());
        }
    }

    public static void createChannels(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }

        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }

        createChannel(manager, CHANNEL_CHAT, "Chat notifications", "New messages from your partner.");
        createChannel(manager, CHANNEL_MEMORIES, "Memory notifications", "New, updated, and deleted shared memories.");
        createChannel(manager, CHANNEL_RELATIONSHIP, "Relationship notifications", "Romantic quotes and couple reminders.");
    }

    private static void createChannel(NotificationManager manager,
                                      String id,
                                      String name,
                                      String description) {
        if (manager.getNotificationChannel(id) != null) {
            return;
        }

        NotificationChannel channel = new NotificationChannel(
                id,
                name,
                NotificationManager.IMPORTANCE_DEFAULT
        );
        channel.setDescription(description);
        manager.createNotificationChannel(channel);
    }
}
