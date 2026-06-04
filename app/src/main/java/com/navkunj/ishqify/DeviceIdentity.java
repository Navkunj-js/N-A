package com.navkunj.ishqify;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.UUID;

public final class DeviceIdentity {

    private static final String PREFS_NAME = "soulsync_device";
    private static final String KEY_DEVICE_ID = "device_id";

    private DeviceIdentity() {
    }

    public static String getOrCreate(Context context) {
        SharedPreferences preferences =
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String deviceId = preferences.getString(KEY_DEVICE_ID, "");
        if (!deviceId.isEmpty()) {
            return deviceId;
        }

        deviceId = UUID.randomUUID().toString();
        preferences.edit().putString(KEY_DEVICE_ID, deviceId).apply();
        return deviceId;
    }
}
