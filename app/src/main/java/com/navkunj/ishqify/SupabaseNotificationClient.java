package com.navkunj.ishqify;

import android.content.Context;
import android.util.Log;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public final class SupabaseNotificationClient {

    private static final String TAG = "SupabaseNotifications";
    private static final String FUNCTION_URL =
            "https://vxmjwdzeubdbkvqdegsr.functions.supabase.co/soulsync-notifications";

    private SupabaseNotificationClient() {
    }

    public static void sendNewMessage(Context context, String roomId) {
        String sender = AppIdentity.getUser(context);
        if (!AppIdentity.isValidUser(sender)) return;

        post(buildBasePayload("new_message", roomId, sender));
    }

    public static void sendMemoryUpdate(Context context, String roomId) {
        String sender = AppIdentity.getUser(context);
        if (!AppIdentity.isValidUser(sender)) return;

        post(buildBasePayload("memory_update", roomId, sender));
    }

    public static void sendWaitingForYou(Context context, String roomId, String sender, String recipient) {
        if (!AppIdentity.isValidUser(sender) || !AppIdentity.isValidUser(recipient)) return;

        try {
            JSONObject payload = buildBasePayload("waiting_for_you", roomId, sender);
            payload.put("recipient", recipient);
            post(payload);
        } catch (Exception error) {
            Log.w(TAG, "Waiting payload build failed", error);
        }
    }

    private static JSONObject buildBasePayload(String type, String roomId, String sender) {
        JSONObject payload = new JSONObject();
        try {
            payload.put("type", type);
            payload.put("roomId", roomId);
            payload.put("sender", sender);
        } catch (Exception error) {
            Log.w(TAG, "Payload build failed", error);
        }
        return payload;
    }

    private static void post(JSONObject payload) {
        if (payload == null) return;

        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(FUNCTION_URL);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(12_000);
                connection.setReadTimeout(12_000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");

                byte[] body = payload.toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream outputStream = connection.getOutputStream()) {
                    outputStream.write(body);
                }

                int responseCode = connection.getResponseCode();
                if (responseCode < 200 || responseCode >= 300) {
                    Log.w(TAG, "Supabase notification failed: HTTP " + responseCode);
                }
            } catch (Exception error) {
                Log.w(TAG, "Supabase notification request failed", error);
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        }).start();
    }
}
