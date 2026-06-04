package com.navkunj.ishqify;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaPlayer;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.net.URL;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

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

    private static final int TYPE_SENT = 1;
    private static final int TYPE_RECEIVED = 2;
    private static final int TYPE_TYPING = 3;

    private final List<Message> messages;
    private final String currentSender;
    private final String currentRole;
    private final MessageActionListener actionListener;
    private ReactionListener reactionListener;
    private ReplyListener replyListener;
    private boolean partnerTyping = false;

    // Selection mode
    private boolean selectionMode = false;
    private final Set<String> selectedKeys = new HashSet<>();
    private SelectionModeCallback selectionCallback;

    private final ExecutorService imageExecutor = Executors.newFixedThreadPool(2);
    private final SimpleDateFormat timeFormat =
            new SimpleDateFormat("h:mm a", Locale.getDefault());

    public interface SelectionModeCallback {
        void onSelectionChanged(Set<String> selectedKeys, List<Message> allMessages, View anchorView);
        void onSelectionModeEnded();
    }

    public ChatAdapter(
            List<Message> messages,
            String currentSender,
            String currentRole,
            MessageActionListener actionListener
    ) {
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
        if (partnerTyping && position == messages.size()) {
            return TYPE_TYPING;
        }
        Message message = messages.get(position);
        return currentSender.equalsIgnoreCase(message.sender) ? TYPE_SENT : TYPE_RECEIVED;
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_TYPING) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_typing_indicator, parent, false);
            return new MessageViewHolder(view);
        }
        int layout = viewType == TYPE_SENT
                ? R.layout.item_sent_message
                : R.layout.item_received_message;
        View view = LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
        return new MessageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        if (getItemViewType(position) == TYPE_TYPING) {
            if (holder.message != null) {
                String partnerRole = "Nav".equals(currentRole) ? "Anu" : "Nav";
                holder.message.setText(partnerRole + " is typing...");
            }
            return;
        }

        Message message = messages.get(position);
        boolean sentByCurrentUser = currentSender.equalsIgnoreCase(message.sender);
        String partnerRole = "Nav".equals(currentRole) ? "Anu" : "Nav";

        holder.sender.setText(sentByCurrentUser ? "You \u2661" : partnerRole + " \u2661");
        holder.timestamp.setText(timeFormat.format(new Date(message.time)));

        // Selection highlight
        boolean selected = selectedKeys.contains(message.key);
        holder.itemView.setAlpha(selected ? 0.55f : 1.0f);
        holder.itemView.setBackgroundColor(selected ? 0x33FF80CC : 0x00000000);

        // Reset views
        holder.image.setVisibility(View.GONE);
        holder.mediaAction.setVisibility(View.GONE);

        // Seen status (only on sent messages)
        if (holder.txtSeen != null) {
            if (sentByCurrentUser && !message.deleted) {
                holder.txtSeen.setVisibility(View.VISIBLE);
                holder.txtSeen.setText(message.seen ? "Seen \u2661" : "Sent \u00b7\u00b7");
                holder.txtSeen.setTextColor(message.seen ? 0xFFFFB3DE : 0xFFCCBBCC);
            } else {
                holder.txtSeen.setVisibility(View.GONE);
            }
        }

        // Reaction display
        if (holder.txtReaction != null) {
            boolean hasReaction = message.reaction != null && !message.reaction.isEmpty();
            holder.txtReaction.setVisibility(hasReaction ? View.VISIBLE : View.GONE);
            if (hasReaction) holder.txtReaction.setText(message.reaction);
        }

        // Reply preview block
        if (holder.replyBlock != null) {
            boolean hasReply = message.replyText != null && !message.replyText.isEmpty();
            holder.replyBlock.setVisibility(hasReply ? View.VISIBLE : View.GONE);
            if (hasReply) {
                String replierName = message.replySender != null && message.replySender.equalsIgnoreCase(currentSender)
                        ? "You" : partnerRole;
                if (holder.txtReplySender != null) holder.txtReplySender.setText(replierName + " \u2661");
                if (holder.txtReplyText != null) {
                    String preview = message.replyText.length() > 60
                            ? message.replyText.substring(0, 60) + "..." : message.replyText;
                    holder.txtReplyText.setText(preview);
                }
            }
        }

        // Manual 800ms long press + tap handling
        final android.os.Handler longPressHandler = new android.os.Handler(android.os.Looper.getMainLooper());
        final Runnable[] longPressRunnable = {null};
        final boolean[] longPressTriggered = {false};

        holder.itemView.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    longPressTriggered[0] = false;
                    longPressRunnable[0] = () -> {
                        longPressTriggered[0] = true;
                        if (selectionMode) {
                            // In selection mode, long press does nothing extra
                            return;
                        }
                        handleLongPress(holder, message, sentByCurrentUser);
                    };
                    longPressHandler.postDelayed(longPressRunnable[0], 800);
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    longPressHandler.removeCallbacks(longPressRunnable[0]);
                    if (!longPressTriggered[0] && event.getActionMasked() == MotionEvent.ACTION_UP) {
                        // Single tap — toggle selection if in selection mode
                        if (selectionMode && message.key != null) {
                            toggleSelection(message.key);
                            int pos = holder.getBindingAdapterPosition();
                            if (pos != androidx.recyclerview.widget.RecyclerView.NO_ID) {
                                notifyItemChanged(pos);
                            }
                            if (selectionCallback != null) {
                                if (selectedKeys.isEmpty()) {
                                    selectionMode = false;
                                    selectionCallback.onSelectionModeEnded();
                                    notifyDataSetChanged();
                                } else {
                                    selectionCallback.onSelectionChanged(selectedKeys, messages, holder.itemView);
                                }
                            }
                        }
                    }
                    break;
                case MotionEvent.ACTION_MOVE:
                    // Cancel long press if finger moves too much
                    longPressHandler.removeCallbacks(longPressRunnable[0]);
                    break;
            }
            return true;
        });

        if (message.deleted) {
            holder.message.setVisibility(View.VISIBLE);
            holder.message.setText("This message was deleted \uD83D\uDCAB");
            holder.message.setTextColor(0xFFCCBBCC);
            holder.message.setAlpha(0.7f);
            return;
        }
        holder.message.setAlpha(1.0f);
        holder.message.setTextColor(0xFFFFFFFF);

        // Edited tag
        String displayText = message.text == null ? "" : message.text;
        if (message.edited && "text".equals(message.type)) {
            displayText += "  \u270f\ufe0f";
        }

        String type = message.type == null ? "text" : message.type;
        if ("image".equals(type)) {
            holder.message.setVisibility(View.GONE);
            holder.image.setVisibility(View.VISIBLE);
            loadRemoteImage(holder.image, message.mediaUrl);
            holder.image.setOnClickListener(view -> openUrl(view.getContext(), message.mediaUrl));
        } else if ("video".equals(type)) {
            holder.message.setVisibility(View.VISIBLE);
            holder.message.setText("\uD83C\uDFAC  Video message");
            holder.mediaAction.setVisibility(View.VISIBLE);
            holder.mediaAction.setText("▶  Play video");
            holder.mediaAction.setOnClickListener(view -> openUrl(view.getContext(), message.mediaUrl));
        } else if ("voice".equals(type)) {
            holder.message.setVisibility(View.VISIBLE);
            holder.message.setText("\uD83C\uDFA4  Voice note");
            holder.mediaAction.setVisibility(View.VISIBLE);
            holder.mediaAction.setText("▶  Play voice note");
            holder.mediaAction.setOnClickListener(view -> playAudio(view.getContext(), message.mediaUrl));
        } else {
            holder.message.setVisibility(View.VISIBLE);
            holder.message.setText(displayText);
        }
    }

    private void handleLongPress(MessageViewHolder holder, Message message, boolean sentByCurrentUser) {
        if (selectionMode) return;
        // Vibrate feedback - safe for all API levels
        try {
            android.os.Vibrator vib = (android.os.Vibrator) holder.itemView.getContext()
                    .getSystemService(Context.VIBRATOR_SERVICE);
            if (vib != null && vib.hasVibrator()) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    vib.vibrate(android.os.VibrationEffect.createOneShot(40,
                            android.os.VibrationEffect.DEFAULT_AMPLITUDE));
                } else {
                    vib.vibrate(40);
                }
            }
        } catch (Exception ignored) {}
        // Enter selection mode
        selectionMode = true;
        if (message.key != null) selectedKeys.add(message.key);
        notifyDataSetChanged();
        if (selectionCallback != null) {
            selectionCallback.onSelectionChanged(selectedKeys, messages, holder.itemView);
        }
    }

    private void toggleSelection(String key) {
        if (selectedKeys.contains(key)) {
            selectedKeys.remove(key);
        } else {
            selectedKeys.add(key);
        }
    }

    // Called by ChatActivity to copy selected messages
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
        clipboard.setPrimaryClip(ClipData.newPlainText("SoulSync message", text));
        Toast.makeText(context, "Copied \uD83D\uDCCB", Toast.LENGTH_SHORT).show();
    }

    // Get first selected message (for reply)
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
        if (typing) {
            notifyItemInserted(typingPosition);
        } else {
            notifyItemRemoved(typingPosition);
        }
    }

    public boolean isPartnerTyping() {
        return partnerTyping;
    }

    @Override
    public int getItemCount() {
        return messages.size() + (partnerTyping ? 1 : 0);
    }

    private void openUrl(Context context, String url) {
        if (url == null || url.isEmpty()) return;
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        context.startActivity(intent);
    }

    private void loadRemoteImage(ImageView imageView, String url) {
        imageView.setImageDrawable(null);
        if (url == null || url.isEmpty()) return;
        imageExecutor.execute(() -> {
            try {
                Bitmap bitmap = BitmapFactory.decodeStream(new URL(url).openStream());
                imageView.post(() -> imageView.setImageBitmap(bitmap));
            } catch (Exception ignored) {
                imageView.post(() -> imageView.setImageURI(Uri.parse(url)));
            }
        });
    }

    private void playAudio(Context context, String url) {
        if (url == null || url.isEmpty()) return;
        MediaPlayer player = new MediaPlayer();
        try {
            player.setDataSource(url);
            player.setOnPreparedListener(MediaPlayer::start);
            player.setOnCompletionListener(MediaPlayer::release);
            player.prepareAsync();
        } catch (Exception error) {
            player.release();
            Toast.makeText(context, "Voice note play nahi ho pa raha.", Toast.LENGTH_SHORT).show();
        }
    }

    static class MessageViewHolder extends RecyclerView.ViewHolder {
        final TextView sender;
        final TextView message;
        final TextView mediaAction;
        final TextView timestamp;
        final ImageView image;
        final TextView txtSeen;
        final TextView txtReaction;
        final LinearLayout replyBlock;
        final TextView txtReplySender;
        final TextView txtReplyText;

        MessageViewHolder(@NonNull View itemView) {
            super(itemView);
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
        }
    }
}
