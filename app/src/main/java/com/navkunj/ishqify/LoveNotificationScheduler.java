package com.navkunj.ishqify;

import android.content.Context;

import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

public final class LoveNotificationScheduler {

    private static final String WORK_NAME = "anu_special_quote_notifications";
    private static final long REPEAT_MINUTES = 15L;

    private LoveNotificationScheduler() {
    }

    public static void syncForCurrentUser(Context context) {
        Context appContext = context.getApplicationContext();
        if (AppIdentity.ANU.equals(AppIdentity.getUser(appContext))
                && NotificationPreferences.anyRelationshipNotificationEnabled(appContext)) {
            schedule(appContext);
        } else {
            cancel(appContext);
        }
    }

    public static void schedule(Context context) {
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                LoveWorker.class,
                REPEAT_MINUTES,
                TimeUnit.MINUTES
        )
                .setInitialDelay(REPEAT_MINUTES, TimeUnit.MINUTES)
                .build();

        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniquePeriodicWork(
                        WORK_NAME,
                        ExistingPeriodicWorkPolicy.KEEP,
                        request
                );
    }

    public static void cancel(Context context) {
        WorkManager.getInstance(context.getApplicationContext())
                .cancelUniqueWork(WORK_NAME);
    }
}
