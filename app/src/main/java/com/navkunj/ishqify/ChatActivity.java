package com.navkunj.ishqify;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class ChatActivity extends AppCompatActivity {

    private static final String CLOUDINARY_CLOUD_NAME = "dudu9fqyr";
    private static final String CLOUDINARY_UPLOAD_PRESET = "soulsync_unsigned";

    private EditText messageInput;
    private ImageView actionButton;
    private RecyclerView chatRecycler;
    private ChatAdapter chatAdapter;
    private DatabaseReference messagesReference;
    private DatabaseReference roomReference;
    private ChildEventListener messagesListener;
    private final List<Message> messages = new ArrayList<>();
    private final List<String> messageKeys = new ArrayList<>();
    private String currentSenderId;
    private String roomId;
    private MediaRecorder recorder;
    private File recordingFile;
    private LinearLayout bottomBar;
    private LinearLayout recordingBar;
    private TextView recordingTimeText;
    private View[] waveViews;
    private final Handler recordingHandler = new Handler();
    private long recordingStartedAt;

    // Typing indicator
    private final Handler typingHandler = new Handler();
    private boolean isTyping = false;
    private TextView txtTypingIndicator;
    private static final long TYPING_TIMEOUT_MS = 2000;
    private PopupWindow emojiPopup;

    // Online status
    private TextView txtOnlineStatus;
    private ValueEventListener presenceListener;
    private DatabaseReference myPresenceRef;
    private DatabaseReference partnerPresenceRef;
    private Long latestPartnerPresence;
    private final Runnable refreshPresenceRunnable = new Runnable() {
        @Override
        public void run() {
            renderPartnerPresence(latestPartnerPresence);
            typingHandler.postDelayed(this, 15_000L);
        }
    };
    private boolean partnerWasOnline = false;
    private boolean waitingNotificationSent = false;
    private final Runnable waitingForYouRunnable = () -> {
        if (roomReference == null || !NotificationPreferences.isRomanticEnabled(this)) return;
        String myRole = ChatSession.getDisplayName(this);
        String partnerRole = "Nav".equals(myRole) ? "Anu" : "Nav";
        roomReference.child("waitingForYou").child(partnerRole).setValue(myRole);
        NotificationRequestWriter.requestWaitingPush(this, roomId, partnerRole, myRole);
    };

    // Reply state
    private Message replyingToMessage = null;
    private LinearLayout replyPreviewBar;
    private TextView txtReplyPreviewSender;
    private TextView txtReplyPreviewText;
    private ImageView btnCancelReply;

    // Selection mode bar
    private LinearLayout selectionBar;
    private TextView btnSelectionReply;
    private TextView btnSelectionEdit;
    private TextView btnSelectionCopy;
    private TextView btnSelectionDelete;
    private TextView txtSelectionCount;

    private final ActivityResultLauncher<String[]> mediaPicker =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) uploadMedia(uri);
            });

    private final ActivityResultLauncher<String> recordAudioPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) toggleVoiceRecording();
                else Toast.makeText(this, "Voice message ke liye mic permission chahiye.", Toast.LENGTH_SHORT).show();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);
        MotionUtils.applyScreenTransition(this);
        AppearanceManager.applyChatWallpaper(this, findViewById(R.id.chatBgImage));
        AppearanceManager.tintChatOverlay(this, findViewById(R.id.chatThemeOverlay));

        findViewById(R.id.btnBackChat).setOnClickListener(view ->
                getOnBackPressedDispatcher().onBackPressed());

        messageInput = findViewById(R.id.etMessage);
        actionButton = findViewById(R.id.btnSend);
        chatRecycler = findViewById(R.id.chatRecycler);
        MotionUtils.setupRecyclerMotion(chatRecycler);
        bottomBar = findViewById(R.id.bottomBar);
        recordingBar = findViewById(R.id.recordingBar);
        recordingTimeText = findViewById(R.id.txtRecordingTime);
        txtTypingIndicator = findViewById(R.id.txtTypingIndicator);
        txtOnlineStatus = findViewById(R.id.txtOnlineStatus);
        replyPreviewBar = findViewById(R.id.replyPreviewBar);
        txtReplyPreviewSender = findViewById(R.id.txtReplyPreviewSender);
        txtReplyPreviewText = findViewById(R.id.txtReplyPreviewText);
        btnCancelReply = findViewById(R.id.btnCancelReply);
        selectionBar = findViewById(R.id.selectionBar);
        btnSelectionReply = findViewById(R.id.btnSelectionReply);
        btnSelectionEdit = findViewById(R.id.btnSelectionEdit);
        btnSelectionCopy = findViewById(R.id.btnSelectionCopy);
        btnSelectionDelete = findViewById(R.id.btnSelectionDelete);
        txtSelectionCount = findViewById(R.id.txtSelectionCount);
        if (txtTypingIndicator != null) txtTypingIndicator.setVisibility(View.GONE);
        applyChatThemeAccents();
        setupEmojiButton();

        waveViews = new View[]{
                findViewById(R.id.wave1), findViewById(R.id.wave2), findViewById(R.id.wave3),
                findViewById(R.id.wave4), findViewById(R.id.wave5), findViewById(R.id.wave6),
                findViewById(R.id.wave7)
        };
        currentSenderId = DeviceIdentity.getOrCreate(this);
        SharedRoomMembership.ensure(this);

        setupPartnerHeader();
        setupMessagesList();
        openPairedRoom();
        updateActionButton();

        View attachButton = findViewById(R.id.btnAttach);
        View cancelVoiceButton = findViewById(R.id.btnCancelVoice);
        View sendVoiceButton = findViewById(R.id.btnSendVoice);
        attachButton.setOnClickListener(view -> showAttachOptions());
        cancelVoiceButton.setOnClickListener(view -> cancelVoiceRecording());
        sendVoiceButton.setOnClickListener(view -> stopAndSendVoiceRecording());
        MotionUtils.addPressScale(attachButton);
        MotionUtils.addPressScale(actionButton);
        MotionUtils.addPressScale(cancelVoiceButton);
        MotionUtils.addPressScale(sendVoiceButton);

        if (btnCancelReply != null) {
            btnCancelReply.setOnClickListener(v -> clearReply());
        }

        // Selection bar actions
        if (btnSelectionReply != null) {
            btnSelectionReply.setOnClickListener(v -> {
                Message selected = chatAdapter.getFirstSelectedMessage();
                if (selected != null) startReply(selected);
                chatAdapter.exitSelectionMode();
                hideSelectionBar();
            });
        }
        if (btnSelectionEdit != null) {
            btnSelectionEdit.setOnClickListener(v -> {
                Message selected = chatAdapter.getFirstSelectedMessage();
                if (selected != null && isEditableText(selected)
                        && selected.sender.equalsIgnoreCase(currentSenderId)) {
                    chatAdapter.exitSelectionMode();
                    hideSelectionBar();
                    showEditDialog(selected);
                } else {
                    Toast.makeText(this, "Only your own text messages can be edited", Toast.LENGTH_SHORT).show();
                }
            });
        }
        if (btnSelectionCopy != null) {
            btnSelectionCopy.setOnClickListener(v -> {
                chatAdapter.copySelectedToClipboard(this);
                chatAdapter.exitSelectionMode();
                hideSelectionBar();
            });
        }
        if (btnSelectionDelete != null) {
            btnSelectionDelete.setOnClickListener(v -> deleteSelectedMessages());
        }

        messageInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateActionButton();
                updateTypingStatus(s.length() > 0);
            }
            @Override public void afterTextChanged(Editable editable) {}
        });

        actionButton.setOnClickListener(view -> {
            if (hasMessageText()) sendTextMessage();
            else requestOrToggleVoiceRecording();
        });

        keepInputAboveKeyboard();
    }

    private void applyChatThemeAccents() {
        AppearanceManager.applyChatAccentBackground(this, actionButton);
        AppearanceManager.applyChatAccentBackground(this, findViewById(R.id.btnSendVoice));
        AppearanceManager.applyChatAccentText(this, txtTypingIndicator);
        AppearanceManager.applyChatAccentText(this, txtOnlineStatus);
    }

    // ==================== TYPING INDICATOR ====================

    private void updateTypingStatus(boolean typing) {
        if (roomReference == null) return;
        String myRole = ChatSession.getDisplayName(this);
        DatabaseReference typingRef = roomReference.child("typing").child(myRole);

        if (typing) {
            if (!isTyping) {
                isTyping = true;
                typingRef.setValue(true);
            }
            typingHandler.removeCallbacks(stopTypingRunnable);
            typingHandler.postDelayed(stopTypingRunnable, TYPING_TIMEOUT_MS);
        } else {
            typingHandler.removeCallbacks(stopTypingRunnable);
            if (isTyping) {
                isTyping = false;
                typingRef.setValue(false);
            }
        }
    }

    private final Runnable stopTypingRunnable = () -> {
        if (roomReference == null) return;
        String myRole = ChatSession.getDisplayName(this);
        roomReference.child("typing").child(myRole).setValue(false);
        isTyping = false;
    };

    private void listenForTyping() {
        String myRole = ChatSession.getDisplayName(this);
        String partnerRole = "Nav".equals(myRole) ? "Anu" : "Nav";
        roomReference.child("typing").child(partnerRole)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Boolean typing = snapshot.getValue(Boolean.class);
                        if (chatAdapter != null) {
                            boolean isPartnerTyping = Boolean.TRUE.equals(typing);
                            chatAdapter.setPartnerTyping(isPartnerTyping);
                            if (isPartnerTyping) scrollToBottomAlive();
                        }
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    // ==================== ONLINE PRESENCE ====================

    private void setupPresence() {
        if (roomReference == null) return;
        String myRole = ChatSession.getDisplayName(this);
        myPresenceRef = roomReference.child("presence").child(myRole);
        DatabaseReference connectedRef = FirebaseDatabase.getInstance().getReference(".info/connected");

        connectedRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Boolean connected = snapshot.getValue(Boolean.class);
                if (Boolean.TRUE.equals(connected)) {
                    updateMyPresenceNow();
                    myPresenceRef.onDisconnect().setValue(System.currentTimeMillis());
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });

        // Listen to partner's presence
        String partnerRole = "Nav".equals(myRole) ? "Anu" : "Nav";
        partnerPresenceRef = roomReference.child("presence").child(partnerRole);
        presenceListener = new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        latestPartnerPresence = snapshot.getValue(Long.class);
                        boolean partnerOnline = isPresenceOnline(latestPartnerPresence);
                        handleWaitingForYouState(partnerRole, partnerOnline);
                        renderPartnerPresence(latestPartnerPresence);
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                };
        partnerPresenceRef.addValueEventListener(presenceListener);
        typingHandler.removeCallbacks(refreshPresenceRunnable);
        typingHandler.post(refreshPresenceRunnable);
    }

    private void updateMyPresenceNow() {
        PresenceManager.updateNow(this);
    }

    private boolean isPresenceOnline(Long timestamp) {
        return timestamp != null && Math.abs(System.currentTimeMillis() - Math.abs(timestamp)) < 60_000L;
    }

    private void renderPartnerPresence(Long timestamp) {
        if (txtOnlineStatus == null) return;
        if (timestamp == null) {
            txtOnlineStatus.setText("Last seen unknown");
            txtOnlineStatus.setTextColor(0xFFCCBBCC);
            return;
        }
        long lastSeen = Math.abs(timestamp);
        if (System.currentTimeMillis() - lastSeen < 60_000L) {
            txtOnlineStatus.setText("\u2022 Online");
            txtOnlineStatus.setTextColor(0xFF9CFFB0);
        } else {
            txtOnlineStatus.setText("Last seen " + formatLastSeen(lastSeen));
            txtOnlineStatus.setTextColor(0xFFCCBBCC);
        }
    }

    private String formatLastSeen(long timestamp) {
        long diffMs = System.currentTimeMillis() - timestamp;
        long diffMin = diffMs / 60000;
        if (diffMin < 1) return "just now";
        if (diffMin < 60) return diffMin + " min ago";
        long diffHr = diffMin / 60;
        if (diffHr < 24) return diffHr + "h ago";
        return (diffHr / 24) + "d ago";
    }

    // ==================== SEEN STATUS ====================

    private void markMessagesAsSeen() {
        if (messagesReference == null) return;
        UnreadMessageStore.clear(this);
        String myRole = ChatSession.getDisplayName(this);
        for (int i = 0; i < messages.size(); i++) {
            Message msg = messages.get(i);
            if (!msg.seen && !msg.sender.equalsIgnoreCase(currentSenderId) && !msg.deleted) {
                // This is a received message that hasn't been seen
                messagesReference.child(msg.key).child("seen").setValue(true);
            }
        }
    }

    // ==================== REPLY ====================

    private void startReply(Message message) {
        replyingToMessage = message;
        if (replyPreviewBar != null) {
            replyPreviewBar.setVisibility(View.VISIBLE);
            String myRole = ChatSession.getDisplayName(this);
            boolean isMyMessage = message.sender.equalsIgnoreCase(currentSenderId);
            if (txtReplyPreviewSender != null)
                txtReplyPreviewSender.setText(isMyMessage ? "You \u2661" : (("Nav".equals(myRole) ? "Anu" : "Nav") + " \u2661"));
            if (txtReplyPreviewText != null) {
                String preview = message.text != null && !message.text.isEmpty() ? message.text : "[media]";
                if (preview.length() > 55) preview = preview.substring(0, 55) + "...";
                txtReplyPreviewText.setText(preview);
            }
        }
        messageInput.requestFocus();
    }

    private void clearReply() {
        replyingToMessage = null;
        if (replyPreviewBar != null) replyPreviewBar.setVisibility(View.GONE);
    }

    // ==================== SELECTION MODE ====================

    private void hideSelectionBar() {
        if (selectionBar != null) selectionBar.setVisibility(View.GONE);
    }

    private void showSelectionBar(Set<String> selectedKeys, View anchorView) {
        if (selectionBar == null) return;
        selectionBar.setVisibility(View.VISIBLE);
        if (txtSelectionCount != null)
            txtSelectionCount.setText(selectedKeys.size() + " selected");

        // Position the floating bar near the selected message
        if (anchorView != null) {
            anchorView.post(() -> {
                try {
                    // Get anchor position relative to the root chatLayout
                    View rootLayout = findViewById(R.id.chatLayout);
                    if (rootLayout == null) return;

                    int[] anchorPos = new int[2];
                    int[] rootPos = new int[2];
                    anchorView.getLocationOnScreen(anchorPos);
                    rootLayout.getLocationOnScreen(rootPos);

                    // Y of anchor relative to chatLayout
                    float anchorRelY = anchorPos[1] - rootPos[1];

                    selectionBar.measure(
                            View.MeasureSpec.makeMeasureSpec(rootLayout.getWidth(), View.MeasureSpec.AT_MOST),
                            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
                    );
                    int barH = selectionBar.getMeasuredHeight();

                    // Place bar just above the message; clamp within screen
                    float targetY = anchorRelY - barH - 8;
                    float minY = 60 * getResources().getDisplayMetrics().density;
                    float maxY = rootLayout.getHeight() - barH
                            - 140 * getResources().getDisplayMetrics().density;
                    selectionBar.setY(Math.max(minY, Math.min(targetY, maxY)));
                } catch (Exception ignored) {}
            });
        }

        // Show Edit only when exactly one own editable text message is selected
        if (btnSelectionEdit != null) {
            boolean showEdit = false;
            if (selectedKeys.size() == 1) {
                for (Message m : messages) {
                    if (selectedKeys.contains(m.key)
                            && m.sender.equalsIgnoreCase(currentSenderId)
                            && isEditableText(m)) {
                        showEdit = true;
                        break;
                    }
                }
            }
            btnSelectionEdit.setVisibility(showEdit ? View.VISIBLE : View.GONE);
        }
    }

    private void deleteSelectedMessages() {
        if (messagesReference == null) return;
        int count = 0;
        for (Message msg : messages) {
            if (chatAdapter.getSelectedKeys().contains(msg.key)
                    && msg.sender.equalsIgnoreCase(currentSenderId)) count++;
        }
        if (count == 0) {
            Toast.makeText(this, "Only your own messages can be deleted", Toast.LENGTH_SHORT).show();
            return;
        }
        int finalCount = count;
        new AlertDialog.Builder(this)
                .setTitle("Delete " + finalCount + " message" + (finalCount > 1 ? "s" : "") + "?")
                .setMessage("These messages will be permanently removed for everyone.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    for (Message msg : new java.util.ArrayList<>(messages)) {
                        if (chatAdapter.getSelectedKeys().contains(msg.key)
                                && msg.sender.equalsIgnoreCase(currentSenderId)) {
                            messagesReference.child(msg.key).removeValue()
                                    .addOnFailureListener(e ->
                                            Toast.makeText(this, "Delete failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                        }
                    }
                    chatAdapter.exitSelectionMode();
                    hideSelectionBar();
                })
                .show();
    }

    // ==================== CORE CHAT ====================

    private void updateActionButton() {
        if (hasMessageText()) {
            actionButton.setImageResource(R.drawable.ic_menu_send);
            actionButton.setContentDescription("Send message");
        } else {
            actionButton.setImageResource(R.drawable.ic_mic);
            actionButton.setContentDescription("Record voice message");
        }
    }

    private boolean hasMessageText() {
        return !messageInput.getText().toString().trim().isEmpty();
    }

    private void scrollToBottomAlive() {
        chatRecycler.postDelayed(() -> {
            if (chatAdapter == null || chatAdapter.getItemCount() == 0) return;
            chatRecycler.smoothScrollToPosition(chatAdapter.getItemCount() - 1);
        }, 80);
    }

    private void setupEmojiButton() {
        if (bottomBar == null || messageInput == null) return;

        ImageView emojiButton = new ImageView(this);
        emojiButton.setImageResource(R.drawable.ic_heart);
        emojiButton.setColorFilter(Color.WHITE);
        emojiButton.setBackgroundResource(R.drawable.circle_bg);
        emojiButton.setContentDescription("Emoji");
        emojiButton.setPadding(dpToPx(10), dpToPx(10), dpToPx(10), dpToPx(10));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dpToPx(42), dpToPx(42));
        params.setMarginStart(dpToPx(8));
        bottomBar.addView(emojiButton, 1, params);

        ViewGroup.LayoutParams inputParams = messageInput.getLayoutParams();
        if (inputParams instanceof LinearLayout.LayoutParams) {
            LinearLayout.LayoutParams linearParams = (LinearLayout.LayoutParams) inputParams;
            linearParams.setMarginStart(dpToPx(8));
            messageInput.setLayoutParams(linearParams);
        }

        emojiButton.setOnClickListener(v -> showEmojiPicker(emojiButton));
    }

    private void showEmojiPicker(View anchor) {
        if (emojiPopup != null && emojiPopup.isShowing()) {
            emojiPopup.dismiss();
            return;
        }

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(6);
        grid.setPadding(dpToPx(12), dpToPx(12), dpToPx(12), dpToPx(12));
        grid.setBackgroundResource(R.drawable.glass_nav_bg);

        String[] emojis = {
                "\u2764\uFE0F", "\uD83E\uDD70", "\uD83D\uDE18", "\uD83E\uDD17", "\uD83E\uDD79", "\uD83D\uDE0D",
                "\uD83D\uDC95", "\uD83D\uDC96", "\uD83D\uDC8C", "\uD83C\uDF39", "\u2728", "\uD83C\uDF19",
                "\uD83D\uDE02", "\uD83D\uDE0A", "\uD83D\uDE07", "\uD83D\uDE1A", "\uD83D\uDE0C", "\uD83D\uDE48",
                "\uD83D\uDCAB", "\uD83D\uDD25", "\uD83C\uDF80", "\uD83E\uDD7A", "\uD83D\uDC9E", "\uD83D\uDC98"
        };

        for (String emoji : emojis) {
            TextView emojiView = new TextView(this);
            emojiView.setText(emoji);
            emojiView.setTextSize(24);
            emojiView.setGravity(Gravity.CENTER);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = dpToPx(44);
            lp.height = dpToPx(42);
            emojiView.setLayoutParams(lp);
            emojiView.setOnClickListener(v -> {
                int start = Math.max(messageInput.getSelectionStart(), 0);
                int end = Math.max(messageInput.getSelectionEnd(), 0);
                messageInput.getText().replace(Math.min(start, end), Math.max(start, end), emoji);
                messageInput.requestFocus();
            });
            grid.addView(emojiView);
        }

        emojiPopup = new PopupWindow(
                grid,
                dpToPx(292),
                ViewGroup.LayoutParams.WRAP_CONTENT,
                true
        );
        emojiPopup.setOutsideTouchable(true);
        emojiPopup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        emojiPopup.setElevation(dpToPx(12));
        emojiPopup.showAsDropDown(anchor, 0, -dpToPx(250), Gravity.TOP | Gravity.START);
    }

    private void sendTextMessage() {
        String text = messageInput.getText().toString().trim();
        if (text.isEmpty() || messagesReference == null) return;
        SharedRoomMembership.ensure(this);

        Message message = new Message(currentSenderId, "text", text, "", System.currentTimeMillis());

        // Attach reply if replying
        if (replyingToMessage != null) {
            message.replyText = replyingToMessage.text != null ? replyingToMessage.text : "[media]";
            message.replySender = replyingToMessage.sender;
            clearReply();
        }

        // Stop typing
        updateTypingStatus(false);

        messagesReference.push()
                .setValue(message)
                .addOnSuccessListener(unused -> {
                    NotificationRequestWriter.requestChatPush(this, roomId);
                    if (text.equals(messageInput.getText().toString().trim())) {
                        messageInput.setText("");
                    }
                })
                .addOnFailureListener(error ->
                        Toast.makeText(this, "Message send nahi hua.", Toast.LENGTH_SHORT).show());
    }

    private void uploadMedia(Uri uri) {
        if (messagesReference == null) return;
        String mimeType = getContentResolver().getType(uri);
        String type = "image";
        if (mimeType != null && mimeType.startsWith("video")) type = "video";
        else if (mimeType != null && mimeType.startsWith("audio")) type = "voice";

        Toast.makeText(this, "Uploading " + type + "...", Toast.LENGTH_SHORT).show();
        uploadToCloudinary(uri, type, mimeType);
    }

    private void sendMediaMessage(String type, String url) {
        SharedRoomMembership.ensure(this);
        Message message = new Message(currentSenderId, type, "", url, System.currentTimeMillis());
        if (replyingToMessage != null) {
            message.replyText = replyingToMessage.text != null ? replyingToMessage.text : "[media]";
            message.replySender = replyingToMessage.sender;
            clearReply();
        }
        messagesReference.push()
                .setValue(message)
                .addOnSuccessListener(unused -> NotificationRequestWriter.requestChatPush(this, roomId))
                .addOnFailureListener(error ->
                        Toast.makeText(this, "Media message failed: " + error.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void requestOrToggleVoiceRecording() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            toggleVoiceRecording();
        } else {
            recordAudioPermission.launch(Manifest.permission.RECORD_AUDIO);
        }
    }

    private void toggleVoiceRecording() {
        if (recorder == null) startVoiceRecording();
        else stopAndSendVoiceRecording();
    }

    private void startVoiceRecording() {
        try {
            recordingFile = new File(getCacheDir(), "voice_" + System.currentTimeMillis() + ".m4a");
            recorder = new MediaRecorder();
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setOutputFile(recordingFile.getAbsolutePath());
            recorder.prepare();
            recorder.start();
            showRecordingBar();
        } catch (Exception error) {
            releaseRecorder();
            Toast.makeText(this, "Voice recording start nahi hui.", Toast.LENGTH_SHORT).show();
        }
    }

    private void stopAndSendVoiceRecording() {
        try { recorder.stop(); } catch (Exception ignored) {}
        releaseRecorder();
        hideRecordingBar();
        if (recordingFile == null || !recordingFile.exists()) return;
        uploadToCloudinary(Uri.fromFile(recordingFile), "voice", "audio/mp4");
    }

    private void releaseRecorder() {
        if (recorder != null) {
            recorder.release();
            recorder = null;
        }
    }

    private void cancelVoiceRecording() {
        try { if (recorder != null) recorder.stop(); } catch (Exception ignored) {}
        releaseRecorder();
        hideRecordingBar();
        if (recordingFile != null && recordingFile.exists()) recordingFile.delete();
        Toast.makeText(this, "Voice recording cancelled", Toast.LENGTH_SHORT).show();
    }

    private void setupPartnerHeader() {
        String myRole = ChatSession.getDisplayName(this);
        // If I am Nav, partner is Anu (girl); if I am Anu, partner is Nav (boy)
        boolean partnerIsAnu = "Nav".equals(myRole);
        String partnerName = partnerIsAnu ? "Anu \u2661" : "Nav \u2661";
        int partnerAvatar = partnerIsAnu ? R.drawable.girl : R.drawable.boy;

        TextView txtChatTitle = findViewById(R.id.txtChatTitle);
        ImageView imgPartnerAvatar = findViewById(R.id.imgPartnerAvatar);

        if (txtChatTitle != null) txtChatTitle.setText(partnerName);
        if (imgPartnerAvatar != null) imgPartnerAvatar.setImageResource(partnerAvatar);
    }

    private void setupMessagesList() {
        chatAdapter = new ChatAdapter(
                messages,
                currentSenderId,
                ChatSession.getDisplayName(this),
                this::showMessageActions
        );

        chatAdapter.setReactionListener(message -> {
            if (messagesReference == null || message.key == null) return;
            String currentReaction = message.reaction == null ? "" : message.reaction;
            String newReaction = currentReaction.isEmpty() ? "\u2764\uFE0F" : "";
            messagesReference.child(message.key).child("reaction").setValue(newReaction);
        });

        chatAdapter.setReplyListener(this::startReply);

        chatAdapter.setSelectionCallback(new ChatAdapter.SelectionModeCallback() {
            @Override
            public void onSelectionChanged(Set<String> selectedKeys, List<Message> allMessages, View anchorView) {
                showSelectionBar(selectedKeys, anchorView);
            }
            @Override
            public void onSelectionModeEnded() {
                hideSelectionBar();
            }
        });

        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        chatRecycler.setLayoutManager(layoutManager);
        chatRecycler.setAdapter(chatAdapter);
    }

    private void openPairedRoom() {
        SharedRoomMembership.ensure(this);
        roomId = ChatSession.getRoomId(this);
        if (roomId.isEmpty()) {
            String user = AppIdentity.getUser(this);
            if (AppIdentity.isValidUser(user)) {
                ChatSession.startSharedRoom(this, user);
                roomId = ChatSession.getRoomId(this);
            } else {
                startActivity(new Intent(this, IdentityActivity.class));
                finish();
                return;
            }
        }

        roomReference = FirebaseDatabase.getInstance()
                .getReference("rooms")
                .child(roomId);

        messagesReference = roomReference.child("messages");

        listenForMessages();
        listenForTyping();
        setupPresence();
    }

    private void uploadToCloudinary(Uri uri, String messageType, String mimeType) {
        new Thread(() -> {
            try {
                String resourceType = "image".equals(messageType) ? "image" : "video";
                String boundary = "SoulSyncBoundary" + UUID.randomUUID();
                URL url = new URL(String.format(
                        Locale.US,
                        "https://api.cloudinary.com/v1_1/%s/%s/upload",
                        CLOUDINARY_CLOUD_NAME,
                        resourceType
                ));

                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setDoOutput(true);
                connection.setRequestMethod("POST");
                connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

                try (OutputStream outputStream = connection.getOutputStream()) {
                    writeFormField(outputStream, boundary, "upload_preset", CLOUDINARY_UPLOAD_PRESET);
                    writeFormField(outputStream, boundary, "folder", "soulsync/" + roomId);
                    writeFileField(outputStream, boundary, uri, mimeType == null ? "application/octet-stream" : mimeType);
                    outputStream.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
                }

                int responseCode = connection.getResponseCode();
                InputStream responseStream = responseCode >= 200 && responseCode < 300
                        ? connection.getInputStream() : connection.getErrorStream();
                String response = readFully(responseStream);

                if (responseCode < 200 || responseCode >= 300) {
                    runOnUiThread(() -> Toast.makeText(this, "Cloudinary upload failed: " + response, Toast.LENGTH_LONG).show());
                    return;
                }

                String secureUrl = extractJsonString(response, "secure_url");
                if (secureUrl == null || secureUrl.isEmpty()) {
                    runOnUiThread(() -> Toast.makeText(this, "Cloudinary URL missing.", Toast.LENGTH_LONG).show());
                    return;
                }

                runOnUiThread(() -> sendMediaMessage(messageType, secureUrl));
            } catch (Exception error) {
                runOnUiThread(() -> Toast.makeText(this, "Upload failed: " + error.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void writeFormField(OutputStream outputStream, String boundary, String name, String value) throws Exception {
        outputStream.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
        outputStream.write(("Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        outputStream.write((value + "\r\n").getBytes(StandardCharsets.UTF_8));
    }

    private void writeFileField(OutputStream outputStream, String boundary, Uri uri, String mimeType) throws Exception {
        outputStream.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
        outputStream.write(("Content-Disposition: form-data; name=\"file\"; filename=\"soulsync_upload\"\r\n").getBytes(StandardCharsets.UTF_8));
        outputStream.write(("Content-Type: " + mimeType + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        try (InputStream inputStream = openUploadStream(uri)) {
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }
        }
        outputStream.write("\r\n".getBytes(StandardCharsets.UTF_8));
    }

    private InputStream openUploadStream(Uri uri) throws Exception {
        if ("file".equals(uri.getScheme())) return new FileInputStream(new File(uri.getPath()));
        InputStream inputStream = getContentResolver().openInputStream(uri);
        if (inputStream == null) throw new IllegalStateException("Cannot open selected file");
        return inputStream;
    }

    private String readFully(InputStream inputStream) throws Exception {
        if (inputStream == null) return "";
        byte[] buffer = new byte[8192];
        StringBuilder builder = new StringBuilder();
        int bytesRead;
        while ((bytesRead = inputStream.read(buffer)) != -1) {
            builder.append(new String(buffer, 0, bytesRead, StandardCharsets.UTF_8));
        }
        return builder.toString();
    }

    private String extractJsonString(String json, String key) {
        String marker = "\"" + key + "\":\"";
        int start = json.indexOf(marker);
        if (start < 0) return "";
        start += marker.length();
        int end = json.indexOf("\"", start);
        if (end < 0) return "";
        return json.substring(start, end).replace("\\/", "/");
    }

    private void listenForMessages() {
        messagesListener = new ChildEventListener() {
            @Override
            public void onChildAdded(@NonNull DataSnapshot snapshot, String previousChildName) {
                Message message = snapshot.getValue(Message.class);
                if (message == null || message.deleted) return;
                message.key = snapshot.getKey();
                messages.add(message);
                messageKeys.add(message.key);
                int insertedPosition = messages.size() - 1;
                if (chatAdapter.isPartnerTyping()) {
                    chatAdapter.notifyItemChanged(insertedPosition);
                    chatAdapter.notifyItemInserted(insertedPosition + 1);
                } else {
                    chatAdapter.notifyItemInserted(insertedPosition);
                }
                scrollToBottomAlive();
                // Mark as seen if received by current user
                if (!message.sender.equalsIgnoreCase(currentSenderId) && !message.seen) {
                    messagesReference.child(message.key).child("seen").setValue(true);
                }
            }

            @Override
            public void onChildChanged(@NonNull DataSnapshot snapshot, String previousChildName) {
                String key = snapshot.getKey();
                int index = messageKeys.indexOf(key);
                if (index < 0) return;
                Message message = snapshot.getValue(Message.class);
                if (message == null) return;
                message.key = key;
                if (message.deleted) {
                    messageKeys.remove(index);
                    messages.remove(index);
                    chatAdapter.notifyItemRemoved(index);
                    return;
                }
                messages.set(index, message);
                chatAdapter.notifyItemChanged(index);
            }

            @Override
            public void onChildRemoved(@NonNull DataSnapshot snapshot) {
                int index = messageKeys.indexOf(snapshot.getKey());
                if (index >= 0) {
                    messageKeys.remove(index);
                    messages.remove(index);
                    chatAdapter.notifyItemRemoved(index);
                }
            }

            @Override
            public void onChildMoved(@NonNull DataSnapshot snapshot, String previousChildName) {}

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ChatActivity.this, "Messages load nahi ho pa rahe.", Toast.LENGTH_SHORT).show();
            }
        };

        messagesReference.addChildEventListener(messagesListener);
    }

    private void handleWaitingForYouState(String partnerRole, boolean partnerOnline) {
        if (partnerOnline) {
            partnerWasOnline = true;
            waitingNotificationSent = false;
            typingHandler.removeCallbacks(waitingForYouRunnable);
            return;
        }

        if (partnerWasOnline && !waitingNotificationSent && NotificationPreferences.isRomanticEnabled(this)) {
            waitingNotificationSent = true;
            typingHandler.removeCallbacks(waitingForYouRunnable);
            typingHandler.postDelayed(waitingForYouRunnable, 60_000L);
        }
    }

    private void showMessageActions(Message message) {
        // In selection mode, ignore the old action dialog
        if (chatAdapter.isInSelectionMode()) return;
        if (!currentSenderId.equals(message.sender)) return;

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_message_actions, null);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .create();

        TextView editButton = dialogView.findViewById(R.id.btnEditMessage);
        TextView deleteButton = dialogView.findViewById(R.id.btnDeleteMessage);
        editButton.setVisibility(isEditableText(message) ? View.VISIBLE : View.GONE);
        editButton.setOnClickListener(view -> {
            dialog.dismiss();
            showEditDialog(message);
        });
        deleteButton.setOnClickListener(view -> {
            dialog.dismiss();
            confirmDeleteMessage(message);
        });

        dialog.show();
    }

    private boolean isEditableText(Message message) {
        return !message.deleted && "text".equals(message.type);
    }

    private void showEditDialog(Message message) {
        // Inflate our custom premium-styled edit dialog
        android.view.View dialogView = getLayoutInflater()
                .inflate(R.layout.dialog_edit_message, null);

        android.widget.EditText etEdit    = dialogView.findViewById(R.id.etEditMessage);
        android.widget.TextView charCount = dialogView.findViewById(R.id.txtCharCount);
        android.widget.TextView btnSave   = dialogView.findViewById(R.id.btnEditSave);
        android.widget.TextView btnCancel = dialogView.findViewById(R.id.btnEditCancel);

        // Pre-fill with existing text
        if (message.text != null) {
            etEdit.setText(message.text);
            etEdit.setSelection(etEdit.length());
        }

        // Live character counter
        charCount.setText(etEdit.getText().length() + " chars");
        etEdit.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int i, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int i, int b, int c) {
                charCount.setText(s.length() + " chars");
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .create();

        // Transparent window background so rounded corners of our layout show
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSave.setOnClickListener(v -> {
            String newText = etEdit.getText().toString().trim();
            if (newText.isEmpty()) {
                etEdit.setError("Message cannot be empty");
                return;
            }
            dialog.dismiss();
            editMessage(message, newText);
        });

        dialog.show();

        // Auto-show keyboard focused on the edit field
        etEdit.post(() -> {
            etEdit.requestFocus();
            android.view.inputmethod.InputMethodManager imm =
                    (android.view.inputmethod.InputMethodManager)
                            getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(etEdit,
                    android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
        });
    }

    private void editMessage(Message message, String newText) {
        message.text = newText;
        message.edited = true;
        messagesReference.child(message.key).setValue(message)
                .addOnFailureListener(error ->
                        Toast.makeText(this, "Edit failed: " + error.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void confirmDeleteMessage(Message message) {
        new AlertDialog.Builder(this)
                .setTitle("Delete message?")
                .setMessage("This will remove the message from chat view.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> deleteMessage(message))
                .show();
    }

    private void deleteMessage(Message message) {
        if (message.key == null || messagesReference == null) return;
        messagesReference.child(message.key).removeValue()
                .addOnFailureListener(error ->
                        Toast.makeText(this, "Delete failed: " + error.getMessage(), Toast.LENGTH_LONG).show());
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateMyPresenceNow();
        typingHandler.removeCallbacks(refreshPresenceRunnable);
        typingHandler.post(refreshPresenceRunnable);
        AppearanceManager.applyChatWallpaper(this, findViewById(R.id.chatBgImage));
        AppearanceManager.tintChatOverlay(this, findViewById(R.id.chatThemeOverlay));
        applyChatThemeAccents();
        if (chatAdapter != null) chatAdapter.notifyDataSetChanged();
        markMessagesAsSeen();
    }

    @Override
    protected void onPause() {
        updateMyPresenceNow();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        updateMyPresenceNow();
        typingHandler.removeCallbacks(refreshPresenceRunnable);
        if (presenceListener != null && partnerPresenceRef != null) {
            partnerPresenceRef.removeEventListener(presenceListener);
        }
        if (messagesListener != null && messagesReference != null) {
            messagesReference.removeEventListener(messagesListener);
        }
        typingHandler.removeCallbacks(stopTypingRunnable);
        typingHandler.removeCallbacks(waitingForYouRunnable);
        if (roomReference != null && isTyping) {
            String myRole = ChatSession.getDisplayName(this);
            roomReference.child("typing").child(myRole).setValue(false);
        }
        releaseRecorder();
        super.onDestroy();
    }

    private void keepInputAboveKeyboard() {
        View chatLayout = findViewById(R.id.chatLayout);
        int originalBottomPadding = bottomBar.getPaddingBottom();

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        ViewCompat.setOnApplyWindowInsetsListener(chatLayout, (view, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets keyboard = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            int bottom = originalBottomPadding + Math.max(systemBars.bottom, keyboard.bottom);

            bottomBar.setPadding(bottomBar.getPaddingLeft(), bottomBar.getPaddingTop(), bottomBar.getPaddingRight(), bottom);
            recordingBar.setPadding(recordingBar.getPaddingLeft(), recordingBar.getPaddingTop(), recordingBar.getPaddingRight(), bottom);

            return windowInsets;
        });

        ViewCompat.requestApplyInsets(chatLayout);
    }

    private void showAttachOptions() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_attach_options, null);
        AlertDialog dialog = new AlertDialog.Builder(this).setView(dialogView).create();
        dialogView.findViewById(R.id.optionPhoto).setOnClickListener(view -> {
            dialog.dismiss();
            mediaPicker.launch(new String[]{"image/*"});
        });
        dialogView.findViewById(R.id.optionVideo).setOnClickListener(view -> {
            dialog.dismiss();
            mediaPicker.launch(new String[]{"video/*"});
        });
        dialogView.findViewById(R.id.optionAudio).setOnClickListener(view -> {
            dialog.dismiss();
            mediaPicker.launch(new String[]{"audio/*"});
        });
        dialog.setOnShowListener(d -> {
            Window shownWindow = dialog.getWindow();
            if (shownWindow != null) {
                shownWindow.setGravity(Gravity.BOTTOM);
                shownWindow.setBackgroundDrawableResource(android.R.color.transparent);
            }
        });
        dialog.show();
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private void showRecordingBar() {
        bottomBar.setVisibility(View.GONE);
        recordingBar.setVisibility(View.VISIBLE);
        recordingBar.setAlpha(0f);
        recordingBar.setTranslationY(dpToPx(12));
        recordingBar.animate().alpha(1f).translationY(0f).setDuration(180).start();
        recordingStartedAt = System.currentTimeMillis();
        recordingHandler.post(recordingTick);
    }

    private void hideRecordingBar() {
        recordingHandler.removeCallbacks(recordingTick);
        recordingBar.setVisibility(View.GONE);
        bottomBar.setVisibility(View.VISIBLE);
    }

    @Override
    public void finish() {
        super.finish();
        MotionUtils.applyBackTransition(this);
    }

    private final Runnable recordingTick = new Runnable() {
        @Override
        public void run() {
            long elapsed = Math.max(0, System.currentTimeMillis() - recordingStartedAt);
            long seconds = elapsed / 1000;
            recordingTimeText.setText(String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60));
            for (int i = 0; i < waveViews.length; i++) {
                int height = 12 + (int) ((Math.abs(Math.sin((elapsed / 180.0) + i)) * 26));
                LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) waveViews[i].getLayoutParams();
                params.height = height;
                waveViews[i].setLayoutParams(params);
            }
            recordingHandler.postDelayed(this, 120);
        }
    };
}
