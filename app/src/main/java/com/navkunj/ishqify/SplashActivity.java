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
            Class<?> nextScreen = AppIdentity.hasUser(this)
                    ? MainActivity.class
                    : IdentityActivity.class;
            startActivity(new Intent(SplashActivity.this, nextScreen));
            finish();
        });
    }
}

