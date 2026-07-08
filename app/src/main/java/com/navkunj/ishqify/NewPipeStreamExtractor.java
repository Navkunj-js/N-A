package com.navkunj.ishqify;

import androidx.annotation.NonNull;

import org.schabi.newpipe.extractor.ServiceList;
import org.schabi.newpipe.extractor.stream.AudioStream;
import org.schabi.newpipe.extractor.stream.StreamInfo;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class NewPipeStreamExtractor {
    private static final String YOUTUBE_WATCH_URL = "https://www.youtube.com/watch?v=";
    private final ExecutorService executor = Executors.newFixedThreadPool(2);

    public interface StreamCallback {
        void onStreamReady(@NonNull String streamUrl);
        void onError(@NonNull String message);
    }

    public void extractAudioStream(@NonNull String videoIdOrUrl, @NonNull StreamCallback callback) {
        executor.execute(() -> {
            try {
                String url = videoIdOrUrl.startsWith("http") ? videoIdOrUrl : YOUTUBE_WATCH_URL + videoIdOrUrl;
                StreamInfo info = StreamInfo.getInfo(ServiceList.YouTube, url);
                List<AudioStream> audioStreams = info.getAudioStreams();
                if (audioStreams == null || audioStreams.isEmpty()) {
                    callback.onError("No playable audio stream found");
                    return;
                }

                AudioStream best = audioStreams.get(0);
                for (AudioStream stream : audioStreams) {
                    if (stream.getAverageBitrate() > best.getAverageBitrate()) {
                        best = stream;
                    }
                }
                callback.onStreamReady(best.getContent());
            } catch (Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Stream extraction failed");
            }
        });
    }
}
