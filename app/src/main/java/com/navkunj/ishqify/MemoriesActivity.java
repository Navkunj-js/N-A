package com.navkunj.ishqify;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Shared Memories Activity for Nav & Anu.
 * Requirements: Real-time, Shared Page, Creator-only edit/delete, Cloudinary uploads.
 */
public class MemoriesActivity extends AppCompatActivity {

    private static final String TAG = "MemoriesActivity";
    private static final String CLOUDINARY_CLOUD_NAME = "dudu9fqyr";
    private static final String CLOUDINARY_UPLOAD_PRESET = "soulsync_unsigned";

    private ViewPager2 viewPager;
    private TextView memoryCountText;
    private TextView addMemoryButton;
    private TextView memoriesTitle;
    private TextView memoriesSubtitle;
    private LinearLayout dotsContainer;
    private ImageView btnBack;

    private final List<MemoryItem> visibleMemories = new ArrayList<>();
    private MemoriesAdapter adapter;
    
    private String currentUserRole;   // "Nav" or "Anu"
    private String currentDeviceId;   // Unique device ID used in Firebase rules
    private String roomId;            // Shared room ID

    private DatabaseReference memoriesReference;
    private ValueEventListener memoriesListener;
    private final Map<String, String> knownMemorySignatures = new HashMap<>();
    private boolean memoriesInitialLoadComplete = false;

    private Uri pendingPhotoUri;
    private TextView pendingPhotoLabel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_memories);
        MotionUtils.applyScreenTransition(this);
        UnreadMemoryStore.clear(this);

        // 1. Initialize app identity and shared chat room.
        currentUserRole = AppIdentity.getUser(this);
        if (currentUserRole == null) {
            Toast.makeText(this, "Choose Nav or Anu first.", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, IdentityActivity.class));
            finish();
            return;
        }

        currentDeviceId = DeviceIdentity.getOrCreate(this);
        SharedRoomMembership.ensure(this);
        roomId = ChatSession.getRoomId(this);
        Toast.makeText(this, "Current user: " + currentUserRole, Toast.LENGTH_SHORT).show();

        if (roomId.isEmpty()) {
            ChatSession.startSharedRoom(this, currentUserRole);
            roomId = ChatSession.getRoomId(this);
        }

        Log.d(TAG, "Starting Memories for Room: " + roomId + " as " + currentUserRole);

        bindViews();
        setupFirebase();
        setupViewPager();
        loadMemoriesFromFirebase();
    }

    private void bindViews() {
        viewPager = findViewById(R.id.memoriesViewPager);
        memoryCountText = findViewById(R.id.memoryCountText);
        addMemoryButton = findViewById(R.id.addMemoryButton);
        memoriesTitle = findViewById(R.id.memoriesTitle);
        memoriesSubtitle = findViewById(R.id.memoriesSubtitle);
        dotsContainer = findViewById(R.id.dotsContainer);
        btnBack = findViewById(R.id.btnBackMemories);

        memoriesTitle.setText("Our Memories");
        memoriesSubtitle.setText("Nav \u2661 Anu");

        btnBack.setOnClickListener(v -> finish());
        addMemoryButton.setOnClickListener(v -> showMemoryDialog(null));
        AppearanceManager.applyAccentBackground(this, addMemoryButton);
        MotionUtils.addPressScale(btnBack);
        MotionUtils.addPressScale(addMemoryButton);
        shiftAddMemoryButtonUp();
        MotionUtils.revealStaggered(new View[]{btnBack, memoriesTitle, memoriesSubtitle, addMemoryButton}, 70, 55);
    }

    private void shiftAddMemoryButtonUp() {
        ViewGroup.LayoutParams params = addMemoryButton.getLayoutParams();
        if (params instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams marginParams = (ViewGroup.MarginLayoutParams) params;
            marginParams.topMargin = dpToPx(12);
            addMemoryButton.setLayoutParams(marginParams);
        }
    }

    private void setupFirebase() {
        memoriesReference = FirebaseDatabase.getInstance()
                .getReference("rooms")
                .child(roomId)
                .child("memories");
    }

    private void loadMemoriesFromFirebase() {
        memoriesListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Map<String, MemoryItem> latestMemories = new HashMap<>();
                Map<String, String> latestSignatures = new HashMap<>();
                visibleMemories.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    try {
                        MemoryItem item = ds.getValue(MemoryItem.class);
                        if (item != null) {
                            item.id = ds.getKey();
                            visibleMemories.add(item);
                            latestMemories.put(item.id, item);
                            latestSignatures.put(item.id, buildMemorySignature(item));
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing memory: " + ds.getKey(), e);
                    }
                }
                notifyMemoryChangesIfAllowed(latestMemories, latestSignatures);
                
                if (visibleMemories.isEmpty()) {
                    visibleMemories.add(MemoryItem.placeholder());
                }
                
                int realMemoryCount = 0;
                for (MemoryItem item : visibleMemories) {
                    if (!item.placeholder) realMemoryCount++;
                }
                memoryCountText.setText(realMemoryCount + " Memories");
                adapter.notifyDataSetChanged();
                buildDots(viewPager.getCurrentItem());
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Firebase Error: " + error.getMessage());
                Toast.makeText(MemoriesActivity.this, "Sync Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        };
        memoriesReference.addValueEventListener(memoriesListener);
    }

    private void notifyMemoryChangesIfAllowed(Map<String, MemoryItem> latestMemories,
                                              Map<String, String> latestSignatures) {
        if (!memoriesInitialLoadComplete) {
            knownMemorySignatures.clear();
            knownMemorySignatures.putAll(latestSignatures);
            memoriesInitialLoadComplete = true;
            return;
        }

        for (Map.Entry<String, MemoryItem> entry : latestMemories.entrySet()) {
            String id = entry.getKey();
            MemoryItem item = entry.getValue();
            if (item == null || item.placeholder || currentDeviceId.equals(item.creatorId)) {
                continue;
            }

            String previous = knownMemorySignatures.get(id);
            String latest = latestSignatures.get(id);
        }

        knownMemorySignatures.clear();
        knownMemorySignatures.putAll(latestSignatures);
    }

    private String buildMemorySignature(MemoryItem item) {
        return safe(item.title) + "|" + safe(item.date) + "|" + safe(item.note) + "|" + safe(item.photoUri);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private void setupViewPager() {
        adapter = new MemoriesAdapter();
        viewPager.setOrientation(ViewPager2.ORIENTATION_VERTICAL);
        viewPager.setOffscreenPageLimit(3);
        int padding = dpToPx(42);
        viewPager.setPadding(dpToPx(28), padding, dpToPx(28), padding);
        viewPager.setClipToPadding(false);
        viewPager.setClipChildren(false);
        viewPager.setAdapter(adapter);

        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                buildDots(position);
            }
        });
        viewPager.setPageTransformer(new CardStackTransformer());
        viewPager.setAlpha(0f);
        viewPager.setTranslationY(dpToPx(20));
        viewPager.animate().alpha(1f).translationY(0f).setStartDelay(180).setDuration(420).start();
    }

    private void showMemoryDialog(@Nullable MemoryItem editingItem) {
        pendingPhotoUri = (editingItem != null && editingItem.photoUri != null && !editingItem.photoUri.isEmpty())
                ? Uri.parse(editingItem.photoUri) : null;

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int pad = dpToPx(20);
        content.setPadding(pad, pad, pad, 0);

        EditText titleInput = createInput("Memory Title (e.g., First Date)");
        EditText dateInput = createInput("Date (e.g., 20 Oct 2024)");
        EditText noteInput = createInput("Description...");
        noteInput.setMinLines(3);
        noteInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        pendingPhotoLabel = new TextView(this);
        pendingPhotoLabel.setText(pendingPhotoUri == null ? "No Photo Selected" : "Photo Selected \u2705");
        pendingPhotoLabel.setPadding(0, 24, 0, 16);
        pendingPhotoLabel.setTextColor(0xFF5A2040);

        TextView photoButton = new TextView(this);
        photoButton.setText("Pick A Photo");
        photoButton.setTextColor(0xFFFFFFFF);
        AppearanceManager.applyAccentBackground(this, photoButton);
        photoButton.setPadding(40, 24, 40, 24);
        photoButton.setGravity(android.view.Gravity.CENTER);
        photoButton.setOnClickListener(v -> openPhotoPicker());

        if (editingItem != null) {
            titleInput.setText(editingItem.title);
            dateInput.setText(editingItem.date);
            noteInput.setText(editingItem.note);
        }

        content.addView(titleInput);
        content.addView(dateInput);
        content.addView(noteInput);
        content.addView(pendingPhotoLabel);
        content.addView(photoButton);

        new AlertDialog.Builder(this)
                .setTitle(editingItem == null ? "Capture Memory" : "Edit Memory")
                .setView(content)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(editingItem == null ? "Add" : "Save", (dialog, which) -> {
                    String title = titleInput.getText().toString().trim();
                    String date = dateInput.getText().toString().trim();
                    String note = noteInput.getText().toString().trim();

                    if (title.isEmpty() || date.isEmpty() || note.isEmpty()) {
                        Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (pendingPhotoUri == null) {
                        saveMemoryToFirebase(editingItem, title, date, note, "");
                    } else if (editingItem != null && editingItem.photoUri != null && editingItem.photoUri.equals(pendingPhotoUri.toString())) {
                        saveMemoryToFirebase(editingItem, title, date, note, editingItem.photoUri);
                    } else {
                        Toast.makeText(this, "Uploading to Cloudinary...", Toast.LENGTH_SHORT).show();
                        uploadToCloudinary(pendingPhotoUri, url ->
                                saveMemoryToFirebase(editingItem, title, date, note, url));
                    }
                })
                .show();
    }

    private void saveMemoryToFirebase(@Nullable MemoryItem editingItem, String title, String date, String note, String photoUrl) {
        SharedRoomMembership.ensure(this);
        MemoryItem memory = (editingItem != null) ? editingItem : new MemoryItem();
        memory.title = title;
        memory.date = date;
        memory.note = note;
        memory.photoUri = photoUrl;
        
        if (editingItem == null) {
            memory.creatorId = currentDeviceId; // Essential for rule-based permissions
            memory.creatorName = currentUserRole;
            memory.creator = currentUserRole; // Compatibility field
            memory.owner = AppIdentity.getPartner(currentUserRole); // Compatibility field
            
            memoriesReference.push().setValue(memory)
                .addOnSuccessListener(unused -> {
                    NotificationRequestWriter.requestMemoryPush(this, roomId, "added", memory.title);
                    Toast.makeText(this, "Memory Saved \u2661", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Save failed", e);
                    Toast.makeText(this, "Save Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
        } else {
            if (!currentDeviceId.equals(editingItem.creatorId)) {
                Toast.makeText(this, "Only the creator can edit this memory.", Toast.LENGTH_SHORT).show();
                return;
            }

            memory.creatorId = editingItem.creatorId;
            memory.creatorName = editingItem.creatorName;
            memory.creator = editingItem.creator;
            memory.owner = editingItem.owner;

            memoriesReference.child(editingItem.id).setValue(memory)
                .addOnSuccessListener(unused -> {
                    NotificationRequestWriter.requestMemoryPush(this, roomId, "updated", memory.title);
                    Toast.makeText(this, "Updated Successfully", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Update Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
        }
    }

    private EditText createInput(String hint) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setTextColor(0xFF2A0A18);
        et.setHintTextColor(0xFF996070);
        return et;
    }

    private void openPhotoPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        startActivityForResult(intent, 502);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 502 && resultCode == RESULT_OK && data != null && data.getData() != null) {
            pendingPhotoUri = data.getData();
            if (pendingPhotoLabel != null) pendingPhotoLabel.setText("Photo Selected \u2705");
        }
    }

    private void uploadToCloudinary(Uri uri, CloudinaryCallback callback) {
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                String boundary = "IshqifyBound_" + UUID.randomUUID();
                URL url = new URL("https://api.cloudinary.com/v1_1/" + CLOUDINARY_CLOUD_NAME + "/image/upload");

                conn = (HttpURLConnection) url.openConnection();
                conn.setDoOutput(true);
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

                try (OutputStream os = conn.getOutputStream()) {
                    writeFormField(os, boundary, "upload_preset", CLOUDINARY_UPLOAD_PRESET);
                    writeFormField(os, boundary, "folder", "ishqify/memories/" + roomId);
                    writeFileField(os, boundary, uri);
                    os.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
                }

                int code = conn.getResponseCode();
                InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
                String response = readFully(is);
                
                String secureUrl = extractJsonString(response, "secure_url");
                if (secureUrl != null && !secureUrl.isEmpty()) {
                    runOnUiThread(() -> callback.onSuccess(secureUrl));
                } else {
                    String finalResponse = response;
                    runOnUiThread(() -> {
                        Log.e(TAG, "Cloudinary Error: " + finalResponse);
                        Toast.makeText(this, "Upload failed. Check connection.", Toast.LENGTH_LONG).show();
                    });
                }
            } catch (Exception e) {
                runOnUiThread(() -> {
                    Log.e(TAG, "Cloudinary Exception", e);
                    Toast.makeText(this, "Upload Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private void writeFormField(OutputStream os, String boundary, String name, String value) throws Exception {
        os.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
        os.write(("Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        os.write((value + "\r\n").getBytes(StandardCharsets.UTF_8));
    }

    private void writeFileField(OutputStream os, String boundary, Uri uri) throws Exception {
        os.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
        os.write(("Content-Disposition: form-data; name=\"file\"; filename=\"memory.jpg\"\r\n").getBytes(StandardCharsets.UTF_8));
        os.write(("Content-Type: image/jpeg\r\n\r\n").getBytes(StandardCharsets.UTF_8));

        try (InputStream is = getContentResolver().openInputStream(uri)) {
            if (is == null) throw new Exception("Cannot open image stream");
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = is.read(buffer)) != -1) {
                os.write(buffer, 0, bytesRead);
            }
        }
        os.write("\r\n".getBytes(StandardCharsets.UTF_8));
    }

    private String readFully(InputStream is) {
        try (java.util.Scanner s = new java.util.Scanner(is).useDelimiter("\\A")) {
            return s.hasNext() ? s.next() : "";
        } catch (Exception e) { return ""; }
    }

    private String extractJsonString(String json, String key) {
        String marker = "\"" + key + "\":\"";
        int start = json.indexOf(marker);
        if (start < 0) return "";
        start += marker.length();
        int end = json.indexOf("\"", start);
        return (end > start) ? json.substring(start, end).replace("\\/", "/") : "";
    }

    interface CloudinaryCallback {
        void onSuccess(String photoUrl);
    }

    class MemoriesAdapter extends RecyclerView.Adapter<MemoriesAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_memory_card, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            MemoryItem m = visibleMemories.get(position);
            holder.title.setText(m.title);
            holder.date.setText(m.date);
            holder.note.setText(m.note);
            holder.likeCount.setText(String.valueOf(m.likes));

            if (m.photoUri != null && !m.photoUri.isEmpty()) {
                Glide.with(MemoriesActivity.this).load(m.photoUri).placeholder(R.drawable.ic_logo).into(holder.photo);
            } else {
                holder.photo.setImageResource(R.drawable.ic_logo);
            }

            // Permission logic: Only the creator of the memory can edit/delete it.
            boolean isCreator = !m.placeholder && currentDeviceId.equals(m.creatorId);
            holder.edit.setVisibility(isCreator ? View.VISIBLE : View.GONE);
            holder.delete.setVisibility(isCreator ? View.VISIBLE : View.GONE);
            AppearanceManager.applyAccentText(MemoriesActivity.this, holder.edit);
            AppearanceManager.applyAccentText(MemoriesActivity.this, holder.delete);

            holder.edit.setOnClickListener(v -> showMemoryDialog(m));
            holder.delete.setOnClickListener(v -> deleteMemory(m));
        }

        @Override
        public int getItemCount() { return visibleMemories.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView title, date, note, likeCount, edit, delete;
            ImageView photo;
            VH(View v) {
                super(v);
                photo = v.findViewById(R.id.memCardPhoto);
                title = v.findViewById(R.id.memCardTitle);
                date = v.findViewById(R.id.memCardDate);
                note = v.findViewById(R.id.memCardNote);
                likeCount = v.findViewById(R.id.memCardLikeCount);
                edit = v.findViewById(R.id.memCardEdit);
                delete = v.findViewById(R.id.memCardDelete);
            }
        }
    }

    private void deleteMemory(MemoryItem item) {
        new AlertDialog.Builder(this)
            .setTitle("Delete Memory")
            .setMessage("Remove this memory for both Nav & Anu?")
            .setPositiveButton("Delete", (d, w) -> {
                if (!currentDeviceId.equals(item.creatorId)) {
                    Toast.makeText(this, "Only the creator can delete this memory.", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (item.id != null) {
                    memoriesReference.child(item.id).removeValue()
                            .addOnSuccessListener(unused -> {
                                NotificationRequestWriter.requestMemoryPush(this, roomId, "deleted", item.title);
                                Toast.makeText(this, "Memory deleted", Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(e -> Toast.makeText(this, "Delete Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private void buildDots(int selected) {
        dotsContainer.removeAllViews();
        for (int i = 0; i < visibleMemories.size(); i++) {
            View dot = new View(this);
            int size = dpToPx(i == selected ? 20 : 6);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, dpToPx(6));
            lp.setMargins(dpToPx(4), 0, dpToPx(4), 0);
            dot.setLayoutParams(lp);
            dot.setBackgroundColor(i == selected ? AppearanceManager.palette(this).primary : 0x55FFFFFF);
            dotsContainer.addView(dot);
        }
    }

    public static class MemoryItem {
        public String id;
        public String creatorId;    // Device ID
        public String creatorName;  // "Nav" or "Anu"
        public String creator;      // Compatibility field
        public String owner;        // Compatibility field
        public String title;
        public String date;
        public String note;
        public String photoUri;
        public int likes = 0;
        public boolean placeholder = false;

        public MemoryItem() {}

        public static MemoryItem placeholder() {
            MemoryItem item = new MemoryItem();
            item.placeholder = true;
            item.title = "Our Story";
            item.date = "Starts Today";
            item.note = "No memories yet. Tap the '+' button to save your first moment together! \u2661";
            return item;
        }
    }

    static class CardStackTransformer implements ViewPager2.PageTransformer {
        @Override
        public void transformPage(@NonNull View page, float position) {
            float absPos = Math.abs(position);
            page.setAlpha(1f - absPos * 0.5f);
            page.setScaleX(1f - absPos * 0.06f);
            page.setScaleY(1f - absPos * 0.06f);
            page.setTranslationY(position * -24f);
            page.setRotation(position * -1.4f);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (memoriesListener != null && memoriesReference != null) {
            memoriesReference.removeEventListener(memoriesListener);
        }
    }

    @Override
    public void finish() {
        super.finish();
        MotionUtils.applyBackTransition(this);
    }
}
