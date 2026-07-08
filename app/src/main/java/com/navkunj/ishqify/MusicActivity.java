package com.navkunj.ishqify;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.media3.common.PlaybackException;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.media3.common.Player;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MusicActivity extends AppCompatActivity {
    private static final String YT_API_KEY = "AIzaSyCrK8uVYTJbng15j-jZudBcQ76gpf4JmYI";

    private enum ErrorSource { SEARCH, PLAYBACK }

    // Auto‑swipe fields
    private final Handler autoSwipeHandler = new Handler(Looper.getMainLooper());
    private Runnable autoSwipeRunnable;
    private static final long AUTO_SWIPE_DELAY = 3500; // 3.5 seconds

    private View root;
    private EditText searchInput;
    private View searchBar;
    private ImageButton searchToggle;
    private RecyclerView resultsList;
    private ViewGroup shimmerContainer;
    private ViewGroup errorCard;
    private TextView errorMessage;
    private TextView retryButton;
    private ProgressBar loadingView;
    private ImageView artwork;
    private TextView title;
    private TextView artist;
    private TextView currentTime;
    private TextView duration;
    private ImageButton playPause;
    private ImageButton next;
    private ImageButton previous;
    private SeekBar seekBar;
    private ImageView headerWave;
    private ImageView nowPlayingWave;

    private View tabNav;
    private View tabAnu;
    private View tabBoth;
    private TextView playlistTitle;
    private TextView playlistSubtitle;
    private TextView playlistMeta;
    private RecyclerView rvTopArtists;
    private RecyclerView rvTrending;
    private RecyclerView rvMixes;
    private View btnShufflePlay;
    private ViewPager2 heroPager;
    private LinearLayout heroDots;
    private final List<HeroCard> heroCards = new ArrayList<>();
    private View nowPlayingPanel;   // add near the other View fields (like root, searchInput, etc.)
    private YouTubeSearchHelper searchHelper;
    private SearchResultAdapter adapter;
    private MusicPlayerManager playerManager;
    private Player player;
    private boolean userSeeking = false;
    private String lastQuery = "";
    private ErrorSource lastErrorSource = ErrorSource.SEARCH;
    private final List<ObjectAnimator> shimmerAnimators = new ArrayList<>();

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable progressRunnable = new Runnable() {
        @Override
        public void run() {
            updateProgress();
            mainHandler.postDelayed(this, 1000);
        }
    };

    private final Player.Listener playerListener = new Player.Listener() {
        @Override
        public void onPlaybackStateChanged(int playbackState) {
            loadingView.setVisibility(playbackState == Player.STATE_BUFFERING ? View.VISIBLE : View.GONE);
            updateProgress();

            // Auto‑advance if playback ended and we have more items
            if (playbackState == Player.STATE_ENDED && player.hasNextMediaItem()) {
                player.seekToNext();
            }
        }

        @Override
        public void onIsPlayingChanged(boolean isPlaying) {
            updatePlayPauseIcon();
        }

        @Override
        public void onPlayerError(@NonNull PlaybackException error) {
            showErrorCard(ErrorSource.PLAYBACK, "Playback failed: " + error.getMessage());
        }
    };

    private final MusicPlayerManager.PlaybackCallback playbackCallback = new MusicPlayerManager.PlaybackCallback() {
        @Override
        public void onTrackChanged(@NonNull MusicTrack track) {
            runOnUiThread(() -> {
                hideErrorCard();
                updateNowPlaying(track);
                adapter.setPlayingVideoId(track.videoId);
            });
        }

        @Override
        public void onLoading(boolean loading) {
            runOnUiThread(() -> loadingView.setVisibility(loading ? View.VISIBLE : View.GONE));
        }

        @Override
        public void onError(@NonNull String message) {
            runOnUiThread(() -> showErrorCard(ErrorSource.PLAYBACK, "Could not play: " + message));
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_music);

        bindViews();
        applyEdgeToEdgeInsets();
        setupPlayer();
        setupSearch();
        setupHeroCarousel();
        setupAutoSwipe();               // <-- start automatic swiping
        setupControls();
        setupMotion();
        updateNowPlaying(playerManager.getCurrentTrack());
        adapter.setPlayingVideoId(playerManager.getCurrentTrack() != null ? playerManager.getCurrentTrack().videoId : null);
    }

    private void bindViews() {
        root = findViewById(R.id.musicRoot);
        searchBar = findViewById(R.id.searchBar);
        searchInput = findViewById(R.id.etSearch);
        searchToggle = findViewById(R.id.btnSearchToggle);
        resultsList = findViewById(R.id.rvSearchResults);
        shimmerContainer = findViewById(R.id.shimmerContainer);
        errorCard = findViewById(R.id.errorCard);
        errorMessage = findViewById(R.id.tvErrorMessage);
        retryButton = findViewById(R.id.btnRetry);
        loadingView = findViewById(R.id.loadingView);
        artwork = findViewById(R.id.ivArtwork);
        title = findViewById(R.id.tvSongTitle);
        nowPlayingPanel = findViewById(R.id.nowPlayingPanel);
        artist = findViewById(R.id.tvArtistName);
        currentTime = findViewById(R.id.tvCurrentTime);
        duration = findViewById(R.id.tvDuration);
        playPause = findViewById(R.id.btnPlay);
        next = findViewById(R.id.btnNext);
        previous = findViewById(R.id.btnPrev);
        seekBar = findViewById(R.id.seekBar);
        headerWave = findViewById(R.id.ivHeaderWave);
        nowPlayingWave = findViewById(R.id.ivNowPlayingWave);

        tabNav = findViewById(R.id.tabNavLiked);
        tabAnu = findViewById(R.id.tabAnuLiked);
        tabBoth = findViewById(R.id.tabBothLiked);
        playlistTitle = findViewById(R.id.tvPlaylistTitle);
        playlistSubtitle = findViewById(R.id.tvPlaylistSubtitle);
        playlistMeta = findViewById(R.id.tvPlaylistMeta);
        rvTopArtists = findViewById(R.id.rvTopArtists);
        rvTrending = findViewById(R.id.rvTrending);
        rvMixes = findViewById(R.id.rvMixes);
        btnShufflePlay = findViewById(R.id.btnShufflePlay);
        heroPager = findViewById(R.id.heroPager);
        heroDots = findViewById(R.id.heroDots);

        findViewById(R.id.btnBackMusic).setOnClickListener(v -> {
            finish();
            MotionUtils.applyBackTransition(this);
        });
    }

    /** Keeps content clear of the status/nav bars now that the window draws edge-to-edge. */
    private void applyEdgeToEdgeInsets() {
        int baseLeft = root.getPaddingLeft();
        int baseTop = root.getPaddingTop();
        int baseRight = root.getPaddingRight();
        int baseBottom = root.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(baseLeft, baseTop + bars.top, baseRight, baseBottom + bars.bottom);
            return insets;
        });
    }

    private void setupPlayer() {
        playerManager = MusicPlayerManager.getInstance(this);
        playerManager.setCallback(playbackCallback);
        player = playerManager.getPlayer();
        player.setRepeatMode(Player.REPEAT_MODE_ALL);   // 🔁 always repeat the whole queue
        player.addListener(playerListener);
        mainHandler.post(progressRunnable);
    }
    private void setupSearch() {
        searchHelper = new YouTubeSearchHelper(YT_API_KEY);
        adapter = new SearchResultAdapter(this::onTrackClicked);
        resultsList.setLayoutManager(new LinearLayoutManager(this));
        resultsList.setAdapter(adapter);
        MotionUtils.setupRecyclerMotion(resultsList);

        setupMockData();

        searchInput.addTextChangedListener(new TextWatcher() {
            private Runnable pendingSearch;

            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (pendingSearch != null) searchInput.removeCallbacks(pendingSearch);
                pendingSearch = () -> search(s.toString().trim());
                searchInput.postDelayed(pendingSearch, 450);
            }

            @Override public void afterTextChanged(Editable s) {}
        });

        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                openSearchPage(searchInput.getText().toString().trim());
                return true;
            }
            return false;
        });

        retryButton.setOnClickListener(v -> {
            if (lastErrorSource == ErrorSource.SEARCH) search(lastQuery);
            else playerManager.retryCurrent();
        });

        searchToggle.setOnClickListener(v -> {
            openSearchPage("");
        });

        searchBar.setOnClickListener(v -> openSearchPage(""));
        searchInput.setFocusable(false);
        searchInput.setOnClickListener(v -> openSearchPage(searchInput.getText().toString().trim()));

        tabNav.setOnClickListener(v -> onTabSelected("Nav", "Arijit Singh"));
        tabAnu.setOnClickListener(v -> onTabSelected("Anu", "Lata Mangeshkar"));
        tabBoth.setOnClickListener(v -> onTabSelected("Both", "Romantic Duets"));

        btnShufflePlay.setOnClickListener(v -> {
            if (adapter.getItemCount() > 0) {
                int random = (int) (Math.random() * adapter.getItemCount());
                onTrackClicked(random, adapter.getCurrentList().get(random));
            } else {
                openSearchPage("Latest Romantic Hits");
            }
        });

        findViewById(R.id.bottomNavHome).setOnClickListener(v -> finish());
        findViewById(R.id.bottomNavSearch).setOnClickListener(v -> {
            openSearchPage("");
        });
        findViewById(R.id.bottomNavAdd).setOnClickListener(v -> {
            Toast.makeText(this, "Create Playlist Feature coming soon!", Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.bottomNavLibrary).setOnClickListener(v -> {
            Toast.makeText(this, "Library Feature coming soon!", Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.bottomNavSettings).setOnClickListener(v -> {
            Toast.makeText(this, "Opening Settings...", Toast.LENGTH_SHORT).show();
        });
    }

    private void setupMockData() {
        // Mock Top Artists
        List<Artist> artists = new ArrayList<>();
        artists.add(new Artist("Arijit Singh", ""));
        artists.add(new Artist("Darshan Raval", ""));
        artists.add(new Artist("Atif Aslam", ""));
        artists.add(new Artist("Jubin Nautiyal", ""));
        artists.add(new Artist("Pritam", ""));
        artists.add(new Artist("Neha Kakkar", ""));

        ArtistAdapter artistAdapter = new ArtistAdapter(artists);
        rvTopArtists.setAdapter(artistAdapter);

        // Trending Now
        SearchResultAdapter trendingAdapter = new SearchResultAdapter(this::onTrackClicked);
        rvTrending.setAdapter(trendingAdapter);
        searchHelper.search("Trending Love Songs", new YouTubeSearchHelper.SearchCallback() {
            @Override
            public void onResults(List<YouTubeSearchHelper.YoutubeTrack> results) {
                runOnUiThread(() -> trendingAdapter.submitList(results));
            }
            @Override public void onError(String message) {}
        });

        // YouTube Mixes
        SearchResultAdapter mixesAdapter = new SearchResultAdapter(this::onTrackClicked);
        rvMixes.setAdapter(mixesAdapter);
        searchHelper.search("YouTube Music Mix", new YouTubeSearchHelper.SearchCallback() {
            @Override
            public void onResults(List<YouTubeSearchHelper.YoutubeTrack> results) {
                runOnUiThread(() -> mixesAdapter.submitList(results));
            }
            @Override public void onError(String message) {}
        });
    }

    private void openSearchPage(String query) {
        Intent intent = new Intent(this, MusicSearchActivity.class);
        if (query != null && !query.trim().isEmpty()) {
            intent.putExtra(MusicSearchActivity.EXTRA_QUERY, query.trim());
        }
        startActivity(intent);
        MotionUtils.applyScreenTransition(this);
    }

    private void setupHeroCarousel() {
        heroCards.clear();
        heroCards.add(new HeroCard(
                "Your Music,\nYour Vibes",
                "Every song here,\na part of our story",
                "Shuffle Play",
                "Latest Romantic Hits",
                R.drawable.music_hero_section
        ));
        heroCards.add(new HeroCard(
                "Late Night\nLove Mix",
                "Soft songs for slow,\nquiet moments",
                "Play Mix",
                "Late Night Romantic Songs",
                R.drawable.music_hero_section
        ));
        heroCards.add(new HeroCard(
                "Trending\nTogether",
                "Fresh love tracks\npicked for today",
                "Explore",
                "Trending Love Songs",
                R.drawable.music_hero_section
        ));
        heroCards.add(new HeroCard(
                "Old Is\nGold",
                "Classic melodies\nfor both hearts",
                "Listen",
                "Classic Romantic Songs",
                R.drawable.music_hero_section
        ));

        HeroAdapter adapter = new HeroAdapter(heroCards, card -> openSearchPage(card.query));
        heroPager.setAdapter(adapter);
        heroPager.setOffscreenPageLimit(1);

        // Start at a large position so we can scroll right "forever"
        int startPosition = heroCards.size() * 1000;
        heroPager.setCurrentItem(startPosition, false);

        setupHeroDots(heroCards.size());
        heroPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                // Show correct dot for the real page
                updateHeroDots(position % heroCards.size());
            }
        });
        updateHeroDots(startPosition % heroCards.size());
    }

    // ------------------------------------------------------------
    // Auto‑swipe logic for the hero ViewPager2
    // ------------------------------------------------------------
    private void setupAutoSwipe() {
        if (heroPager.getAdapter() == null || heroPager.getAdapter().getItemCount() <= 1) {
            return;
        }

        autoSwipeRunnable = new Runnable() {
            @Override
            public void run() {
                int next = heroPager.getCurrentItem() + 1;
                heroPager.setCurrentItem(next, true);  // no wrap needed
                autoSwipeHandler.postDelayed(this, AUTO_SWIPE_DELAY);
            }
        };

        autoSwipeHandler.postDelayed(autoSwipeRunnable, AUTO_SWIPE_DELAY);

        heroPager.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                stopAutoSwipe();
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                startAutoSwipe();
            }
            return false;
        });
    }

    private void startAutoSwipe() {
        if (autoSwipeRunnable != null) {
            autoSwipeHandler.removeCallbacks(autoSwipeRunnable);
            autoSwipeHandler.postDelayed(autoSwipeRunnable, AUTO_SWIPE_DELAY);
        }
    }

    private void stopAutoSwipe() {
        if (autoSwipeRunnable != null) {
            autoSwipeHandler.removeCallbacks(autoSwipeRunnable);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        startAutoSwipe();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopAutoSwipe();
    }
    // ------------------------------------------------------------

    private void setupHeroDots(int count) {
        heroDots.removeAllViews();
        for (int i = 0; i < count; i++) {
            View dot = new View(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(6), dp(6));
            params.setMargins(dp(3), 0, dp(3), 0);
            heroDots.addView(dot, params);
        }
    }

    private void updateHeroDots(int activePosition) {
        for (int i = 0; i < heroDots.getChildCount(); i++) {
            View dot = heroDots.getChildAt(i);
            boolean active = i == activePosition;
            ViewGroup.LayoutParams params = dot.getLayoutParams();
            params.width = dp(active ? 18 : 6);
            params.height = dp(6);
            dot.setLayoutParams(params);

            GradientDrawable background = new GradientDrawable();
            background.setShape(GradientDrawable.RECTANGLE);
            background.setCornerRadius(dp(6));
            background.setColor(active ? 0xFFF8FAFC : 0xFF475569);
            dot.setBackground(background);
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static class Artist {
        final String name, imageUrl;
        Artist(String name, String imageUrl) { this.name = name; this.imageUrl = imageUrl; }
    }

    private interface HeroClickListener {
        void onHeroClicked(HeroCard card);
    }

    private static class HeroCard {
        final String title;
        final String subtitle;
        final String action;
        final String query;
        final int imageRes;

        HeroCard(String title, String subtitle, String action, String query, int imageRes) {
            this.title = title;
            this.subtitle = subtitle;
            this.action = action;
            this.query = query;
            this.imageRes = imageRes;
        }
    }

    private static class HeroAdapter extends RecyclerView.Adapter<HeroAdapter.VH> {
        private final List<HeroCard> cards;
        private final HeroClickListener listener;
        private final int realCount;

        HeroAdapter(List<HeroCard> cards, HeroClickListener listener) {
            this.cards = cards;
            this.listener = listener;
            this.realCount = cards.size();
        }

        @Override
        public int getItemCount() {
            // Fake infinite count – ViewPager2 will never reach the end
            return Integer.MAX_VALUE;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_music_hero_card, parent, false);
            return new VH(view);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            // Map infinite position to real card index
            HeroCard card = cards.get(position % realCount);
            holder.title.setText(card.title);
            holder.subtitle.setText(card.subtitle);
            holder.action.setText(card.action);
            holder.image.setImageResource(card.imageRes);
            holder.button.setOnClickListener(v -> listener.onHeroClicked(card));
        }

        static class VH extends RecyclerView.ViewHolder {
            final TextView title, subtitle, action;
            final ImageView image;
            final View button;

            VH(View view) {
                super(view);
                title = view.findViewById(R.id.tvHeroCardTitle);
                subtitle = view.findViewById(R.id.tvHeroCardSubtitle);
                action = view.findViewById(R.id.tvHeroCardAction);
                image = view.findViewById(R.id.ivHeroImage);
                button = view.findViewById(R.id.heroActionButton);
            }
        }
    }


    private static class ArtistAdapter extends RecyclerView.Adapter<ArtistAdapter.VH> {
        private final List<Artist> artists;
        ArtistAdapter(List<Artist> artists) { this.artists = artists; }
        @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new VH(android.view.LayoutInflater.from(p.getContext()).inflate(R.layout.item_music_artist, p, false));
        }
        @Override public void onBindViewHolder(@NonNull VH h, int p) {
            Artist a = artists.get(p);
            h.t.setText(a.name);

            // Only show stroke for the first artist as per screenshot
            if (h.i instanceof com.google.android.material.imageview.ShapeableImageView) {
                com.google.android.material.imageview.ShapeableImageView siv = (com.google.android.material.imageview.ShapeableImageView) h.i;
                siv.setStrokeWidth(p == 0 ? 4f : 0f);
            }

            // Placeholder images
            h.i.setImageResource(R.drawable.music);
        }
        @Override public int getItemCount() { return artists.size(); }
        static class VH extends RecyclerView.ViewHolder {
            TextView t; ImageView i;
            VH(View v) { super(v); t = v.findViewById(R.id.tvArtistName); i = v.findViewById(R.id.ivArtist); }
        }
    }

    private void onTabSelected(String name, String query) {
        updateTabUI(name);
        playlistTitle.setText(name + "'s Favourite Songs 💜");
        playlistSubtitle.setText("Songs that touch " + (name.equals("Both") ? "our" : name + "'s") + " heart 🥰");
        search(query);
    }

    private void updateTabUI(String activeTab) {
        int selectedBg = R.drawable.bg_tab_selected;
        int unselectedBg = R.drawable.bg_tab_unselected;
        int selectedColor = 0xFFF0E6FF;
        int unselectedColor = 0xFF9B8DB0;

        tabNav.setBackgroundResource(activeTab.equals("Nav") ? selectedBg : unselectedBg);
        tabAnu.setBackgroundResource(activeTab.equals("Anu") ? selectedBg : unselectedBg);
        tabBoth.setBackgroundResource(activeTab.equals("Both") ? selectedBg : unselectedBg);

        updateTabTextAndIcon(tabNav, activeTab.equals("Nav") ? selectedColor : unselectedColor);
        updateTabTextAndIcon(tabAnu, activeTab.equals("Anu") ? selectedColor : unselectedColor);
        updateTabTextAndIcon(tabBoth, activeTab.equals("Both") ? selectedColor : unselectedColor);
    }

    private void updateTabTextAndIcon(View tab, int color) {
        if (tab instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) tab;
            for (int i = 0; i < group.getChildCount(); i++) {
                View child = group.getChildAt(i);
                if (child instanceof TextView) ((TextView) child).setTextColor(color);
                if (child instanceof ImageView) ((ImageView) child).setColorFilter(color);
            }
        }
    }

    private void setupControls() {
        playPause.setOnClickListener(v -> {
            if (player.isPlaying()) playerManager.pause();
            else playerManager.play();
            updatePlayPauseIcon();
        });

        next.setOnClickListener(v -> playerManager.skipToNext());
        previous.setOnClickListener(v -> playerManager.skipToPrevious());

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    long durationMs = player.getDuration();
                    if (durationMs > 0) {
                        playerManager.seekTo((long) ((progress / 1000f) * durationMs));
                    }
                }
            }

            @Override public void onStartTrackingTouch(SeekBar seekBar) { userSeeking = true; }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { userSeeking = false; }
        });
    }

    private void setupMotion() {
        MotionUtils.addPressScale(playPause);
        MotionUtils.addPressScale(next);
        MotionUtils.addPressScale(previous);
        MotionUtils.addPressScale(tabNav);
        MotionUtils.addPressScale(tabAnu);
        MotionUtils.addPressScale(tabBoth);
        MotionUtils.addPressScale(findViewById(R.id.btnBackMusic));

        MotionUtils.revealStaggered(
                new View[]{
                        heroPager,
                        findViewById(R.id.tabNavLiked).getParent() instanceof View ? (View)findViewById(R.id.tabNavLiked).getParent() : null,
                        playlistTitle,
                        resultsList,
                        findViewById(R.id.nowPlayingPanel)
                },
                60, 90
        );
    }

    private void search(String query) {
        if (query.isEmpty()) return;
        lastQuery = query;
        hideErrorCard();
        showShimmer(true);
        searchHelper.search(query, new YouTubeSearchHelper.SearchCallback() {
            @Override
            public void onResults(List<YouTubeSearchHelper.YoutubeTrack> results) {
                runOnUiThread(() -> {
                    showShimmer(false);
                    adapter.submitList(results);

                    int count = results.size();
                    if (count > 0) {
                        playlistMeta.setText(count + " songs • " + (count * 3) + " mins");
                    } else {
                        playlistMeta.setText("0 songs");
                        Toast.makeText(MusicActivity.this, "No songs found", Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    showShimmer(false);
                    showErrorCard(ErrorSource.SEARCH, "Search failed: " + message);
                });
            }
        });
    }

    private void onTrackClicked(int position, @NonNull YouTubeSearchHelper.YoutubeTrack youtubeTrack) {
        List<MusicTrack> queue = new ArrayList<>();
        for (YouTubeSearchHelper.YoutubeTrack t : adapter.getCurrentList()) {
            queue.add(MusicTrack.fromYoutubeResult(t));
        }
        playerManager.setQueueAndPlay(queue, position);
        player.setRepeatMode(Player.REPEAT_MODE_ALL);   // ← unstoppable!
    }

    private void updateNowPlaying(MusicTrack track) {
        if (track == null) {
            nowPlayingPanel.setVisibility(View.GONE);
            return;
        }
        nowPlayingPanel.setVisibility(View.VISIBLE);
        title.setText(track.title);
        artist.setText(track.artist);
        if (!track.thumbnailUrl.isEmpty()) {
            Glide.with(this).load(track.thumbnailUrl).centerCrop().into(artwork);
        }
    }

    private void updateProgress() {
        long position = Math.max(0, player.getCurrentPosition());
        long durationMs = player.getDuration();
        currentTime.setText(formatTime(position));
        duration.setText(durationMs > 0 ? formatTime(durationMs) : "0:00");
        if (!userSeeking && durationMs > 0) {
            seekBar.setProgress((int) ((position / (float) durationMs) * 1000));
        }
    }

    private void updatePlayPauseIcon() {
        boolean isPlaying = player.isPlaying();
        playPause.setImageResource(isPlaying ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play);

        // Simple wave animation toggle
        if (isPlaying) {
            startWaveAnimation(headerWave);
            startWaveAnimation(nowPlayingWave);
        } else {
            headerWave.animate().cancel();
            headerWave.setScaleY(1f);
            nowPlayingWave.animate().cancel();
            nowPlayingWave.setScaleY(1f);
        }
    }

    private void startWaveAnimation(View view) {
        if (view == null) return;
        view.animate().scaleY(0.6f).setDuration(400).withEndAction(() -> {
            view.animate().scaleY(1.2f).setDuration(400).withEndAction(() -> startWaveAnimation(view)).start();
        }).start();
    }

    private String formatTime(long millis) {
        long totalSeconds = millis / 1000;
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        return String.format(Locale.US, "%d:%02d", minutes, seconds);
    }

    // ---- Shimmer skeleton (search loading state) ----

    private void showShimmer(boolean show) {
        shimmerContainer.setVisibility(show ? View.VISIBLE : View.GONE);
        resultsList.setVisibility(show ? View.GONE : View.VISIBLE);
        if (show) startShimmerAnimators(); else stopShimmerAnimators();
    }

    private void startShimmerAnimators() {
        if (!shimmerAnimators.isEmpty()) return; // already running
        int[] counter = {0};
        collectShimmerLeaves(shimmerContainer, counter);
    }

    private void collectShimmerLeaves(View view, int[] counter) {
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                collectShimmerLeaves(group.getChildAt(i), counter);
            }
        } else {
            ObjectAnimator anim = ObjectAnimator.ofFloat(view, "alpha", 0.35f, 1f, 0.35f);
            anim.setDuration(1100);
            anim.setStartDelay((counter[0]++ % 6) * 90L);
            anim.setRepeatCount(ValueAnimator.INFINITE);
            anim.start();
            shimmerAnimators.add(anim);
        }
    }

    private void stopShimmerAnimators() {
        for (ObjectAnimator anim : shimmerAnimators) anim.cancel();
        shimmerAnimators.clear();
    }

    // ---- Inline error card ----

    private void showErrorCard(ErrorSource source, String message) {
        showShimmer(false);
        lastErrorSource = source;
        errorMessage.setText(message);
        errorCard.setVisibility(View.VISIBLE);
        resultsList.setVisibility(View.GONE);
    }

    private void hideErrorCard() {
        if (errorCard.getVisibility() == View.VISIBLE) {
            errorCard.setVisibility(View.GONE);
            resultsList.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mainHandler.removeCallbacksAndMessages(null);
        autoSwipeHandler.removeCallbacksAndMessages(null); // cleanup auto‑swipe
        stopShimmerAnimators();
        player.removeListener(playerListener);
        playerManager.setCallback(null);
    }
}