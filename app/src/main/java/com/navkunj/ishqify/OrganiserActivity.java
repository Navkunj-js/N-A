package com.navkunj.ishqify;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

/**
 * Organiser — the shared relationship control center.
 * Sections: Love Line (connect/break) and Mood Settings (12 moods).
 * Everything here writes to Firebase under rooms/{roomId}/... and syncs
 * in realtime to both partners' Home screens.
 *
 * Does NOT touch Chat, Memories, Notifications, Profile sync, or the
 * Love Line backend logic itself (LoveLineView / listenForLoveLine in
 * MainActivity) — it only writes to the same loveLine + moods nodes that
 * already exist / are defined for this feature.
 */
public class OrganiserActivity extends AppCompatActivity {

    private String currentUser;
    private String roomId;

    private TextView loveLineStatusText;
    private TextView currentMoodText;

    private DatabaseReference loveLineReference;
    private ValueEventListener loveLineListener;
    private DatabaseReference moodsReference;
    private ValueEventListener moodsListener;
    private MoodManager.Mood currentMood = MoodManager.Mood.empty();
    private String brokenBy = "";
    private View connectBtn;
    private View breakBtn;
    private final View[] moodChips = new View[0];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_organiser);
        MotionUtils.applyScreenTransition(this);

        currentUser = AppIdentity.getUser(this);
        if (!AppIdentity.isValidUser(currentUser)) {
            startActivity(new android.content.Intent(this, IdentityActivity.class));
            finish();
            return;
        }

        roomId = ChatSession.getRoomId(this);
        if (roomId == null || roomId.isEmpty()) {
            roomId = ChatSession.getSharedRoomId();
        }

        bindHeader();
        bindLoveLineSection();
        bindMoodSection();
        runEntranceAnimation();
    }

    private void bindHeader() {
        ImageView backButton = findViewById(R.id.btnBackOrganiser);
        backButton.setOnClickListener(v -> finish());
        MotionUtils.addPressScale(backButton);
    }

    // ───────────────────────── Love Line ─────────────────────────

    private void bindLoveLineSection() {
        loveLineStatusText = findViewById(R.id.loveLineStatusText);
        connectBtn = findViewById(R.id.btnLoveLineConnect);
        breakBtn = findViewById(R.id.btnLoveLineBreak);

        connectBtn.setOnClickListener(v -> {

            if (!brokenBy.isEmpty() && !currentUser.equals(brokenBy)) {
                showLoveLineLockedToast();
                return;
            }

            updateLoveLine(true);
        });


        breakBtn.setOnClickListener(v -> {

            if (!brokenBy.isEmpty() && !currentUser.equals(brokenBy)) {
                showLoveLineLockedToast();
                return;
            }

            updateLoveLine(false);
        });
        MotionUtils.addPressScale(connectBtn);
        MotionUtils.addPressScale(breakBtn);

        listenForLoveLine();
    }

    private void listenForLoveLine() {
        loveLineReference = FirebaseDatabase.getInstance()
                .getReference("rooms")
                .child(roomId)
                .child("loveLine");
        loveLineListener = new ValueEventListener() {
            @Override
            public void onDataChange(@androidx.annotation.NonNull DataSnapshot snapshot) {
                if (isFinishing() || isDestroyedSafe()) return;
                Boolean connected = snapshot.child("connected").getValue(Boolean.class);
                brokenBy = snapshot.child("brokenBy")
                        .getValue(String.class);

                if (brokenBy == null) {
                    brokenBy = "";
                }
                boolean isConnected = connected == null || connected;
                if (loveLineStatusText != null) {
                    loveLineStatusText.setText(
                            isConnected
                                    ? "Status: Connected ❤️"
                                    : "Status: Broken 💔"
                    );
                }
                if (!isConnected) {

                    if (currentUser.equals(brokenBy)) {

                        connectBtn.setAlpha(1f);
                        breakBtn.setAlpha(0.5f);

                    } else {

                        connectBtn.setAlpha(0.5f);
                        breakBtn.setAlpha(0.5f);

                    }

                } else {

                    connectBtn.setAlpha(0.5f);
                    breakBtn.setAlpha(1f);

                }
            }

            @Override
            public void onCancelled(@androidx.annotation.NonNull DatabaseError error) {
            }
        };
        loveLineReference.addValueEventListener(loveLineListener);
    }
    private void showLoveLineLockedToast() {

        String message;

        if ("Nav".equals(brokenBy)) {

            message =
                    "💔 This heart was broken by Nav\n\n" +
                            "Only he can reconnect it.";

        } else {

            message =
                    "💔 This heart was broken by Anu\n\n" +
                            "Only she can reconnect it.";

        }

        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
    private void updateLoveLine(boolean connected) {
        Map<String, Object> value = new HashMap<>();

        value.put("connected", connected);
        value.put("updatedBy", currentUser);
        value.put("updatedAt", System.currentTimeMillis());

        if (!connected) {

            value.put("brokenBy", currentUser);
            value.put("brokenAt", System.currentTimeMillis());

        } else {

            value.put("brokenBy", "");
            value.put("brokenAt", 0L);

        }

        FirebaseDatabase.getInstance()
                .getReference("rooms")
                .child(roomId)
                .child("loveLine")
                .setValue(value)
                .addOnSuccessListener(unused -> Toast.makeText(
                        this,
                        connected ? "Love Line connected ❤️" : "Love Line broken 💔",
                        Toast.LENGTH_SHORT
                ).show())
                .addOnFailureListener(error -> Toast.makeText(
                        this,
                        "Love Line update failed: " + error.getMessage(),
                        Toast.LENGTH_LONG
                ).show());
    }

    // ───────────────────────── Mood Settings ─────────────────────────

    private void bindMoodSection() {
        currentMoodText = findViewById(R.id.currentMoodText);
        View moodSettingsSection = findViewById(R.id.moodSettingsSection);

        moodSettingsSection.setOnClickListener(v -> showMoodPickerDialog());
        MotionUtils.addPressScale(moodSettingsSection);

        listenForMyMood();
    }

    private void showMoodPickerDialog() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_mood_picker);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
            window.getAttributes().windowAnimations = R.style.DialogAnimation;
        }

        RecyclerView recyclerView = dialog.findViewById(R.id.moodRecyclerView);
        recyclerView.setLayoutManager(new GridLayoutManager(this, 3));
        
        MoodSelectionAdapter adapter = new MoodSelectionAdapter(MoodManager.options(), currentMood, mood -> {
            selectMood(mood);
            dialog.dismiss();
        });
        recyclerView.setAdapter(adapter);

        dialog.findViewById(R.id.btnCancelMood).setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private void selectMood(MoodManager.MoodOption option) {
        MoodManager.setMood(roomId, currentUser, option.emoji, option.label, (success, message) -> runOnUiThread(() -> {
            if (success) {
                Toast.makeText(this, "Mood set: " + option.display(), Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Couldn't save mood: " + message, Toast.LENGTH_LONG).show();
            }
        }));
    }

    private void listenForMyMood() {
        moodsReference = MoodManager.moodRef(roomId, currentUser);
        moodsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@androidx.annotation.NonNull DataSnapshot snapshot) {
                if (isFinishing() || isDestroyedSafe()) return;
                currentMood = MoodManager.fromSnapshot(snapshot);
                highlightSelectedMood(currentMood);
                if (currentMoodText != null) {
                    currentMoodText.setText(snapshot.exists()
                            ? "Currently feeling: " + currentMood.emoji + " " + currentMood.label
                            : "Pick how you're feeling right now");
                }
            }

            @Override
            public void onCancelled(@androidx.annotation.NonNull DatabaseError error) {
            }
        };
        moodsReference.addValueEventListener(moodsListener);
    }

    private void highlightSelectedMood(MoodManager.Mood mood) {
        // Mood chips removed from layout, selection handled inside dialog adapter
    }

    private boolean isDestroyedSafe() {
        return android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.JELLY_BEAN_MR1 && isDestroyed();
    }

    private void runEntranceAnimation() {
        View[] views = {
                findViewById(R.id.loveLineSection),
                findViewById(R.id.moodSettingsSection)
        };
        MotionUtils.revealStaggered(views, 100, 80);
    }

    @Override
    public void finish() {
        super.finish();
        MotionUtils.applyBackTransition(this);
    }

    @Override
    protected void onDestroy() {
        if (loveLineReference != null && loveLineListener != null) {
            loveLineReference.removeEventListener(loveLineListener);
        }
        if (moodsReference != null && moodsListener != null) {
            moodsReference.removeEventListener(moodsListener);
        }
        super.onDestroy();
    }
}
