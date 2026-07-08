package com.navkunj.ishqify;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SearchResultAdapter extends RecyclerView.Adapter<SearchResultAdapter.ViewHolder> {

    private List<YouTubeSearchHelper.YoutubeTrack> tracks = new ArrayList<>();
    private final OnTrackSelectedListener onTrackSelected;
    private int currentIndex = -1;
    private String playingVideoId;
    private final ExecutorService imageLoader = Executors.newFixedThreadPool(3);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface OnTrackSelectedListener {
        void onTrackSelected(int position, @NonNull YouTubeSearchHelper.YoutubeTrack track);
    }

    public SearchResultAdapter(OnTrackSelectedListener onTrackSelected) {
        this.onTrackSelected = onTrackSelected;
    }

    public void submitList(List<YouTubeSearchHelper.YoutubeTrack> newTracks) {
        this.tracks = newTracks != null ? newTracks : new ArrayList<>();
        currentIndex = -1;
        notifyDataSetChanged();
    }

    /** Returns current index so MusicActivity can track it. */
    public int getCurrentIndex() { return currentIndex; }

    public List<YouTubeSearchHelper.YoutubeTrack> getCurrentList() {
        return new ArrayList<>(tracks);
    }

    public void setPlayingVideoId(String videoId) {
        playingVideoId = videoId;
        notifyDataSetChanged();
    }

    public void playNext(java.util.function.Consumer<YouTubeSearchHelper.YoutubeTrack> callback) {
        if (tracks.isEmpty()) return;
        currentIndex = (currentIndex + 1) % tracks.size();
        notifyDataSetChanged();          // refresh playing indicator
        callback.accept(tracks.get(currentIndex));
    }

    public void playPrev(java.util.function.Consumer<YouTubeSearchHelper.YoutubeTrack> callback) {
        if (tracks.isEmpty()) return;
        currentIndex = (currentIndex - 1 + tracks.size()) % tracks.size();
        notifyDataSetChanged();
        callback.accept(tracks.get(currentIndex));
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_music_video_card, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        YouTubeSearchHelper.YoutubeTrack track = tracks.get(position);
        holder.title.setText(track.title);
        holder.subtitle.setText(track.channelTitle);
        
        // Dummy stats for matching UI
        if (holder.stats != null) {
            holder.stats.setText("23M views • 2 weeks ago");
        }
        if (holder.duration != null) {
            holder.duration.setText("4:32");
        }

        // Load thumbnail asynchronously
        if (holder.thumbnail != null) {
            holder.thumbnail.setImageResource(android.R.drawable.ic_media_play); // placeholder
            String thumbUrl = track.thumbnailUrl;
            if (thumbUrl != null && !thumbUrl.isEmpty()) {
                imageLoader.execute(() -> {
                    try {
                        HttpURLConnection conn = (HttpURLConnection) new URL(thumbUrl).openConnection();
                        conn.setConnectTimeout(5000);
                        conn.setReadTimeout(5000);
                        InputStream is = conn.getInputStream();
                        Bitmap bmp = BitmapFactory.decodeStream(is);
                        is.close();
                        if (bmp != null) {
                            mainHandler.post(() -> {
                                // Only set if view is still showing the same track
                                int adapterPos = holder.getAdapterPosition();
                                if (adapterPos == position && adapterPos < tracks.size()) {
                                    holder.thumbnail.setImageBitmap(bmp);
                                }
                            });
                        }
                    } catch (Exception ignored) {}
                });
            }
        }

        holder.itemView.setOnClickListener(v -> {
            int prev = currentIndex;
            currentIndex = position;
            // Refresh previous and current row for highlight update
            if (prev >= 0 && prev < tracks.size()) notifyItemChanged(prev);
            notifyItemChanged(currentIndex);
            onTrackSelected.onTrackSelected(position, track);
        });
    }

    @Override
    public int getItemCount() { return tracks.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView title, subtitle, stats, duration;
        ImageView thumbnail;

        ViewHolder(View itemView) {
            super(itemView);
            title    = itemView.findViewById(R.id.tvTitle);
            subtitle = itemView.findViewById(R.id.tvArtist);
            stats    = itemView.findViewById(R.id.tvStats);
            duration = itemView.findViewById(R.id.tvDuration);
            thumbnail = itemView.findViewById(R.id.ivThumbnail);
        }
    }
}
