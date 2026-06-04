package com.navkunj.ishqify;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.Random;

public class LoveWorker extends Worker {

    public LoveWorker(@NonNull Context context,
                      @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {

        // Permission check
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (getApplicationContext().checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                return Result.success();
            }
        }

        String[] messages = {
                "I miss you Anu ❤️",
                "You are my favorite person 💕",
                "Thinking about you 😘",
                "You make my day better 🌸",
                "Love you forever ❤️"
        };

        String randomMsg = messages[new Random().nextInt(messages.length)];

        Notification notification = new NotificationCompat.Builder(getApplicationContext(), "love_channel")
                .setSmallIcon(R.drawable.heart)
                .setContentTitle("From Nav ❤️")
                .setContentText(randomMsg)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build();

        NotificationManager manager =
                (NotificationManager) getApplicationContext()
                        .getSystemService(Context.NOTIFICATION_SERVICE);

        int id = new Random().nextInt(1000);
        manager.notify(id, notification);

        return Result.success();
    }
}