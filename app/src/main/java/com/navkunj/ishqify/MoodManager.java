package com.navkunj.ishqify;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Shared mood system used by the Organiser page (to set a mood) and the
 * Home "Today's Mood" card (to display both partners' moods in realtime).
 *
 * Firebase path: rooms/{roomId}/moods/{role}
 *   - emoji      (String)
 *   - label      (String)
 *   - updatedAt  (long)
 */
public final class MoodManager {

    public static final class MoodOption {
        public final String emoji;
        public final String label;

        public MoodOption(String emoji, String label) {
            this.emoji = emoji;
            this.label = label;
        }

        public String display() {
            return emoji + " " + label;
        }
    }

    public static final class Mood {
        public final String emoji;
        public final String label;
        public final long updatedAt;

        Mood(String emoji, String label, long updatedAt) {
            this.emoji = emoji == null || emoji.isEmpty() ? "💭" : emoji;
            this.label = label == null || label.isEmpty() ? "Not set yet" : label;
            this.updatedAt = updatedAt;
        }

        public static Mood empty() {
            return new Mood("", "", 0L);
        }
    }

    public interface SaveCallback {
        void onComplete(boolean success, String message);
    }

    private MoodManager() {
    }

    /** Ordered list of moods available for selection in the Organiser page. */
    public static MoodOption[] options() {
        return new MoodOption[]{
                new MoodOption("\uD83D\uDE0D", "In Love"),
                new MoodOption("\uD83D\uDE0A", "Happy"),
                new MoodOption("\uD83E\uDD70", "Missing You"),
                new MoodOption("\uD83D\uDE18", "Romantic"),
                new MoodOption("\uD83E\uDD17", "Caring"),
                new MoodOption("\uD83D\uDE34", "Sleepy"),
                new MoodOption("\uD83D\uDE14", "Sad"),
                new MoodOption("\uD83D\uDE21", "Angry"),
                new MoodOption("\uD83D\uDE24", "Upset"),
                new MoodOption("\uD83E\uDD15", "Sick"),
                new MoodOption("\uD83D\uDCBC", "Busy"),
                new MoodOption("\uD83D\uDCAD", "Thinking About You")
        };
    }

    public static DatabaseReference moodsRef(String roomId) {
        return FirebaseDatabase.getInstance().getReference("rooms").child(roomId).child("moods");
    }

    public static DatabaseReference moodRef(String roomId, String role) {
        return moodsRef(roomId).child(role);
    }

    public static void setMood(String roomId, String role, String emoji, String label) {
        setMood(roomId, role, emoji, label, null);
    }

    public static void setMood(String roomId, String role, String emoji, String label, SaveCallback callback) {
        Map<String, Object> values = new HashMap<>();
        values.put("emoji", emoji);
        values.put("label", label);
        values.put("updatedAt", ServerValue.TIMESTAMP);
        moodRef(roomId, role).updateChildren(values, (error, ref) -> {
            if (callback == null) return;
            if (error == null) callback.onComplete(true, "Mood updated");
            else callback.onComplete(false, error.getMessage());
        });
    }

    public static Mood fromSnapshot(DataSnapshot snapshot) {
        if (snapshot == null || !snapshot.exists()) return Mood.empty();
        String emoji = snapshot.child("emoji").getValue(String.class);
        String label = snapshot.child("label").getValue(String.class);
        Long updatedAt = snapshot.child("updatedAt").getValue(Long.class);
        return new Mood(emoji, label, updatedAt == null ? 0L : updatedAt);
    }

    /** roomId -> role -> Mood, kept in insertion order for predictable iteration. */
    public static Map<String, Mood> emptyMoodMap() {
        return new LinkedHashMap<>();
    }
}
