package com.navkunj.ishqify;

import androidx.annotation.NonNull;

public class MusicTrack {
    public final String videoId;
    public final String title;
    public final String artist;
    public final String thumbnailUrl;
    public final String streamUrl;

    public MusicTrack(@NonNull String videoId,
                      @NonNull String title,
                      @NonNull String artist,
                      @NonNull String thumbnailUrl,
                      @NonNull String streamUrl) {
        this.videoId = videoId;
        this.title = title;
        this.artist = artist;
        this.thumbnailUrl = thumbnailUrl;
        this.streamUrl = streamUrl;
    }

    public MusicTrack withStreamUrl(@NonNull String newStreamUrl) {
        return new MusicTrack(videoId, title, artist, thumbnailUrl, newStreamUrl);
    }

    public static MusicTrack fromYoutubeResult(@NonNull YouTubeSearchHelper.YoutubeTrack track) {
        return new MusicTrack(track.videoId, track.title, track.channelTitle, track.thumbnailUrl, "");
    }
}
