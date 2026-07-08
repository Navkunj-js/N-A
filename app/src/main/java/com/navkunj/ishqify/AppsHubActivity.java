package com.navkunj.ishqify;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Apps Hub — opened from the "More" tab. UI-only placeholder grid of
 * upcoming mini-apps. No functionality is wired up yet; tapping a card
 * just shows a "coming soon" toast.
 */
public class AppsHubActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_apps_hub);
        MotionUtils.applyScreenTransition(this);

        bindHeader();
        bindCards();
        runEntranceAnimation();
    }

    private void bindHeader() {
        ImageView backButton = findViewById(R.id.btnBackAppsHub);
        backButton.setOnClickListener(v -> finish());
        MotionUtils.addPressScale(backButton);
    }

    private void bindCards() {
        bindCard(R.id.cardLoveLine);
        bindCard(R.id.cardCoupleGoals);
        bindCard(R.id.cardRelationshipStats);
        bindCard(R.id.cardFuturePlans);
        bindCard(R.id.cardDreamBook);
        bindCard(R.id.cardBucketList);
    }

    /** Parses the "emoji|title|subtitle" tag set on each <include> and fills the card. */
    private void bindCard(int rowId) {
        View card = findViewById(rowId);
        if (card == null || !(card.getTag() instanceof String)) return;

        String[] parts = ((String) card.getTag()).split("\\|");
        String emoji = parts.length > 0 ? parts[0] : "✨";
        String title = parts.length > 1 ? parts[1] : "Coming soon";
        String subtitle = parts.length > 2 ? parts[2] : "Coming soon";

        TextView emojiView = card.findViewById(R.id.appCardEmoji);
        TextView titleView = card.findViewById(R.id.appCardTitle);
        TextView subtitleView = card.findViewById(R.id.appCardSubtitle);
        if (emojiView != null) emojiView.setText(emoji);
        if (titleView != null) titleView.setText(title);
        if (subtitleView != null) subtitleView.setText(subtitle);

        card.setOnClickListener(v -> Toast.makeText(
                this, title + " — coming soon " + emoji, Toast.LENGTH_SHORT).show());
        MotionUtils.addPressScale(card);
    }

    private void runEntranceAnimation() {
        View[] cards = {
                findViewById(R.id.cardLoveLine),
                findViewById(R.id.cardCoupleGoals),
                findViewById(R.id.cardRelationshipStats),
                findViewById(R.id.cardFuturePlans),
                findViewById(R.id.cardDreamBook),
                findViewById(R.id.cardBucketList)
        };
        MotionUtils.revealStaggered(cards, 100, 60);
    }

    @Override
    public void finish() {
        super.finish();
        MotionUtils.applyBackTransition(this);
    }
}
