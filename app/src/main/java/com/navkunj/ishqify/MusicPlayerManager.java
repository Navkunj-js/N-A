package com.navkunj.ishqify;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import java.util.ArrayList;
import java.util.List;

public class MusicPlayerManager {
    private static MusicPlayerManager instance;

    private final Context appContext;
    private final ExoPlayer player;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final NewPipeStreamExtractor streamExtractor = new NewPipeStreamExtractor();
    private final List<MusicTrack> queue = new ArrayList<>();
    private MusicTrack currentTrack;
    private int currentIndex = -1;
    private PlaybackCallback callback;

    public interface PlaybackCallback {
        void onTrackChanged(@NonNull MusicTrack track);
        void onLoading(boolean loading);
        void onError(@NonNull String message);
    }

    private MusicPlayerManager(@NonNull Context context) {
        appContext = context.getApplicationContext();
        player = new ExoPlayer.Builder(appContext).build();
        player.setRepeatMode(Player.REPEAT_MODE_OFF);
    }

    public static synchronized MusicPlayerManager getInstance(@NonNull Context context) {
        if (instance == null) instance = new MusicPlayerManager(context);
        return instance;
    }

    public ExoPlayer getPlayer() {
        return player;
    }

    public MusicTrack getCurrentTrack() {
        return currentTrack;
    }

    public void setCallback(PlaybackCallback callback) {
        this.callback = callback;
    }

    public void setQueueAndPlay(@NonNull List<MusicTrack> tracks, int startIndex) {
        runOnMain(() -> {
            queue.clear();
            queue.addAll(tracks);
            if (queue.isEmpty()) return;
            currentIndex = Math.max(0, Math.min(startIndex, queue.size() - 1));
            prepareAndPlay(queue.get(currentIndex));
        });
    }

    private void prepareAndPlay(@NonNull MusicTrack track) {
        if (callback != null) callback.onLoading(true);
        streamExtractor.extractAudioStream(track.videoId, new NewPipeStreamExtractor.StreamCallback() {
            @Override
            public void onStreamReady(@NonNull String streamUrl) {
                runOnMain(() -> {
                    if (callback != null) callback.onLoading(false);
                    playTrack(track.withStreamUrl(streamUrl));
                });
            }

            @Override
            public void onError(@NonNull String message) {
                runOnMain(() -> {
                    if (callback != null) {
                        callback.onLoading(false);
                        callback.onError(message);
                    }
                });
            }
        });
    }

    public void playTrack(@NonNull MusicTrack track) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            runOnMain(() -> playTrack(track));
            return;
        }
        currentTrack = track;
        if (callback != null) callback.onTrackChanged(track);
        MediaMetadata metadata = new MediaMetadata.Builder()
                .setTitle(track.title)
                .setArtist(track.artist)
                .setArtworkUri(track.thumbnailUrl.isEmpty() ? null : android.net.Uri.parse(track.thumbnailUrl))
                .build();

        MediaItem item = new MediaItem.Builder()
                .setUri(track.streamUrl)
                .setMediaId(track.videoId)
                .setMediaMetadata(metadata)
                .build();

        startService();
        player.setMediaItem(item);
        player.prepare();
        player.play();
    }

    public void play() {
        runOnMain(() -> {
            startService();
            player.play();
        });
    }

    public void pause() {
        runOnMain(player::pause);
    }

    public void seekTo(long positionMs) {
        runOnMain(() -> player.seekTo(positionMs));
    }

    public void skipToNext() {
        runOnMain(() -> {
            if (queue.isEmpty()) return;
            currentIndex = (currentIndex + 1) % queue.size();
            prepareAndPlay(queue.get(currentIndex));
        });
    }

    public void skipToPrevious() {
        runOnMain(() -> {
            if (queue.isEmpty()) return;
            currentIndex = (currentIndex - 1 + queue.size()) % queue.size();
            prepareAndPlay(queue.get(currentIndex));
        });
    }

    public void retryCurrent() {
        runOnMain(() -> {
            if (currentTrack != null) {
                prepareAndPlay(currentTrack);
            } else if (!queue.isEmpty() && currentIndex >= 0 && currentIndex < queue.size()) {
                prepareAndPlay(queue.get(currentIndex));
            }
        });
    }

    public void release() {
        runOnMain(() -> {
            player.release();
            instance = null;
        });
    }

    private void startService() {
        Intent intent = new Intent(appContext, MusicPlayerService.class);
        ContextCompat.startForegroundService(appContext, intent);
    }

    private void runOnMain(@NonNull Runnable runnable) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runnable.run();
        } else {
            mainHandler.post(runnable);
        }
    }
}
