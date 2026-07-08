package com.navkunj.ishqify;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

public class SoulFirebaseMessagingService extends FirebaseMessagingService {

    private static final String TYPE_CHAT = "chat_message";
    private static final String TYPE_CHAT_SUPABASE = "chat";
    private static final String TYPE_MEMORY = "memory_activity";
    private static final String TYPE_MEMORY_SUPABASE = "memories";
    private static final String TYPE_WAITING = "waiting_for_you";
    private static final String TYPE_ROMANTIC = "romantic";

    @Override
    public void onNewToken(String token) {
        super.onNewToken(token);
        FcmTokenManager.saveToken(this, token);
    }

    @Override
    public void onMessageReceived(RemoteMessage message) {
        super.onMessageReceived(message);
        Map<String, String> data = message.getData();
        String type = data.get("type");

        if (TYPE_CHAT.equals(type) || TYPE_CHAT_SUPABASE.equals(type)) {
            if (!NotificationPreferences.isChatEnabled(this)) return;
            int unread = UnreadMessageStore.getCount(this) + 1;
            UnreadMessageStore.setCount(this, unread);
            String sender = resolveSender(data);
            SoulNotificationHelper.showChatNotification(this, sender,
                    resolveNotificationTitle(message, data),
                    resolveNotificationBody(message, data));
            return;
        }

        if (TYPE_MEMORY.equals(type) || TYPE_MEMORY_SUPABASE.equals(type)) {
            if (!NotificationPreferences.isActivityEnabled(this)) return;
            UnreadMemoryStore.increment(this);
            String action = data.get("action");
            String sender = resolveSender(data);
            SoulNotificationHelper.showMemoryNotification(this, action == null ? "updated" : action,
                    sender);
            return;
        }

        if (TYPE_WAITING.equals(type)) {
            if (!NotificationPreferences.isRomanticEnabled(this)) return;
            String waitingPartner = data.get("waitingPartner");
            SoulNotificationHelper.showWaitingNotification(this,
                    waitingPartner == null ? "Your partner" : waitingPartner);
            return;
        }

        if (TYPE_ROMANTIC.equals(type)) {
            if (!NotificationPreferences.isRomanticEnabled(this)) return;
            String title = data.get("title");
            String body = data.get("body");
            SoulNotificationHelper.showRelationshipNotification(this,
                    title == null ? "N&A" : title,
                    body == null ? "A little love note is waiting for you." : body);
        }
    }

    private String resolveSender(Map<String, String> data) {
        String sender = data.get("senderName");
        if (!AppIdentity.isValidUser(sender)) {
            sender = data.get("sender");
        }
        if (!AppIdentity.isValidUser(sender)) {
            String recipient = data.get("recipient");
            if (AppIdentity.isValidUser(recipient)) {
                sender = AppIdentity.getPartner(recipient);
            }
        }
        if (!AppIdentity.isValidUser(sender)) {
            String currentUser = AppIdentity.getUser(this);
            sender = AppIdentity.isValidUser(currentUser) ? AppIdentity.getPartner(currentUser) : "Nav";
        }
        return sender;
    }

    private String resolveNotificationTitle(RemoteMessage message, Map<String, String> data) {
        String title = data.get("title");
        if (title == null || title.trim().isEmpty()) {
            RemoteMessage.Notification notification = message.getNotification();
            title = notification == null ? null : notification.getTitle();
        }
        return title;
    }

    private String resolveNotificationBody(RemoteMessage message, Map<String, String> data) {
        String body = data.get("body");
        if (body == null || body.trim().isEmpty()) {
            RemoteMessage.Notification notification = message.getNotification();
            body = notification == null ? null : notification.getBody();
        }
        return body;
    }
}
