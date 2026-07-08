package com.navkunj.ishqify;

import android.net.Uri;
import android.os.Bundle;
import android.widget.VideoView;
import android.content.Intent;
import android.media.MediaPlayer;

import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        VideoView videoView = findViewById(R.id.videoView);

        Uri uri = Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.heart);
        videoView.setVideoURI(uri);

        videoView.setOnPreparedListener(mp -> {
            mp.setLooping(false); // ek baar chale
            mp.setVolume(0f, 0f); // mute (optional)
            videoView.start();
        });

        videoView.setOnCompletionListener(mp -> {
            Intent nextIntent = buildNextIntent();
            startActivity(nextIntent);
            MotionUtils.applyScreenTransition(this);
            finish();
        });
    }

    private Intent buildNextIntent() {
        if (!AppIdentity.hasUser(this)) {
            return new Intent(SplashActivity.this, IdentityActivity.class);
        }

        String notificationType = getIntent().getStringExtra("type");
        if ("chat".equals(notificationType) || "chat_message".equals(notificationType)) {
            return new Intent(SplashActivity.this, ChatActivity.class);
        }
        if ("memories".equals(notificationType) || "memory_activity".equals(notificationType)) {
            return new Intent(SplashActivity.this, MemoriesActivity.class);
        }

        return new Intent(SplashActivity.this, MainActivity.class);
    }
}
