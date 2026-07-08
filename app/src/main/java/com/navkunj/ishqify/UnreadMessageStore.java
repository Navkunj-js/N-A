package com.navkunj.ishqify;

import android.content.Context;
import android.content.SharedPreferences;

public final class UnreadMessageStore {

    private static final String PREFS = "ishqify_unread_messages";
    private static final String KEY_COUNT = "count";

    private UnreadMessageStore() {
    }

    public static int getCount(Context context) {
        return prefs(context).getInt(KEY_COUNT, 0);
    }

    public static void setCount(Context context, int count) {
        prefs(context).edit().putInt(KEY_COUNT, Math.max(0, count)).apply();
    }

    public static void clear(Context context) {
        setCount(context, 0);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
