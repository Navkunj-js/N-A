package com.navkunj.ishqify;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ImageButton;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MusicPlayerFragment extends Fragment {

    private WebView webView;
    private TextView songTitle;
    private TextView artistName;
    private TextView currentTime;
    private TextView duration;
    private ImageButton playPauseButton;
    private SeekBar seekBar;
    private SeekBar volumeSeekBar;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final List<String> songQueue = new ArrayList<>();
    private int currentSongIndex = -1;
    private boolean playerReady = false;
    private boolean isPlaying = false;
    private int durationSeconds = 0;

    private final Runnable progressTicker = new Runnable() {
        @Override
        public void run() {
            if (webView != null && playerReady && isPlaying) {
                evaluatePlayerJavascript(
                        "player && player.getCurrentTime ? player.getCurrentTime().toString() : '0';",
                        value -> {
                            int seconds = parseJavascriptNumber(value);
                            updateProgress(seconds);
                        }
                );
                mainHandler.postDelayed(this, 1000);
            }
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_music_player, container, false);
        bindViews(view);
        configureWebView();
        setupControls();
        return view;
    }

    private void bindViews(@NonNull View view) {
        webView = view.findViewById(R.id.youtube_webview);
        songTitle = view.findViewById(R.id.tv_song_title);
        artistName = view.findViewById(R.id.tv_artist);
        currentTime = view.findViewById(R.id.tv_current_time);
        duration = view.findViewById(R.id.tv_duration);
        playPauseButton = view.findViewById(R.id.btn_play_pause);
        seekBar = view.findViewById(R.id.seek_bar);
        volumeSeekBar = view.findViewById(R.id.volume_seek_bar);
    }

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    private void configureWebView() {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);

        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());
        webView.addJavascriptInterface(new AndroidBridge(), "AndroidBridge");
    }

    private void setupControls() {
        playPauseButton.setOnClickListener(v -> {
            if (isPlaying) {
                pause();
            } else {
                play();
            }
        });

        seekBar.setMax(1000);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && durationSeconds > 0) {
                    int targetSeconds = Math.round((progress / 1000f) * durationSeconds);
                    seekTo(targetSeconds);
                }
            }

            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        volumeSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    setVolume(progress);
                }
            }

            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    public void setSongQueue(@NonNull List<String> videoIds) {
        songQueue.clear();
        songQueue.addAll(videoIds);
        currentSongIndex = songQueue.isEmpty() ? -1 : 0;
    }

    public void loadSong(@NonNull String videoId) {
        playerReady = false;
        isPlaying = false;
        durationSeconds = 0;
        updatePlayPauseIcon();
        seekBar.setProgress(0);
        currentTime.setText("0:00");
        duration.setText("0:00");
        webView.loadDataWithBaseURL(
                "https://www.youtube.com",
                buildPlayerHtml(videoId),
                "text/html",
                "UTF-8",
                null
        );
    }

    public void play() {
        executePlayerCommand("player && player.playVideo && player.playVideo();");
    }

    public void pause() {
        executePlayerCommand("player && player.pauseVideo && player.pauseVideo();");
    }

    public void seekTo(int seconds) {
        executePlayerCommand("player && player.seekTo && player.seekTo(" + Math.max(0, seconds) + ", true);");
    }

    public String parseDuration(@Nullable String isoDuration) {
        if (isoDuration == null || isoDuration.trim().isEmpty()) {
            return "0:00";
        }

        Pattern pattern = Pattern.compile("PT(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?");
        Matcher matcher = pattern.matcher(isoDuration);
        if (!matcher.matches()) {
            return "0:00";
        }

        int hours = parseGroup(matcher.group(1));
        int minutes = parseGroup(matcher.group(2));
        int seconds = parseGroup(matcher.group(3));
        int totalSeconds = hours * 3600 + minutes * 60 + seconds;
        return formatTime(totalSeconds);
    }

    private void playNextSong() {
        if (songQueue.isEmpty()) return;

        currentSongIndex++;
        if (currentSongIndex >= songQueue.size()) {
            currentSongIndex = 0;
        }
        loadSong(songQueue.get(currentSongIndex));
    }

    private void executePlayerCommand(@NonNull String command) {
        if (webView == null) return;
        webView.post(() -> webView.evaluateJavascript(command, null));
    }

    private void evaluatePlayerJavascript(@NonNull String script,
                                          @Nullable android.webkit.ValueCallback<String> callback) {
        if (webView == null) return;
        webView.post(() -> webView.evaluateJavascript(script, callback));
    }

    private void updateProgress(int seconds) {
        currentTime.setText(formatTime(seconds));
        if (durationSeconds > 0) {
            int progress = Math.round((seconds / (float) durationSeconds) * 1000);
            seekBar.setProgress(Math.max(0, Math.min(1000, progress)));
        }
    }

    private void setVolume(int volume) {
        int safeVolume = Math.max(0, Math.min(100, volume));
        executePlayerCommand("player && player.setVolume && player.setVolume(" + safeVolume + ");");
    }

    private void updatePlayPauseIcon() {
        playPauseButton.setImageResource(
                isPlaying ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play
        );
    }

    private String buildPlayerHtml(@NonNull String videoId) {
        String safeVideoId = videoId.replace("\\", "\\\\").replace("'", "\\'");
        return "<!DOCTYPE html>" +
                "<html><head><meta name='viewport' content='width=device-width,initial-scale=1'>" +
                "<style>html,body{margin:0;width:1px;height:1px;background:#000;overflow:hidden}" +
                "#player{width:1px;height:1px;opacity:0;}</style></head>" +
                "<body><div id='player'></div>" +
                "<script src='https://www.youtube.com/iframe_api'></script>" +
                "<script>" +
                "var player;" +
                "function onYouTubeIframeAPIReady(){" +
                "player=new YT.Player('player',{" +
                "width:'1',height:'1',videoId:'" + safeVideoId + "'," +
                "playerVars:{autoplay:0,controls:0,playsinline:1,enablejsapi:1,rel:0,modestbranding:1}," +
                "events:{onReady:onReady,onStateChange:onStateChange,onError:onError}" +
                "});" +
                "}" +
                "function onReady(event){" +
                "AndroidBridge.onPlayerReady();" +
                "AndroidBridge.onDuration(Math.floor(player.getDuration()));" +
                "}" +
                "function onStateChange(event){" +
                "AndroidBridge.onPlayerStateChange(event.data);" +
                "if(event.data===YT.PlayerState.PLAYING){AndroidBridge.onDuration(Math.floor(player.getDuration()));}" +
                "}" +
                "function onError(event){AndroidBridge.onPlayerError(event.data);}" +
                "</script></body></html>";
    }

    private int parseJavascriptNumber(@Nullable String value) {
        if (value == null) return 0;
        try {
            String cleaned = value.replace("\"", "").trim();
            return (int) Float.parseFloat(cleaned);
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private int parseGroup(@Nullable String group) {
        if (group == null || group.isEmpty()) return 0;
        try {
            return Integer.parseInt(group);
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private String formatTime(int totalSeconds) {
        int safeSeconds = Math.max(0, totalSeconds);
        int hours = safeSeconds / 3600;
        int minutes = (safeSeconds % 3600) / 60;
        int seconds = safeSeconds % 60;
        if (hours > 0) {
            return String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format(Locale.US, "%d:%02d", minutes, seconds);
    }

    @Override
    public void onDestroyView() {
        mainHandler.removeCallbacksAndMessages(null);
        if (webView != null) {
            webView.loadUrl("about:blank");
            webView.clearHistory();
            webView.removeAllViews();
            webView.destroy();
            webView = null;
        }
        super.onDestroyView();
    }

    public final class AndroidBridge {
        @JavascriptInterface
        public void onPlayerReady() {
            mainHandler.post(() -> {
                playerReady = true;
                setVolume(volumeSeekBar.getProgress());
            });
        }

        @JavascriptInterface
        public void onPlayerStateChange(int state) {
            mainHandler.post(() -> {
                if (state == 0) {
                    isPlaying = false;
                    updatePlayPauseIcon();
                    playNextSong();
                } else if (state == 1) {
                    isPlaying = true;
                    updatePlayPauseIcon();
                    mainHandler.removeCallbacks(progressTicker);
                    mainHandler.post(progressTicker);
                } else if (state == 2) {
                    isPlaying = false;
                    updatePlayPauseIcon();
                    mainHandler.removeCallbacks(progressTicker);
                }
            });
        }

        @JavascriptInterface
        public void onDuration(int seconds) {
            mainHandler.post(() -> {
                durationSeconds = Math.max(0, seconds);
                duration.setText(formatTime(durationSeconds));
            });
        }

        @JavascriptInterface
        public void onPlayerError(int errorCode) {
            mainHandler.post(() -> {
                isPlaying = false;
                updatePlayPauseIcon();
                playNextSong();
            });
        }
    }
}
