package com.navkunj.ishqify;

import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.content.Intent;
import android.content.pm.PackageManager;

import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    // ðŸ’– Navigation Layouts

    LinearLayout navStory, navMessages, navHome, navMemories, navMore;
    LinearLayout homeLayout;

    // ðŸ’– Icons

    ImageView iconStory, iconMessages, iconHome, iconMemories, iconMore;

    // ðŸ’– Tex
    TextView textStory, textMessages, textHome, textMemories, textMore;
    TextView chatUnreadBadge, memoryUnreadBadge;

    // ðŸ’– Timer Texts

    TextView dayText, hourText, minuteText, secondText;
    ImageView leftProfileImage, rightProfileImage, surpriseLeftImage, surpriseRightImage;
    TextView leftProfileName, rightProfileName;
    ImageView moodNavImage, moodAnuImage;
    TextView moodNavName, moodAnuName, moodNavValue, moodAnuValue;
    LoveLineView loveLineView;

    // ðŸ’– Timer Handler

    Handler handler = new Handler();

    private String currentUser;
    private String partnerUser;
    private boolean unreadInitialLoadComplete = false;
    private boolean memoryInitialLoadComplete = false;
    private final Map<String, String> knownMemorySignatures = new HashMap<>();
    private SharedProfileManager.Profile navProfile;
    private SharedProfileManager.Profile anuProfile;
    private DatabaseReference loveLineReference;
    private ValueEventListener loveLineListener;
    private DatabaseReference moodsReference;
    private ValueEventListener moodsListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);


        MotionUtils.applyScreenTransition(this);
        AppearanceManager.applyGlobalWallpaper(this, findViewById(R.id.bgImage));
        AppearanceManager.tintOverlay(this, findViewById(R.id.homeThemeOverlay));

        currentUser = AppIdentity.getUser(this);
        if (currentUser == null) {
            startActivity(new Intent(this, IdentityActivity.class));
            finish();
            return;
        }
        partnerUser = AppIdentity.getPartner(currentUser);
        ChatSession.startSharedRoom(this, currentUser);
        registerSharedRoomMember();
        SharedProfileManager.ensureDefaults();
        syncLoveNotifications();
        FcmTokenManager.syncToken(this);

        Log.d("CRASH_TEST", "1");




        // ðŸ”¥ Initialize Nav Layouts


        navStory = findViewById(R.id.navStory);
        homeLayout = findViewById(R.id.homeLayout);
        Log.d("CRASH_TEST", "2");
        navMessages = findViewById(R.id.navMessages);
        navHome = findViewById(R.id.navHome);
        navMemories = findViewById(R.id.navMemories);
        navMore = findViewById(R.id.navMore);
        ImageView settingsButton = findViewById(R.id.settingsBtn);



        // ðŸ”¥ Initialize Icons

        iconStory = findViewById(R.id.iconStory);
        iconMessages = findViewById(R.id.iconMessages);
        iconHome = findViewById(R.id.iconHome);
        iconMemories = findViewById(R.id.iconMemories);
        iconMore = findViewById(R.id.iconMore);

        // ðŸ”¥ Initialize Texts

        textStory = findViewById(R.id.textStory);
        textMessages = findViewById(R.id.textMessages);
        chatUnreadBadge = findViewById(R.id.chatUnreadBadge);
        memoryUnreadBadge = findViewById(R.id.memoryUnreadBadge);
        textHome = findViewById(R.id.textHome);
        textMemories = findViewById(R.id.textMemories);
        textMore = findViewById(R.id.textMore);
        leftProfileImage = findViewById(R.id.leftProfileImage);
        rightProfileImage = findViewById(R.id.rightProfileImage);
        leftProfileName = findViewById(R.id.leftProfileName);
        rightProfileName = findViewById(R.id.rightProfileName);
        moodNavImage = findViewById(R.id.moodNavImage);
        moodAnuImage = findViewById(R.id.moodAnuImage);
        moodNavName = findViewById(R.id.moodNavName);
        moodAnuName = findViewById(R.id.moodAnuName);
        moodNavValue = findViewById(R.id.moodNavValue);
        moodAnuValue = findViewById(R.id.moodAnuValue);
        surpriseLeftImage = findViewById(R.id.surpriseLeftImage);
        surpriseRightImage = findViewById(R.id.surpriseRightImage);
        loveLineView = findViewById(R.id.loveLineView);

        // ðŸ’– Timer Views

        dayText = findViewById(R.id.dayText);
        Log.d("CRASH_TEST", "3");
        hourText = findViewById(R.id.hourText);
        minuteText = findViewById(R.id.minuteText);
        secondText = findViewById(R.id.secondText);

        // ðŸ’– Start Timer

        startLoveTimer();
        updateProfileUi();
        listenForSharedProfiles();
        updateUnreadBadge(UnreadMessageStore.getCount(this));
        updateMemoryUnreadBadge(UnreadMemoryStore.getCount(this));
        applyThemeAccents(settingsButton);
        listenForUnreadMessages();
        listenForUnreadMemories();
        listenForWaitingForYou();
        listenForLoveLine();
        listenForMoods();
        runHomeEntranceAnimation();

        // &eth;&Yuml;&rsquo;&ndash; Default Selected

        selectTab(navHome);
//        Log.d("CRASH_TEST", "4");
        // ðŸ”¥ Click Listeners

        navStory.setOnClickListener(v -> selectTab(navStory));

        navMessages.setOnClickListener(v -> {

            selectTab(navMessages);
            UnreadMessageStore.clear(this);
            updateUnreadBadge(0);
            Intent intent = new Intent(MainActivity.this, ChatActivity.class);
            intent.putExtra("sender", currentUser);
            intent.putExtra("partner", partnerUser);

            startActivity(intent);
            MotionUtils.applyScreenTransition(this);

        });




        navHome.setOnClickListener(v -> selectTab(navHome));

        navMemories.setOnClickListener(v -> {
            selectTab(navMemories);
            UnreadMemoryStore.clear(this);
            updateMemoryUnreadBadge(0);
            startActivity(new Intent(MainActivity.this, MemoriesActivity.class));
            MotionUtils.applyScreenTransition(this);
        });

        settingsButton.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            MotionUtils.applyScreenTransition(this);
        });
        navMore.setOnClickListener(v -> {
            selectTab(navMore);
            startActivity(new Intent(MainActivity.this, AppsHubActivity.class));
            MotionUtils.applyScreenTransition(this);
        });
        // ── Footer nav click listeners ──────────────────────────────────────
        LinearLayout footerNavLater    = findViewById(R.id.footerNavLater);
        LinearLayout footerNavMusic    = findViewById(R.id.footerNavMusic);
        LinearLayout footerNavAI       = findViewById(R.id.footerNavAI);
        LinearLayout footerNavOrganiser= findViewById(R.id.footerNavOrganiser);
        LinearLayout footerNavSettings = findViewById(R.id.footerNavSettings);

        if (footerNavLater != null)
            footerNavLater.setOnClickListener(v ->
                    android.widget.Toast.makeText(this, "Later — coming soon 🔖", android.widget.Toast.LENGTH_SHORT).show());

        if (footerNavMusic != null)
            footerNavMusic.setOnClickListener(v -> {
                startActivity(new Intent(MainActivity.this, MusicActivity.class));
                MotionUtils.applyScreenTransition(this);
            });

        if (footerNavAI != null)
            footerNavAI.setOnClickListener(v ->
                    android.widget.Toast.makeText(this, "My AI — coming soon ✨", android.widget.Toast.LENGTH_SHORT).show());

        if (footerNavOrganiser != null)
            footerNavOrganiser.setOnClickListener(v -> {
                startActivity(new Intent(MainActivity.this, OrganiserActivity.class));
                MotionUtils.applyScreenTransition(this);
            });

        if (footerNavSettings != null)
            footerNavSettings.setOnClickListener(v -> {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                MotionUtils.applyScreenTransition(this);
            });

        applyPressAnimations(settingsButton);
        startPremiumHomeAnimations();
        startFooterAiPulse();

    }

    // ðŸ’– TAB SELECTION

    @Override
    protected void onResume() {
        super.onResume();
        currentUser = AppIdentity.getUser(this);
        if (currentUser == null) return;
        partnerUser = AppIdentity.getPartner(currentUser);
        ChatSession.startSharedRoom(this, currentUser);
        registerSharedRoomMember();
        PresenceManager.updateNow(this);
        syncLoveNotifications();
        FcmTokenManager.syncToken(this);
        updateProfileUi();
        AppearanceManager.applyGlobalWallpaper(this, findViewById(R.id.bgImage));
        AppearanceManager.tintOverlay(this, findViewById(R.id.homeThemeOverlay));
        applyThemeAccents(findViewById(R.id.settingsBtn));
        updateUnreadBadge(UnreadMessageStore.getCount(this));
        updateMemoryUnreadBadge(UnreadMemoryStore.getCount(this));
        if (navHome != null) selectTab(navHome);
    }

    @Override
    protected void onPause() {
        PresenceManager.updateNow(this);
        super.onPause();
    }

    private void listenForUnreadMessages() {
        String activeRoomId = ChatSession.getRoomId(this);
        if (activeRoomId == null || activeRoomId.isEmpty()) {
            activeRoomId = ChatSession.getSharedRoomId();
        }
        String myDeviceId = DeviceIdentity.getOrCreate(this);
        FirebaseDatabase.getInstance()
                .getReference("rooms")
                .child(activeRoomId)
                .child("messages")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@androidx.annotation.NonNull DataSnapshot snapshot) {
                        int count = 0;
                        for (DataSnapshot child : snapshot.getChildren()) {
                            String sender = child.child("sender").getValue(String.class);
                            Boolean seen = child.child("seen").getValue(Boolean.class);
                            Boolean deleted = child.child("deleted").getValue(Boolean.class);
                            if (sender != null
                                    && !sender.equals(myDeviceId)
                                    && !Boolean.TRUE.equals(seen)
                                    && !Boolean.TRUE.equals(deleted)) {
                                count++;
                            }
                        }
                        int previous = UnreadMessageStore.getCount(MainActivity.this);
                        UnreadMessageStore.setCount(MainActivity.this, count);
                        updateUnreadBadge(count);
                        unreadInitialLoadComplete = true;
                    }

                    @Override
                    public void onCancelled(@androidx.annotation.NonNull DatabaseError error) {
                    }
                });
    }

    private void updateUnreadBadge(int count) {
        if (chatUnreadBadge == null) return;
        if (count <= 0) {
            chatUnreadBadge.setVisibility(View.GONE);
            return;
        }
        chatUnreadBadge.setVisibility(View.VISIBLE);
        chatUnreadBadge.setText(count > 99 ? "99+" : String.valueOf(count));
        AppearanceManager.applyAccentBackground(this, chatUnreadBadge);
    }

    private void listenForUnreadMemories() {
        String activeRoomId = ChatSession.getRoomId(this);
        if (activeRoomId == null || activeRoomId.isEmpty()) {
            activeRoomId = ChatSession.getSharedRoomId();
        }
        FirebaseDatabase.getInstance()
                .getReference("rooms")
                .child(activeRoomId)
                .child("memories")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@androidx.annotation.NonNull DataSnapshot snapshot) {
                        Map<String, String> latestSignatures = new HashMap<>();
                        int newUnread = 0;

                        for (DataSnapshot child : snapshot.getChildren()) {
                            String id = child.getKey();
                            String creator = child.child("creatorName").getValue(String.class);
                            String signature = buildMemorySignature(child);
                            if (id == null || signature == null) continue;

                            latestSignatures.put(id, signature);
                            String previous = knownMemorySignatures.get(id);
                            boolean partnerMemory = creator != null && !creator.equals(currentUser);
                            if (memoryInitialLoadComplete && partnerMemory
                                    && (previous == null || !previous.equals(signature))) {
                                newUnread++;
                            }
                        }

                        if (newUnread > 0) {
                            int count = UnreadMemoryStore.getCount(MainActivity.this) + newUnread;
                            UnreadMemoryStore.setCount(MainActivity.this, count);
                            updateMemoryUnreadBadge(count);
                        } else {
                            updateMemoryUnreadBadge(UnreadMemoryStore.getCount(MainActivity.this));
                        }

                        knownMemorySignatures.clear();
                        knownMemorySignatures.putAll(latestSignatures);
                        memoryInitialLoadComplete = true;
                    }

                    @Override
                    public void onCancelled(@androidx.annotation.NonNull DatabaseError error) {
                    }
                });
    }

    private String buildMemorySignature(DataSnapshot child) {
        String title = child.child("title").getValue(String.class);
        String date = child.child("date").getValue(String.class);
        String note = child.child("note").getValue(String.class);
        String photoUri = child.child("photoUri").getValue(String.class);
        return safe(title) + "|" + safe(date) + "|" + safe(note) + "|" + safe(photoUri);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private void updateMemoryUnreadBadge(int count) {
        if (memoryUnreadBadge == null) return;
        if (count <= 0) {
            memoryUnreadBadge.setVisibility(View.GONE);
            return;
        }
        memoryUnreadBadge.setVisibility(View.VISIBLE);
        memoryUnreadBadge.setText(count > 99 ? "99+" : String.valueOf(count));
        AppearanceManager.applyAccentBackground(this, memoryUnreadBadge);
    }

    private void applyThemeAccents(View settingsButton) {
        AppearanceManager.applyAccentBackground(this, chatUnreadBadge);
        AppearanceManager.applyAccentBackground(this, memoryUnreadBadge);
    }

    private void listenForWaitingForYou() {
        String activeRoomId = ChatSession.getRoomId(this);
        if (activeRoomId == null || activeRoomId.isEmpty()) {
            activeRoomId = ChatSession.getSharedRoomId();
        }
        FirebaseDatabase.getInstance()
                .getReference("rooms")
                .child(activeRoomId)
                .child("waitingForYou")
                .child(currentUser)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@androidx.annotation.NonNull DataSnapshot snapshot) {
                        String waitingPartner = snapshot.getValue(String.class);
                        if (waitingPartner == null || waitingPartner.trim().isEmpty()) return;
                        snapshot.getRef().removeValue();
                    }

                    @Override
                    public void onCancelled(@androidx.annotation.NonNull DatabaseError error) {
                    }
                });
    }

    private void listenForSharedProfiles() {
        SharedProfileManager.profileRef(AppIdentity.NAV).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@androidx.annotation.NonNull DataSnapshot snapshot) {
                navProfile = SharedProfileManager.fromSnapshot(AppIdentity.NAV, snapshot);
                updateProfileUi();
            }

            @Override
            public void onCancelled(@androidx.annotation.NonNull DatabaseError error) {
            }
        });
        SharedProfileManager.profileRef(AppIdentity.ANU).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@androidx.annotation.NonNull DataSnapshot snapshot) {
                anuProfile = SharedProfileManager.fromSnapshot(AppIdentity.ANU, snapshot);
                updateProfileUi();
            }

            @Override
            public void onCancelled(@androidx.annotation.NonNull DatabaseError error) {
            }
        });
    }

    private void listenForLoveLine() {
        String activeRoomId = ChatSession.getRoomId(this);
        if (activeRoomId == null || activeRoomId.isEmpty()) {
            activeRoomId = ChatSession.getSharedRoomId();
        }
        loveLineReference = FirebaseDatabase.getInstance()
                .getReference("rooms")
                .child(activeRoomId)
                .child("loveLine");
        loveLineListener = new ValueEventListener() {
            @Override
            public void onDataChange(@androidx.annotation.NonNull DataSnapshot snapshot) {
                Boolean connected = snapshot.child("connected").getValue(Boolean.class);
                if (loveLineView != null) {
                    loveLineView.setConnected(connected == null || connected);
                }
            }

            @Override
            public void onCancelled(@androidx.annotation.NonNull DatabaseError error) {
            }
        };
        loveLineReference.addValueEventListener(loveLineListener);
    }

    /**
     * Realtime "Today's Mood" sync — listens to rooms/{roomId}/moods/{Nav,Anu}
     * and updates the Home mood card for both partners as moods change.
     * Set from the Organiser page; this only reads/renders here.
     */
    private void listenForMoods() {
        String activeRoomId = ChatSession.getRoomId(this);
        if (activeRoomId == null || activeRoomId.isEmpty()) {
            activeRoomId = ChatSession.getSharedRoomId();
        }
        moodsReference = MoodManager.moodsRef(activeRoomId);
        moodsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@androidx.annotation.NonNull DataSnapshot snapshot) {
                MoodManager.Mood navMood = MoodManager.fromSnapshot(snapshot.child(AppIdentity.NAV));
                MoodManager.Mood anuMood = MoodManager.fromSnapshot(snapshot.child(AppIdentity.ANU));
                if (moodNavValue != null) {
                    moodNavValue.setText(navMood.emoji + " " + navMood.label);
                }
                if (moodAnuValue != null) {
                    moodAnuValue.setText(anuMood.emoji + " " + anuMood.label);
                }
            }

            @Override
            public void onCancelled(@androidx.annotation.NonNull DatabaseError error) {
            }
        };
        moodsReference.addValueEventListener(moodsListener);
    }

    private void syncLoveNotifications() {
        if (AppIdentity.ANU.equals(currentUser)) {
            requestNotificationPermissionIfNeeded();
        }
        LoveNotificationScheduler.syncForCurrentUser(this);
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return;
        }

        if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 2001);
        }
    }

    private void selectTab(LinearLayout selectedTab){

        resetTabs();

        // ðŸŒ¸ Selected Background

        selectedTab.setBackgroundResource(R.drawable.home_active_tab_glow);

        // âœ¨ Animation

        selectedTab.animate()
                .alpha(0.92f)
                .translationY(-2f)
                .setDuration(160)
                .start();

        // ðŸ’– Active Colors

        if(selectedTab == navStory){

            iconStory.setColorFilter(Color.WHITE);
            textStory.setTextColor(Color.WHITE);

        } else if(selectedTab == navMessages){

            iconMessages.setColorFilter(Color.WHITE);
            textMessages.setTextColor(Color.WHITE);

        } else if(selectedTab == navHome){

            iconHome.setColorFilter(Color.WHITE);
            textHome.setTextColor(Color.WHITE);

        } else if(selectedTab == navMemories){

            iconMemories.setColorFilter(Color.WHITE);
            textMemories.setTextColor(Color.WHITE);

        } else if(selectedTab == navMore){

            iconMore.setColorFilter(Color.WHITE);
            textMore.setTextColor(Color.WHITE);
        }
    }

    // ðŸ’– RESET ALL TABS

    private void updateProfileUi() {
        if (currentUser == null) return;

        boolean currentIsNav = AppIdentity.NAV.equals(currentUser);
        int currentAvatar = currentIsNav ? R.drawable.boy : R.drawable.girl;
        int partnerAvatar = currentIsNav ? R.drawable.girl : R.drawable.boy;
        SharedProfileManager.Profile currentProfile = currentIsNav ? navProfile : anuProfile;
        SharedProfileManager.Profile partnerProfile = currentIsNav ? anuProfile : navProfile;
        String currentName = currentProfile == null ? currentUser : currentProfile.displayName;
        String partnerName = partnerProfile == null ? partnerUser : partnerProfile.displayName;

        if (leftProfileImage != null) {
            if (currentProfile != null) SharedProfileManager.loadAvatar(this, leftProfileImage, currentProfile);
            else leftProfileImage.setImageResource(currentAvatar);
        }
        if (rightProfileImage != null) {
            if (partnerProfile != null) SharedProfileManager.loadAvatar(this, rightProfileImage, partnerProfile);
            else rightProfileImage.setImageResource(partnerAvatar);
        }
        if (surpriseLeftImage != null) {
            if (currentProfile != null) SharedProfileManager.loadAvatar(this, surpriseLeftImage, currentProfile);
            else surpriseLeftImage.setImageResource(currentAvatar);
        }
        if (surpriseRightImage != null) {
            if (partnerProfile != null) SharedProfileManager.loadAvatar(this, surpriseRightImage, partnerProfile);
            else surpriseRightImage.setImageResource(partnerAvatar);
        }

        if (leftProfileName != null) {
            leftProfileName.setText(currentName + (currentIsNav ? " \uD83D\uDC97" : " \uD83C\uDF80"));
            leftProfileName.setBackgroundResource(R.drawable.home_name_chip_clear);
            applyProfileFont(leftProfileName, currentProfile == null ? "Default" : currentProfile.fontStyle);
        }
        if (rightProfileName != null) {
            rightProfileName.setText(partnerName + (currentIsNav ? " \uD83C\uDF80" : " \uD83D\uDC97"));
            rightProfileName.setBackgroundResource(R.drawable.home_name_chip_clear);
            applyProfileFont(rightProfileName, partnerProfile == null ? "Default" : partnerProfile.fontStyle);
        }
        String navDisplayName = navProfile == null ? AppIdentity.NAV : navProfile.displayName;
        String anuDisplayName = anuProfile == null ? AppIdentity.ANU : anuProfile.displayName;
        if (moodNavName != null) moodNavName.setText(navDisplayName);
        if (moodAnuName != null) moodAnuName.setText(anuDisplayName);
        if (moodNavImage != null) {
            if (navProfile != null) SharedProfileManager.loadAvatar(this, moodNavImage, navProfile);
            else moodNavImage.setImageResource(R.drawable.boy);
        }
        if (moodAnuImage != null) {
            if (anuProfile != null) SharedProfileManager.loadAvatar(this, moodAnuImage, anuProfile);
            else moodAnuImage.setImageResource(R.drawable.girl);
        }
    }

    private void applyProfileFont(TextView textView, String fontStyle) {
        if (textView == null) return;
        if ("Romantic".equals(fontStyle)) {
            textView.setTypeface(android.graphics.Typeface.create("cursive", android.graphics.Typeface.NORMAL));
        } else if ("Elegant".equals(fontStyle)) {
            textView.setTypeface(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD);
        } else if ("Soft".equals(fontStyle)) {
            textView.setTypeface(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.ITALIC);
        } else {
            textView.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.NORMAL);
        }
    }

    private void runHomeEntranceAnimation() {
        if (homeLayout == null) return;
        int count = homeLayout.getChildCount();
        View[] children = new View[count];
        for (int i = 0; i < count; i++) {
            children[i] = homeLayout.getChildAt(i);
        }
        MotionUtils.revealStaggered(children, 80, 55);
    }

    private void applyPressAnimations(View settingsButton) {
        View[] pressViews = {
                navStory,
                navMessages,
                navHome,
                navMemories,
                navMore,
                settingsButton,
                findViewById(R.id.littleSurpriseButton),
                findViewById(R.id.footerNavAI)
        };
        for (View view : pressViews) {
            if (view != null) MotionUtils.addPressScale(view);
        }
    }

    private void startPremiumHomeAnimations() {
        // My AI stays fixed in the center — no floating/translation animation.
        // Its glow/highlight pulse is handled separately by startFooterAiPulse().
        startGentleFloat(findViewById(R.id.littleSurpriseButton), 360L, 3f, 2400L);
    }

    private void startGentleFloat(View view, long delay, float distance, long duration) {
        if (view == null) return;
        view.animate()
                .translationY(-distance)
                .setStartDelay(delay)
                .setDuration(duration)
                .withEndAction(() -> view.animate()
                        .translationY(distance)
                        .setDuration(duration)
                        .withEndAction(() -> startGentleFloat(view, 0L, distance, duration))
                        .start())
                .start();
    }

    private void startHeartbeat(View view, long delay) {
        if (view == null) return;
        view.animate()
                .alpha(0.82f)
                .setStartDelay(delay)
                .setDuration(420)
                .withEndAction(() -> view.animate()
                        .alpha(1f)
                        .setDuration(520)
                        .withEndAction(() -> startHeartbeat(view, 1500L))
                        .start())
                .start();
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
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void registerSharedRoomMember() {
        String deviceId = DeviceIdentity.getOrCreate(this);
        FirebaseDatabase.getInstance()
                .getReference("rooms")
                .child(ChatSession.getSharedRoomId())
                .child("members")
                .child(deviceId)
                .setValue(currentUser);
    }

    private void resetTabs(){

        // Remove Backgrounds

        navStory.setBackground(null);
        navMessages.setBackground(null);
        navHome.setBackground(null);
        navMemories.setBackground(null);
        navMore.setBackground(null);

        // Reset Scale

        navStory.setScaleX(1f);
        navStory.setScaleY(1f);
        navStory.setAlpha(1f);
        navStory.setTranslationY(0f);

        navMessages.setScaleX(1f);
        navMessages.setScaleY(1f);
        navMessages.setAlpha(1f);
        navMessages.setTranslationY(0f);

        navHome.setScaleX(1f);
        navHome.setScaleY(1f);
        navHome.setAlpha(1f);
        navHome.setTranslationY(0f);

        navMemories.setScaleX(1f);
        navMemories.setScaleY(1f);
        navMemories.setAlpha(1f);
        navMemories.setTranslationY(0f);

        navMore.setScaleX(1f);
        navMore.setScaleY(1f);
        navMore.setAlpha(1f);
        navMore.setTranslationY(0f);

        // ðŸŒ¸ Inactive Colors

        int inactiveColor = AppearanceManager.palette(this).secondary;

        iconStory.setColorFilter(inactiveColor);
        iconMessages.setColorFilter(inactiveColor);
        iconHome.setColorFilter(inactiveColor);
        iconMemories.setColorFilter(inactiveColor);
        iconMore.setColorFilter(inactiveColor);

        textStory.setTextColor(inactiveColor);
        textMessages.setTextColor(inactiveColor);
        textHome.setTextColor(inactiveColor);
        textMemories.setTextColor(inactiveColor);
        textMore.setTextColor(inactiveColor);
    }

    // ðŸ’– LOVE TIMER

    private void startLoveTimer(){

        handler.post(new Runnable() {
            @Override
            public void run() {

                try {

                    // ðŸ’– Relationship Start Date

                    SimpleDateFormat sdf =
                            new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

                    Date startDate = sdf.parse("04/09/2024");

                    Date currentDate = new Date();

                    long difference =
                            currentDate.getTime() - startDate.getTime();

                    long seconds = difference / 1000;

                    long days = seconds / (24 * 60 * 60);

                    seconds %= (24 * 60 * 60);

                    long hours = seconds / (60 * 60);

                    seconds %= (60 * 60);

                    long minutes = seconds / 60;

                    seconds %= 60;

                    // ðŸ’– Set Timer Text

                    dayText.setText(String.valueOf(days));
                    hourText.setText(String.valueOf(hours));
                    minuteText.setText(String.valueOf(minutes));
                    secondText.setText(String.valueOf(seconds));

                } catch (Exception e){
                    e.printStackTrace();
                }

                // ðŸ”¥ Refresh Every Second

                handler.postDelayed(this, 1000);
            }
        });
    }
    /** Breathe-pulse the outer glow ring of the footer AI FAB */
    private void startFooterAiPulse() {
        android.view.View ring = findViewById(R.id.footerAiRing);
        LinearLayout fab = findViewById(R.id.footerNavAI);
        if (ring != null) {
            ring.animate()
                    .scaleX(1.18f).scaleY(1.18f).alpha(0.25f)
                    .setDuration(900)
                    .withEndAction(() -> ring.animate()
                            .scaleX(1f).scaleY(1f).alpha(0.8f)
                            .setDuration(900)
                            .withEndAction(this::startFooterAiPulse)
                            .start())
                    .start();
        }
        if (fab != null) startHeartbeat(fab, 400L);
    }

}
