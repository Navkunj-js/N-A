package com.navkunj.ishqify;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class YouTubeSearchHelper {

    // videoCategoryId=10 → Music; order=relevance for love/romantic genre searches
    private static final String BASE_URL =
        "https://www.googleapis.com/youtube/v3/search" +
        "?part=snippet&type=video&videoCategoryId=10&videoEmbeddable=true" +
        "&safeSearch=none&maxResults=15&order=relevance&q=";

    private final String apiKey;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public interface SearchCallback {
        void onResults(List<YoutubeTrack> results);
        void onError(String message);
    }

    public YouTubeSearchHelper(String apiKey) {
        this.apiKey = apiKey;
    }

    public void search(String query, SearchCallback callback) {
        executor.execute(() -> {
            try {
                String encoded = URLEncoder.encode(query, "UTF-8");
                String urlStr  = BASE_URL + encoded + "&key=" + apiKey;
                URL url = new URL(urlStr);

                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);

                int code = conn.getResponseCode();
                if (code != 200) {
                    // Read the actual error body (errors come back on the error stream,
                    // not getInputStream()) so we know WHY it failed — invalid key,
                    // quota exceeded, key restricted to wrong package/SHA-1, etc.
                    String reason = "HTTP " + code;
                    try {
                        BufferedReader errReader = new BufferedReader(
                            new InputStreamReader(conn.getErrorStream())
                        );
                        StringBuilder errBody = new StringBuilder();
                        String errLine;
                        while ((errLine = errReader.readLine()) != null) errBody.append(errLine);
                        errReader.close();
                        JSONObject errJson = new JSONObject(errBody.toString());
                        JSONObject error = errJson.optJSONObject("error");
                        if (error != null) {
                            String msg = error.optString("message", "");
                            JSONArray errors = error.optJSONArray("errors");
                            String domainReason = "";
                            if (errors != null && errors.length() > 0) {
                                domainReason = errors.getJSONObject(0).optString("reason", "");
                            }
                            reason = "HTTP " + code + (domainReason.isEmpty() ? "" : " (" + domainReason + ")")
                                    + (msg.isEmpty() ? "" : ": " + msg);
                        }
                    } catch (Exception parseErr) {
                        // fall back to plain HTTP code if body isn't parseable
                    }
                    callback.onError(reason);
                    conn.disconnect();
                    return;
                }

                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream())
                );
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();
                conn.disconnect();

                List<YoutubeTrack> tracks = parse(sb.toString());
                callback.onResults(tracks);

            } catch (Exception e) {
                callback.onError(e.getMessage() != null ? e.getMessage() : "Unknown error");
            }
        });
    }

    private List<YoutubeTrack> parse(String json) throws Exception {
        List<YoutubeTrack> list = new ArrayList<>();
        JSONObject root  = new JSONObject(json);
        JSONArray  items = root.optJSONArray("items");
        if (items == null) return list;

        for (int i = 0; i < items.length(); i++) {
            JSONObject item    = items.getJSONObject(i);
            JSONObject id      = item.optJSONObject("id");
            JSONObject snippet = item.optJSONObject("snippet");
            if (id == null || snippet == null) continue;

            String videoId = id.optString("videoId", "");
            if (videoId.isEmpty()) continue;   // skip non-video results

            String title   = snippet.optString("title", "Unknown");
            String channel = snippet.optString("channelTitle", "");
            String publishedAt = snippet.optString("publishedAt", "");

            // Prefer medium thumbnail (320×180) over tiny default (120×90)
            JSONObject thumbs = snippet.optJSONObject("thumbnails");
            String thumb = "";
            if (thumbs != null) {
                JSONObject medium = thumbs.optJSONObject("medium");
                if (medium != null) thumb = medium.optString("url", "");
                if (thumb.isEmpty()) {
                    JSONObject def = thumbs.optJSONObject("default");
                    if (def != null) thumb = def.optString("url", "");
                }
            }

            list.add(new YoutubeTrack(videoId, title, channel, thumb, publishedAt));
        }
        return list;
    }

    // ── Model ──────────────────────────────────────────────────────────────────

    public static class YoutubeTrack {
        public final String videoId;
        public final String title;
        public final String channelTitle;
        public final String thumbnailUrl;
        public final String publishedAt;

        public YoutubeTrack(String videoId, String title,
                            String channelTitle, String thumbnailUrl, String publishedAt) {
            this.videoId      = videoId;
            this.title        = title;
            this.channelTitle = channelTitle;
            this.thumbnailUrl = thumbnailUrl;
            this.publishedAt  = publishedAt;
        }
    }
}
