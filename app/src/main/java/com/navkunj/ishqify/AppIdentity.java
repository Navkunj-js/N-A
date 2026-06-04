package com.navkunj.ishqify;

import android.content.Context;
import android.content.SharedPreferences;

public final class AppIdentity {

    public static final String ANU = "Anu";
    public static final String NAV = "Nav";

    private static final String PREFS = "ishqify_identity";
    private static final String KEY_USER = "current_user";

    private AppIdentity() {
    }

    public static void saveUser(Context context, String user) {
        prefs(context).edit().putString(KEY_USER, user).apply();
    }

    public static String getUser(Context context) {
        return prefs(context).getString(KEY_USER, null);
    }

    public static String getPartner(String user) {
        return ANU.equals(user) ? NAV : ANU;
    }

    public static boolean hasUser(Context context) {
        return getUser(context) != null;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
