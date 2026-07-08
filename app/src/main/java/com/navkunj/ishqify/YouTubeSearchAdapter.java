package com.navkunj.ishqify;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;

public class YouTubeSearchAdapter extends RecyclerView.Adapter<YouTubeSearchAdapter.VH> {

    private final List<YouTubeSearchHelper.YoutubeTrack> items = new ArrayList<>();
    private final OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(int position, @NonNull YouTubeSearchHelper.YoutubeTrack track);
    }

    public YouTubeSearchAdapter(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<YouTubeSearchHelper.YoutubeTrack> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        notifyDataSetChanged();
    }

    public List<YouTubeSearchHelper.YoutubeTrack> getItems() {
        return new ArrayList<>(items);
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_youtube_search_result, parent, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        YouTubeSearchHelper.YoutubeTrack track = items.get(position);
        holder.title.setText(track.title);
        holder.channel.setText(track.channelTitle);
        holder.date.setText(formatDate(track.publishedAt));

        Glide.with(holder.thumb.getContext())
                .load(track.thumbnailUrl)
                .centerCrop()
                .placeholder(R.drawable.music)
                .into(holder.thumb);

        holder.itemView.setOnClickListener(v -> listener.onItemClick(position, track));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private String formatDate(String raw) {
        if (raw == null || raw.length() < 10) return "";
        return raw.substring(0, 10); // Simple date extraction
    }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView thumb;
        final TextView title, channel, date;

        VH(@NonNull View itemView) {
            super(itemView);
            thumb = itemView.findViewById(R.id.ivYoutubeThumb);
            title = itemView.findViewById(R.id.tvYoutubeTitle);
            channel = itemView.findViewById(R.id.tvYoutubeChannel);
            date = itemView.findViewById(R.id.tvYoutubeDate);
        }
    }
}
