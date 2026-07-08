package com.navkunj.ishqify;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.MessageViewHolder> {

    public interface MessageActionListener {
        void onMessageLongPressed(Message message);
    }

    public interface ReactionListener {
        void onDoubleTap(Message message);
    }

    public interface ReplyListener {
        void onReplyRequested(Message message);
    }

    public interface SelectionModeCallback {
        void onSelectionChanged(Set<String> selectedKeys, List<Message> allMessages, View anchorView);
        void onSelectionModeEnded();
    }

    private static final int TYPE_SENT = 1;
    private static final int TYPE_RECEIVED = 2;
    private static final int TYPE_TYPING = 3;

    private final List<Message> messages;
    private final String currentSender;
    private final String currentRole;
    private final MessageActionListener actionListener;
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("h:mm a", Locale.getDefault());
    private final Set<String> selectedKeys = new HashSet<>();
    private final Handler audioHandler = new Handler(Looper.getMainLooper());

    private ReactionListener reactionListener;
    private ReplyListener replyListener;
    private SelectionModeCallback selectionCallback;
    private boolean selectionMode = false;
    private boolean partnerTyping = false;
    private MediaPlayer activePlayer;
    private MessageViewHolder activeAudioHolder;
    private String activeAudioUrl;

    private final Runnable audioProgressRunnable = new Runnable() {
        @Override
        public void run() {
            if (activePlayer == null || activeAudioHolder == null) return;
            try {
                int duration = Math.max(activePlayer.getDuration(), 1);
                int position = activePlayer.getCurrentPosition();
                activeAudioHolder.audioSeek.setProgress((int) ((position * 1000L) / duration));
                activeAudioHolder.audioPosition.setText(formatDuration(position));
                activeAudioHolder.audioDuration.setText(formatDuration(duration));
                audioHandler.postDelayed(this, 350);
            } catch (Exception ignored) {
            }
        }
    };

    public ChatAdapter(List<Message> messages, String currentSender, String currentRole, MessageActionListener actionListener) {
        this.messages = messages;
        this.currentSender = currentSender;
        this.currentRole = currentRole;
        this.actionListener = actionListener;
    }

    public void setReactionListener(ReactionListener listener) {
        this.reactionListener = listener;
    }

    public void setReplyListener(ReplyListener listener) {
        this.replyListener = listener;
    }

    public void setSelectionCallback(SelectionModeCallback callback) {
        this.selectionCallback = callback;
    }

    public void exitSelectionMode() {
        selectionMode = false;
        selectedKeys.clear();
        notifyDataSetChanged();
    }

    public boolean isInSelectionMode() {
        return selectionMode;
    }

    public Set<String> getSelectedKeys() {
        return selectedKeys;
    }

    @Override
    public int getItemViewType(int position) {
        if (partnerTyping && position == messages.size()) return TYPE_TYPING;
        Message message = messages.get(position);
        return currentSender.equalsIgnoreCase(message.sender) ? TYPE_SENT : TYPE_RECEIVED;
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_TYPING) {
            return new MessageViewHolder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_typing_indicator, parent, false));
        }
        int layout = viewType == TYPE_SENT ? R.layout.item_sent_message : R.layout.item_received_message;
        return new MessageViewHolder(LayoutInflater.from(parent.getContext()).inflate(layout, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        if (getItemViewType(position) == TYPE_TYPING) {
            AppearanceManager.applyChatBubble(holder.itemView.getContext(), holder.messageBubble, false);
            AppearanceManager.applyChatAccentText(holder.itemView.getContext(), holder.message);
            if (holder.message != null) {
                holder.message.setText(("Nav".equals(currentRole) ? "Anu" : "Nav") + " is typing...");
            }
            return;
        }

        Message message = messages.get(position);
        boolean sentByCurrentUser = currentSender.equalsIgnoreCase(message.sender);
        String partnerRole = "Nav".equals(currentRole) ? "Anu" : "Nav";

        holder.sender.setText(sentByCurrentUser ? "You \u2661" : partnerRole + " \u2661");
        holder.timestamp.setText(timeFormat.format(new Date(message.time)));
        AppearanceManager.applyChatBubble(holder.itemView.getContext(), holder.messageBubble, sentByCurrentUser);
        AppearanceManager.applyChatAccentText(holder.itemView.getContext(), holder.sender);
        resetMediaViews(holder);
        bindSelection(holder, message);
        bindSeen(holder, message, sentByCurrentUser);
        bindReaction(holder, message);
        bindReply(holder, message, partnerRole);
        bindTouchHandling(holder, message, sentByCurrentUser);

        if (message.deleted) {
            holder.message.setVisibility(View.VISIBLE);
            holder.message.setText("This message was deleted \uD83D\uDCAB");
            holder.message.setTextColor(0xFFCCBBCC);
            holder.message.setAlpha(0.7f);
            return;
        }

        holder.message.setAlpha(1f);
        holder.message.setTextColor(0xFFFFFFFF);
        String type = message.type == null ? "text" : message.type;
        if ("image".equals(type)) {
            holder.message.setVisibility(View.GONE);
            holder.image.setVisibility(View.VISIBLE);
            loadRemoteImage(holder.image, message.mediaUrl);
            holder.image.setOnClickListener(view -> openImageViewer(view.getContext(), message.mediaUrl));
        } else if ("voice".equals(type)) {
            holder.message.setVisibility(View.GONE);
            bindAudioBubble(holder, message.mediaUrl);
        } else if ("video".equals(type)) {
            holder.message.setVisibility(View.VISIBLE);
            holder.message.setText("Video message");
            holder.mediaAction.setVisibility(View.VISIBLE);
            holder.mediaAction.setText("Video preview coming soon");
        } else {
            String displayText = message.text == null ? "" : message.text;
            if (message.edited) displayText += "  edited";
            holder.message.setVisibility(View.VISIBLE);
            holder.message.setText(displayText);
        }
    }

    private void resetMediaViews(MessageViewHolder holder) {
        holder.image.setVisibility(View.GONE);
        holder.mediaAction.setVisibility(View.GONE);
        holder.mediaAction.setOnClickListener(null);
        if (holder.audioBubble != null) holder.audioBubble.setVisibility(View.GONE);
        if (holder.audioPlay != null) holder.audioPlay.setText("▶");
        if (holder.audioSeek != null) holder.audioSeek.setProgress(0);
        if (holder.audioPosition != null) holder.audioPosition.setText("0:00");
        if (holder.audioDuration != null) holder.audioDuration.setText("0:00");
    }

    private void bindSelection(MessageViewHolder holder, Message message) {
        boolean selected = selectedKeys.contains(message.key);
        holder.itemView.setAlpha(selected ? 0.55f : 1f);
        int selectedColor = (AppearanceManager.chatPalette(holder.itemView.getContext()).primary & 0x00FFFFFF) | 0x33000000;
        holder.itemView.setBackgroundColor(selected ? selectedColor : 0x00000000);
    }

    private void bindSeen(MessageViewHolder holder, Message message, boolean sentByCurrentUser) {
        if (holder.txtSeen == null) return;
        if (sentByCurrentUser && !message.deleted) {
            holder.txtSeen.setVisibility(View.VISIBLE);
            holder.txtSeen.setText(message.seen ? "Seen \u2661" : "Sent ··");
            holder.txtSeen.setTextColor(message.seen ? 0xFFFFB3DE : 0xFFCCBBCC);
        } else {
            holder.txtSeen.setVisibility(View.GONE);
        }
    }

    private void bindReaction(MessageViewHolder holder, Message message) {
        if (holder.txtReaction == null) return;
        boolean hasReaction = message.reaction != null && !message.reaction.isEmpty();
        holder.txtReaction.setVisibility(hasReaction ? View.VISIBLE : View.GONE);
        if (hasReaction) holder.txtReaction.setText(message.reaction);
    }

    private void bindReply(MessageViewHolder holder, Message message, String partnerRole) {
        if (holder.replyBlock == null) return;
        boolean hasReply = message.replyText != null && !message.replyText.isEmpty();
        holder.replyBlock.setVisibility(hasReply ? View.VISIBLE : View.GONE);
        if (!hasReply) return;
        String replierName = message.replySender != null && message.replySender.equalsIgnoreCase(currentSender)
                ? "You" : partnerRole;
        holder.txtReplySender.setText(replierName + " \u2661");
        String preview = message.replyText.length() > 60 ? message.replyText.substring(0, 60) + "..." : message.replyText;
        holder.txtReplyText.setText(preview);
    }

    private void bindTouchHandling(MessageViewHolder holder, Message message, boolean sentByCurrentUser) {
        Handler longPressHandler = new Handler(Looper.getMainLooper());
        final Runnable[] longPressRunnable = {null};
        final boolean[] longPressTriggered = {false};
        holder.itemView.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    longPressTriggered[0] = false;
                    longPressRunnable[0] = () -> {
                        longPressTriggered[0] = true;
                        if (!selectionMode) handleLongPress(holder, message, sentByCurrentUser);
                    };
                    longPressHandler.postDelayed(longPressRunnable[0], 800);
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    longPressHandler.removeCallbacks(longPressRunnable[0]);
                    if (!longPressTriggered[0] && event.getActionMasked() == MotionEvent.ACTION_UP && selectionMode && message.key != null) {
                        toggleSelection(message.key);
                        notifyItemChanged(holder.getBindingAdapterPosition());
                        notifySelectionChanged(holder);
                    }
                    break;
                case MotionEvent.ACTION_MOVE:
                    longPressHandler.removeCallbacks(longPressRunnable[0]);
                    break;
            }
            return true;
        });
    }

    private void handleLongPress(MessageViewHolder holder, Message message, boolean sentByCurrentUser) {
        selectionMode = true;
        if (message.key != null) selectedKeys.add(message.key);
        notifyDataSetChanged();
        notifySelectionChanged(holder);
    }

    private void notifySelectionChanged(MessageViewHolder holder) {
        if (selectionCallback == null) return;
        if (selectedKeys.isEmpty()) {
            selectionMode = false;
            selectionCallback.onSelectionModeEnded();
            notifyDataSetChanged();
        } else {
            selectionCallback.onSelectionChanged(selectedKeys, messages, holder.itemView);
        }
    }

    private void toggleSelection(String key) {
        if (selectedKeys.contains(key)) selectedKeys.remove(key);
        else selectedKeys.add(key);
    }

    public void copySelectedToClipboard(Context context) {
        StringBuilder sb = new StringBuilder();
        for (Message m : messages) {
            if (selectedKeys.contains(m.key) && "text".equals(m.type) && !m.deleted) {
                sb.append(m.text).append("\n");
            }
        }
        String text = sb.toString().trim();
        if (text.isEmpty()) {
            Toast.makeText(context, "Nothing to copy", Toast.LENGTH_SHORT).show();
            return;
        }
        ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText("N&A message", text));
        Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show();
    }

    public Message getFirstSelectedMessage() {
        for (Message m : messages) {
            if (selectedKeys.contains(m.key)) return m;
        }
        return null;
    }

    public void setPartnerTyping(boolean typing) {
        if (partnerTyping == typing) return;
        int typingPosition = messages.size();
        partnerTyping = typing;
        if (typing) notifyItemInserted(typingPosition);
        else notifyItemRemoved(typingPosition);
    }

    public boolean isPartnerTyping() {
        return partnerTyping;
    }

    @Override
    public int getItemCount() {
        return messages.size() + (partnerTyping ? 1 : 0);
    }

    private void loadRemoteImage(ImageView imageView, String url) {
        if (url == null || url.isEmpty()) return;
        Glide.with(imageView.getContext())
                .load(url)
                .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
                .centerCrop()
                .placeholder(R.drawable.ic_logo)
                .error(R.drawable.ic_logo)
                .into(imageView);
    }

    private void openImageViewer(Context context, String url) {
        if (url == null || url.isEmpty()) return;
        Intent intent = new Intent(context, ImageViewerActivity.class);
        intent.putExtra(ImageViewerActivity.EXTRA_IMAGE_URL, url);
        context.startActivity(intent);
    }

    private void bindAudioBubble(MessageViewHolder holder, String url) {
        if (holder.audioBubble == null) return;
        holder.audioBubble.setVisibility(View.VISIBLE);
        AppearanceManager.applyChatBubble(holder.itemView.getContext(), holder.audioBubble, false);
        AppearanceManager.applyChatAccentBackground(holder.itemView.getContext(), holder.audioPlay);
        holder.audioSeek.setProgressTintList(AppearanceManager.chatAccentTint(holder.itemView.getContext()));
        holder.audioSeek.setThumbTintList(AppearanceManager.chatAccentTint(holder.itemView.getContext()));
        boolean isActive = url != null && url.equals(activeAudioUrl) && activePlayer != null;
        holder.audioPlay.setText(isActive && activePlayer.isPlaying() ? "Ⅱ" : "▶");
        if (isActive) {
            activeAudioHolder = holder;
            updateActiveAudioUi();
        }
        holder.audioPlay.setOnClickListener(view -> toggleAudio(holder, url));
        holder.audioSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && activePlayer != null && url != null && url.equals(activeAudioUrl)) {
                    int target = (int) ((progress / 1000f) * activePlayer.getDuration());
                    activePlayer.seekTo(target);
                    holder.audioPosition.setText(formatDuration(target));
                }
            }

            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private void toggleAudio(MessageViewHolder holder, String url) {
        if (url == null || url.isEmpty()) return;
        if (activePlayer != null && url.equals(activeAudioUrl)) {
            if (activePlayer.isPlaying()) {
                activePlayer.pause();
                holder.audioPlay.setText("▶");
            } else {
                activePlayer.start();
                holder.audioPlay.setText("Ⅱ");
                activeAudioHolder = holder;
                audioHandler.post(audioProgressRunnable);
            }
            return;
        }

        stopActiveAudio();
        activeAudioHolder = holder;
        activeAudioUrl = url;
        activePlayer = new MediaPlayer();
        holder.audioPlay.setText("...");
        try {
            activePlayer.setDataSource(url);
            activePlayer.setOnPreparedListener(player -> {
                holder.audioDuration.setText(formatDuration(player.getDuration()));
                holder.audioPlay.setText("Ⅱ");
                player.start();
                audioHandler.post(audioProgressRunnable);
            });
            activePlayer.setOnCompletionListener(player -> {
                holder.audioPlay.setText("▶");
                holder.audioSeek.setProgress(0);
                holder.audioPosition.setText("0:00");
                stopActiveAudio();
            });
            activePlayer.prepareAsync();
        } catch (Exception error) {
            stopActiveAudio();
            Toast.makeText(holder.itemView.getContext(), "Voice note play nahi ho pa raha.", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateActiveAudioUi() {
        if (activePlayer == null || activeAudioHolder == null) return;
        try {
            int duration = Math.max(activePlayer.getDuration(), 1);
            int position = activePlayer.getCurrentPosition();
            activeAudioHolder.audioDuration.setText(formatDuration(duration));
            activeAudioHolder.audioPosition.setText(formatDuration(position));
            activeAudioHolder.audioSeek.setProgress((int) ((position * 1000L) / duration));
        } catch (Exception ignored) {
        }
    }

    private void stopActiveAudio() {
        audioHandler.removeCallbacks(audioProgressRunnable);
        if (activeAudioHolder != null && activeAudioHolder.audioPlay != null) activeAudioHolder.audioPlay.setText("▶");
        if (activePlayer != null) {
            try {
                activePlayer.stop();
            } catch (Exception ignored) {
            }
            activePlayer.release();
        }
        activePlayer = null;
        activeAudioHolder = null;
        activeAudioUrl = null;
    }

    private String formatDuration(int millis) {
        int totalSeconds = Math.max(0, millis / 1000);
        return String.format(Locale.getDefault(), "%d:%02d", totalSeconds / 60, totalSeconds % 60);
    }

    static class MessageViewHolder extends RecyclerView.ViewHolder {
        final TextView sender;
        final TextView message;
        final LinearLayout messageBubble;
        final TextView mediaAction;
        final TextView timestamp;
        final ImageView image;
        final TextView txtSeen;
        final TextView txtReaction;
        final LinearLayout replyBlock;
        final TextView txtReplySender;
        final TextView txtReplyText;
        final LinearLayout audioBubble;
        final TextView audioPlay;
        final SeekBar audioSeek;
        final TextView audioPosition;
        final TextView audioDuration;

        MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            messageBubble = itemView.findViewById(R.id.messageBubble);
            sender = itemView.findViewById(R.id.txtSender);
            TextView textMessage = itemView.findViewById(R.id.txtMessage);
            message = textMessage != null ? textMessage : itemView.findViewById(R.id.txtTypingBubble);
            mediaAction = itemView.findViewById(R.id.txtMediaAction);
            timestamp = itemView.findViewById(R.id.txtTimestamp);
            image = itemView.findViewById(R.id.imgMedia);
            txtSeen = itemView.findViewById(R.id.txtSeen);
            txtReaction = itemView.findViewById(R.id.txtReaction);
            replyBlock = itemView.findViewById(R.id.replyBlock);
            txtReplySender = itemView.findViewById(R.id.txtReplySender);
            txtReplyText = itemView.findViewById(R.id.txtReplyText);
            audioBubble = itemView.findViewById(R.id.audioBubble);
            audioPlay = itemView.findViewById(R.id.btnAudioPlay);
            audioSeek = itemView.findViewById(R.id.audioSeek);
            audioPosition = itemView.findViewById(R.id.txtAudioPosition);
            audioDuration = itemView.findViewById(R.id.txtAudioDuration);
        }
    }
}
