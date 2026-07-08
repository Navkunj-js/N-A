package com.navkunj.ishqify;

import android.content.Context;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/**
 * Wraps a WebView that loads the YouTube IFrame Player with the video
 * div sized to 0×0 — only audio is audible. The WebView must still be
 * attached to a live view hierarchy for audio to play; hide it with
 * visibility:invisible or place it behind other views (do NOT use
 * View.GONE — that detaches it from the window).
 */
public class YouTubeWebClient {

    private static final String TAG = "YouTubeWebClient";

    public interface PlayerListener {
        void onReady();
        void onPlaying(String videoId);
        void onPaused();
        void onEnded();
        void onError(int code);
    }

    private final WebView  webView;
    private final Handler  mainHandler = new Handler(Looper.getMainLooper());
    private PlayerListener listener;
    private boolean        playerReady    = false;
    private String         pendingVideoId = null;
    private String         currentVideoId = "";
    private boolean        destroyed      = false;

    public YouTubeWebClient(Context context, WebView webView) {
        this.webView = webView;
        setupWebView(context);
    }

    public void setListener(PlayerListener l) { this.listener = l; }

    // ── Public controls ────────────────────────────────────────────────────────

    public void loadVideo(String videoId) {
        if (destroyed || videoId == null || videoId.trim().isEmpty()) {
            Log.w(TAG, "Ignoring invalid loadVideo request");
            return;
        }
        currentVideoId = videoId;
        Log.d(TAG, "loadVideo videoId=" + videoId + " ready=" + playerReady);
        if (!playerReady) { pendingVideoId = videoId; return; }
        run("player.loadVideoById('" + escape(videoId) + "');");
    }

    public void play()  { run("player.playVideo();");  }
    public void pause() { run("player.pauseVideo();"); }
    public void stop()  { run("player.stopVideo();");  }

    public void seekTo(int seconds) {
        run("player.seekTo(" + seconds + ", true);");
    }

    /** vol: 0–100 */
    public void setVolume(int vol) {
        run("player.setVolume(" + Math.max(0, Math.min(100, vol)) + ");");
    }

    /** Queries current position; result delivered to listener.onPositionMs() if listener implements it. */
    public void queryCurrentTime(ValueCallback<Float> callback) {
        mainHandler.post(() -> webView.evaluateJavascript(
            "player && player.getCurrentTime ? player.getCurrentTime() : 0",
            value -> {
                try { callback.onValue(Float.parseFloat(value)); }
                catch (Exception ignored) { callback.onValue(0f); }
            }
        ));
    }

    /** Queries video duration in seconds. */
    public void queryDuration(ValueCallback<Float> callback) {
        mainHandler.post(() -> webView.evaluateJavascript(
            "player && player.getDuration ? player.getDuration() : 0",
            value -> {
                try { callback.onValue(Float.parseFloat(value)); }
                catch (Exception ignored) { callback.onValue(0f); }
            }
        ));
    }

    public interface ValueCallback<T> { void onValue(T value); }

    public void destroy() {
        destroyed = true;
        try {
            webView.stopLoading();
            webView.loadUrl("about:blank");
            webView.removeAllViews();
            webView.destroy();
        } catch (Exception error) {
            Log.w(TAG, "WebView destroy failed", error);
        }
    }

    // ── Setup ──────────────────────────────────────────────────────────────────

    private void setupWebView(Context context) {
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);  // background audio
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setUserAgentString(s.getUserAgentString() + " N-AMusicPlayer/1.0");
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
            CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true);
        }
        CookieManager.getInstance().setAcceptCookie(true);

        webView.setBackgroundColor(Color.TRANSPARENT);
        webView.setVisibility(View.VISIBLE);
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedError(WebView view, android.webkit.WebResourceRequest request,
                                         android.webkit.WebResourceError error) {
                super.onReceivedError(view, request, error);
                // Only the main frame failing matters — a blocked sub-resource (e.g. a
                // tracking pixel) shouldn't kill playback.
                if (request != null && request.isForMainFrame()) {
                    Log.e(TAG, "Main frame failed to load: " + error.getDescription());
                    mainHandler.post(() -> { if (listener != null) listener.onError(-1); });
                }
            }

            @Override
            public void onReceivedHttpError(WebView view, android.webkit.WebResourceRequest request,
                                             android.webkit.WebResourceResponse errorResponse) {
                super.onReceivedHttpError(view, request, errorResponse);
                Log.w(TAG, "HTTP error " + errorResponse.getStatusCode() + " loading " + request.getUrl());
            }
        });
        webView.addJavascriptInterface(new JsBridge(), "AndroidBridge");

        webView.loadDataWithBaseURL(
            "https://www.youtube.com",
            buildHtml(),
            "text/html",
            "UTF-8",
            null
        );

        // If the IFrame API script never calls back (blocked network, stale WebView,
        // youtube.com unreachable from this device/region) onReady() never fires and
        // every subsequent tap on a song just queues silently forever. Time it out.
        mainHandler.postDelayed(() -> {
            if (!destroyed && !playerReady) {
                Log.e(TAG, "Player init timed out — iframe API never became ready");
                if (listener != null) listener.onError(-2);
            }
        }, 8000);
    }

    private void run(final String js) {
        if (destroyed) return;
        mainHandler.post(() -> {
            if (destroyed) return;
            try {
                webView.evaluateJavascript(js, value -> Log.d(TAG, "JS result=" + value));
            } catch (Exception error) {
                Log.e(TAG, "JS failed: " + js, error);
            }
        });
    }

    private String escape(String value) {
        return value.replace("\\", "\\\\").replace("'", "\\'");
    }

    // ── HTML with invisible IFrame player ─────────────────────────────────────

    private String buildHtml() {
        return "<!DOCTYPE html><html><head>" +
            "<meta name='viewport' content='width=device-width'>" +
            "<style>*{margin:0;padding:0;background:transparent}" +
            "html,body{width:220px;height:220px;overflow:hidden}" +
            "#player{width:220px;height:220px;opacity:0.01;pointer-events:none}" +
            "</style></head><body>" +
            "<div id='player'></div>" +
            "<script>" +
            "var tag=document.createElement('script');" +
            "tag.src='https://www.youtube.com/iframe_api';" +
            "document.head.appendChild(tag);" +
            "var player;" +
            "function onYouTubeIframeAPIReady(){" +
            "  player=new YT.Player('player',{" +
            "    width:'220',height:'220'," +
            "    playerVars:{autoplay:0,controls:0,playsinline:1,enablejsapi:1," +
            "                origin:'https://www.youtube.com',widget_referrer:'https://www.youtube.com'," +
            "                modestbranding:1,rel:0,showinfo:0}," +
            "    events:{" +
            "      onReady:function(e){AndroidBridge.onReady();}," +
            "      onStateChange:function(e){AndroidBridge.onStateChange(e.data);}," +
            "      onError:function(e){AndroidBridge.onError(e.data);}" +
            "    }" +
            "  });" +
            "}" +
            "</script></body></html>";
    }

    // ── JS → Java bridge ──────────────────────────────────────────────────────

    private class JsBridge {

        @JavascriptInterface
        public void onReady() {
            playerReady = true;
            Log.d(TAG, "Player ready");
            mainHandler.post(() -> {
                if (listener != null) listener.onReady();
                if (pendingVideoId != null) {
                    loadVideo(pendingVideoId);
                    pendingVideoId = null;
                }
            });
        }

        @JavascriptInterface
        public void onStateChange(int state) {
            Log.d(TAG, "Player state=" + state + " videoId=" + currentVideoId);
            // YT states: -1 unstarted, 0 ended, 1 playing, 2 paused, 3 buffering, 5 cued
            mainHandler.post(() -> {
                if (listener == null) return;
                switch (state) {
                    case 1: listener.onPlaying(currentVideoId); break;  // pass real videoId
                    case 2: listener.onPaused();                break;
                    case 0: listener.onEnded();                 break;
                    // state 3 (buffering) — no-op; don't flip UI to paused
                }
            });
        }

        @JavascriptInterface
        public void onError(int code) {
            Log.e(TAG, "Player error code=" + code + " videoId=" + currentVideoId);
            mainHandler.post(() -> { if (listener != null) listener.onError(code); });
        }
    }
}
