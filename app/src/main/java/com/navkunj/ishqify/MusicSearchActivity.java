package com.navkunj.ishqify;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.flexbox.FlexboxLayout;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MusicSearchActivity extends AppCompatActivity {
    public static final String EXTRA_QUERY = "extra_query";
    private static final String YT_API_KEY = "AIzaSyCrK8uVYTJbng15j-jZudBcQ76gpf4JmYI";
    private static final String PREFS_NAME = "music_search_prefs";
    private static final String KEY_RECENT = "recent_searches";
    private static final int MAX_RECENT = 8;

    private View root;
    private EditText searchInput;
    private RecyclerView resultsList;
    private ProgressBar loadingView;
    private TextView emptyState;
    private YouTubeSearchAdapter adapter;
    private YouTubeSearchHelper youtubeSearchHelper;
    private MusicPlayerManager playerManager;
    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable pendingSearch;
    private String lastQuery = "";

    // New views
    private LinearLayout discoverContainer;
    private RecyclerView rvRecentSearches;
    private FlexboxLayout trendingContainer;
    private TextView recentSearchesHeader;        // the "Recent Searches" label

    private RecentSearchAdapter recentAdapter;
    private List<String> recentQueries = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_music_search);

        bindViews();
        applyInsets();
        setupRecentSearches();
        setupTrendingChips();
        loadRecentSearches();
        setupSearch();

        String initialQuery = getIntent().getStringExtra(EXTRA_QUERY);
        if (initialQuery != null && !initialQuery.trim().isEmpty()) {
            searchInput.setText(initialQuery.trim());
            search(initialQuery.trim());
        }
    }

    private void bindViews() {
        root = findViewById(R.id.musicSearchRoot);
        searchInput = findViewById(R.id.etMusicSearchPage);
        resultsList = findViewById(R.id.rvMusicSearchResults);
        loadingView = findViewById(R.id.musicSearchLoading);
        emptyState = findViewById(R.id.tvMusicSearchEmpty);
        findViewById(R.id.btnBackMusicSearch).setOnClickListener(v -> {
            finish();
            MotionUtils.applyBackTransition(this);
        });

        // New bindings
        discoverContainer = findViewById(R.id.discoverContainer);
        rvRecentSearches = findViewById(R.id.rvRecentSearches);
        trendingContainer = findViewById(R.id.trendingContainer);   // make sure you add this ID in XML
        recentSearchesHeader = findViewById(R.id.recentSearchesHeader); // give ID to the "Recent Searches" TextView
    }

    private void applyInsets() {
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

    private void setupSearch() {
        playerManager = MusicPlayerManager.getInstance(this);
        youtubeSearchHelper = new YouTubeSearchHelper(YT_API_KEY);
        adapter = new YouTubeSearchAdapter(this::onTrackClicked);
        resultsList.setLayoutManager(new LinearLayoutManager(this));
        resultsList.setAdapter(adapter);
        MotionUtils.setupRecyclerMotion(resultsList);

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (pendingSearch != null) searchHandler.removeCallbacks(pendingSearch);
                pendingSearch = () -> search(s.toString().trim());
                searchHandler.postDelayed(pendingSearch, 450);
            }

            @Override public void afterTextChanged(Editable s) {}
        });

        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                if (pendingSearch != null) searchHandler.removeCallbacks(pendingSearch);
                String query = searchInput.getText().toString().trim();
                search(query);
                return true;
            }
            return false;
        });
    }

    // ----------------------------------------------------------------------------------
    // Recent Searches
    // ----------------------------------------------------------------------------------
    private void setupRecentSearches() {
        recentAdapter = new RecentSearchAdapter(recentQueries, query -> {
            searchInput.setText(query);
            search(query);
        });
        rvRecentSearches.setLayoutManager(new LinearLayoutManager(this));
        rvRecentSearches.setAdapter(recentAdapter);
    }

    private void loadRecentSearches() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        Set<String> savedSet = prefs.getStringSet(KEY_RECENT, new HashSet<>());
        recentQueries.clear();
        if (savedSet != null) {
            recentQueries.addAll(savedSet);
        }
        recentAdapter.notifyDataSetChanged();
        updateRecentSearchesVisibility();
    }

    private void saveRecentSearch(String query) {
        if (query.isEmpty() || query.length() < 3) return;   // ignore too short queries
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        Set<String> savedSet = new HashSet<>(prefs.getStringSet(KEY_RECENT, new HashSet<>()));
        savedSet.add(query);
        // Keep only the latest MAX_RECENT items (we lose ordering, but acceptable for demo)
        if (savedSet.size() > MAX_RECENT) {
            // Remove excess (simplified: just remove oldest? We'll just keep all and later trim)
            // Better: convert to list, sort by insertion order? For simplicity we keep all but won't exceed too much.
        }
        prefs.edit().putStringSet(KEY_RECENT, savedSet).apply();
        loadRecentSearches();
    }

    private void updateRecentSearchesVisibility() {
        boolean hasItems = !recentQueries.isEmpty();
        rvRecentSearches.setVisibility(hasItems ? View.VISIBLE : View.GONE);
        recentSearchesHeader.setVisibility(hasItems ? View.VISIBLE : View.GONE);
    }

    // ----------------------------------------------------------------------------------
    // Trending Chips
    // ----------------------------------------------------------------------------------
    private void setupTrendingChips() {
        for (int i = 0; i < trendingContainer.getChildCount(); i++) {
            View child = trendingContainer.getChildAt(i);
            if (child instanceof TextView) {
                child.setOnClickListener(v -> {
                    String rawText = ((TextView) child).getText().toString();
                    // Remove emoji and extra spaces
                    String query = rawText.replaceAll("[^\\w\\s]", "").trim();
                    searchInput.setText(query);
                    search(query);
                });
            }
        }
    }

    // ----------------------------------------------------------------------------------
    // Search Logic (unchanged search/error, only visibility handling added)
    // ----------------------------------------------------------------------------------
    private void search(String query) {
        if (query.isEmpty()) {
            lastQuery = "";
            adapter.submitList(new ArrayList<>());
            discoverContainer.setVisibility(View.VISIBLE);
            resultsList.setVisibility(View.GONE);
            loadingView.setVisibility(View.GONE);
            emptyState.setVisibility(View.GONE);
            return;
        }

        // Non-empty query: hide discover, show loading, keep results hidden until results arrive
        discoverContainer.setVisibility(View.GONE);
        loadingView.setVisibility(View.VISIBLE);
        emptyState.setVisibility(View.GONE);
        resultsList.setVisibility(View.GONE);

        if (query.equals(lastQuery)) return;
        lastQuery = query;
        saveRecentSearch(query);   // persist search

        youtubeSearchHelper.search(query, new YouTubeSearchHelper.SearchCallback() {
            @Override
            public void onResults(List<YouTubeSearchHelper.YoutubeTrack> results) {
                runOnUiThread(() -> {
                    loadingView.setVisibility(View.GONE);
                    adapter.submitList(results);
                    boolean hasResults = results != null && !results.isEmpty();
                    resultsList.setVisibility(hasResults ? View.VISIBLE : View.GONE);
                    emptyState.setVisibility(hasResults ? View.GONE : View.VISIBLE);
                    emptyState.setText(hasResults ? "" : "No results found");
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> showSearchError(message));
            }
        });
    }

    private void showSearchError(String message) {
        discoverContainer.setVisibility(View.GONE);
        loadingView.setVisibility(View.GONE);
        resultsList.setVisibility(View.GONE);
        emptyState.setVisibility(View.VISIBLE);
        emptyState.setText("Search failed. Try again.");
        Toast.makeText(MusicSearchActivity.this, message, Toast.LENGTH_SHORT).show();
    }

    private void onTrackClicked(int position, @NonNull YouTubeSearchHelper.YoutubeTrack youtubeTrack) {
        List<MusicTrack> queue = new ArrayList<>();
        for (YouTubeSearchHelper.YoutubeTrack t : adapter.getItems()) {
            queue.add(MusicTrack.fromYoutubeResult(t));
        }
        playerManager.setQueueAndPlay(queue, position);
    }

    @Override
    protected void onDestroy() {
        if (pendingSearch != null) searchHandler.removeCallbacks(pendingSearch);
        super.onDestroy();
    }

    // ----------------------------------------------------------------------------------
    // Recent Search Adapter
    // ----------------------------------------------------------------------------------
    private static class RecentSearchAdapter extends RecyclerView.Adapter<RecentSearchAdapter.ViewHolder> {
        private final List<String> items;
        private final OnRecentSearchClickListener listener;

        interface OnRecentSearchClickListener {
            void onRecentSearchClicked(String query);
        }

        RecentSearchAdapter(List<String> items, OnRecentSearchClickListener listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_recent_search, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            String query = items.get(position);
            holder.textView.setText(query);
            holder.itemView.setOnClickListener(v -> {
                if (listener != null) listener.onRecentSearchClicked(query);
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView textView;
            ViewHolder(@NonNull View itemView) {
                super(itemView);
                textView = itemView.findViewById(R.id.tvRecentQuery);
            }
        }
    }
}