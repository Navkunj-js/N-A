package com.navkunj.ishqify;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

public class MoodSelectionAdapter extends RecyclerView.Adapter<MoodSelectionAdapter.MoodViewHolder> {

    private final MoodManager.MoodOption[] moods;
    private final OnMoodSelectedListener listener;
    private int selectedPosition = -1;

    public interface OnMoodSelectedListener {
        void onMoodSelected(MoodManager.MoodOption mood);
    }

    public MoodSelectionAdapter(MoodManager.MoodOption[] moods, MoodManager.Mood currentMood, OnMoodSelectedListener listener) {
        this.moods = moods;
        this.listener = listener;
        for (int i = 0; i < moods.length; i++) {
            if (moods[i].emoji.equals(currentMood.emoji) && moods[i].label.equals(currentMood.label)) {
                selectedPosition = i;
                break;
            }
        }
    }

    @NonNull
    @Override
    public MoodViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_mood_selection, parent, false);
        return new MoodViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MoodViewHolder holder, int position) {
        MoodManager.MoodOption mood = moods[position];
        holder.emojiView.setText(mood.emoji);
        holder.labelView.setText(mood.label);

        boolean isSelected = position == selectedPosition;
        holder.selectionGlow.animate().alpha(isSelected ? 1f : 0f).setDuration(200).start();
        
        holder.itemView.setOnClickListener(v -> {
            int oldPos = selectedPosition;
            selectedPosition = holder.getAdapterPosition();
            notifyItemChanged(oldPos);
            notifyItemChanged(selectedPosition);
            if (listener != null) {
                listener.onMoodSelected(mood);
            }
        });
        
        MotionUtils.addPressScale(holder.itemView);
    }

    @Override
    public int getItemCount() {
        return moods.length;
    }

    public MoodManager.MoodOption getSelectedMood() {
        if (selectedPosition >= 0 && selectedPosition < moods.length) {
            return moods[selectedPosition];
        }
        return null;
    }

    static class MoodViewHolder extends RecyclerView.ViewHolder {
        TextView emojiView;
        TextView labelView;
        View selectionGlow;

        public MoodViewHolder(@NonNull View itemView) {
            super(itemView);
            emojiView = itemView.findViewById(R.id.moodEmoji);
            labelView = itemView.findViewById(R.id.moodLabel);
            selectionGlow = itemView.findViewById(R.id.moodSelectionGlow);
        }
    }
}
