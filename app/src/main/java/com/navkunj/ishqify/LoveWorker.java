package com.navkunj.ishqify;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class LoveWorker extends Worker {

    public LoveWorker(@NonNull Context context,
                      @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();

        if (!AppIdentity.ANU.equals(AppIdentity.getUser(context))) {
            return Result.success();
        }
        if (!NotificationPreferences.isRomanticEnabled(context)) {
            return Result.success();
        }

        List<String> messages = new ArrayList<>();
        messages.add("Anu, you are Nav's favorite little universe.");
        messages.add("A small reminder: Nav is thinking about you.");
        messages.add("Nav's heart just sent you a quiet little hug.");
        messages.add("Tiny relationship tip: save one soft moment from today and talk about it tonight.");
        messages.add("Love grows quietly when both people feel heard.");
        messages.add("Together, even ordinary days can become a beautiful story.");
        messages.add("Your bond is built one kind message, one smile, one memory at a time.");

        if (messages.isEmpty()) {
            return Result.success();
        }

        String randomMsg = messages.get(new Random().nextInt(messages.size()));
        SoulNotificationHelper.showRelationshipNotification(context, "From Nav", randomMsg);
        return Result.success();
    }
}
