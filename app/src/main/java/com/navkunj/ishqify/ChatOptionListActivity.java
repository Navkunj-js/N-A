package com.navkunj.ishqify;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

public class ChatOptionListActivity extends AppCompatActivity {

    private static final String EXTRA_SCREEN = "screen";
    private static final String SCREEN_MESSAGE = "message";
    private static final String SCREEN_MEDIA = "media";
    private static final String SCREEN_PERSONALIZATION = "personalization";

    public static void openMessageAppearance(Context context) {
        open(context, SCREEN_MESSAGE);
    }

    public static void openMediaDownloads(Context context) {
        open(context, SCREEN_MEDIA);
    }

    public static void openPersonalization(Context context) {
        open(context, SCREEN_PERSONALIZATION);
    }

    private static void open(Context context, String screen) {
        Intent intent = new Intent(context, ChatOptionListActivity.class);
        intent.putExtra(EXTRA_SCREEN, screen);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_option_list);
        MotionUtils.applyScreenTransition(this);

        AppearanceManager.applyGlobalWallpaper(this, findViewById(R.id.chatOptionBg));
        AppearanceManager.tintOverlay(this, findViewById(R.id.chatOptionOverlay));
        findViewById(R.id.btnBackChatOption).setOnClickListener(v -> finish());
        MotionUtils.addPressScale(findViewById(R.id.btnBackChatOption));

        bindScreen(getIntent().getStringExtra(EXTRA_SCREEN));
    }

    private void bindScreen(String screen) {
        LinearLayout list = findViewById(R.id.chatOptionList);
        list.removeAllViews();

        if (SCREEN_MEDIA.equals(screen)) {
            setHeader("Media & Downloads", "Choose how media behaves inside chat");
            addInfoRow(list, "Open media inside app", "Photos, audio and video stay inside N&A.");
            addInfoRow(list, "Cloudinary media", "Uploaded chat media continues using existing Cloudinary links.");
            addInfoRow(list, "Download behavior", "Manual download prompts are avoided where in-app preview is available.");
            return;
        }

        if (SCREEN_PERSONALIZATION.equals(screen)) {
            setHeader("Chat Personalization", "Small chat behaviors that make the chat feel alive");
            addSwitchRow(list, "Typing Indicator", "Show when your partner is typing.", "chat_typing_indicator", true);
            addSwitchRow(list, "Read Receipts", "Show seen status for messages.", "chat_read_receipts", true);
            addSwitchRow(list, "Reply Preview", "Show replied message preview in the composer.", "chat_reply_preview", true);
            return;
        }

        setHeader("Message Appearance", "Choose text size and bubble style");
        addBubbleStyleRow(list, "Classic Bubbles", AppearancePreferences.BUBBLE_CLASSIC);
        addBubbleStyleRow(list, "Modern Bubbles", AppearancePreferences.BUBBLE_MODERN);
        addBubbleStyleRow(list, "Romantic Bubbles", AppearancePreferences.BUBBLE_ROMANTIC);
        addFontSizeRow(list, "Small Text", AppearancePreferences.FONT_SMALL);
        addFontSizeRow(list, "Medium Text", AppearancePreferences.FONT_MEDIUM);
        addFontSizeRow(list, "Large Text", AppearancePreferences.FONT_LARGE);
    }

    private void setHeader(String title, String subtitle) {
        ((TextView) findViewById(R.id.chatOptionTitle)).setText(title);
        ((TextView) findViewById(R.id.chatOptionSubtitle)).setText(subtitle);
    }

    private void addBubbleStyleRow(LinearLayout list, String label, String value) {
        boolean selected = value.equals(AppearancePreferences.getBubbleStyle(this));
        View row = createTextRow(label, selected ? "Selected bubble style" : "Tap to apply");
        row.setOnClickListener(v -> {
            AppearancePreferences.setBubbleStyle(this, value);
            Toast.makeText(this, label + " applied", Toast.LENGTH_SHORT).show();
            bindScreen(SCREEN_MESSAGE);
        });
        list.addView(row);
    }

    private void addFontSizeRow(LinearLayout list, String label, String value) {
        boolean selected = value.equals(AppearancePreferences.getFontSize(this));
        View row = createTextRow(label, selected ? "Selected text size" : "Tap to apply");
        row.setOnClickListener(v -> {
            AppearancePreferences.setFontSize(this, value);
            Toast.makeText(this, label + " applied", Toast.LENGTH_SHORT).show();
            bindScreen(SCREEN_MESSAGE);
        });
        list.addView(row);
    }

    private void addInfoRow(LinearLayout list, String title, String subtitle) {
        list.addView(createTextRow(title, subtitle));
    }

    private View createTextRow(String title, String subtitle) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(16), dp(13), dp(16), dp(13));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, dp(10));
        row.setLayoutParams(params);
        AppearanceManager.applyAccentStroke(this, row);

        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextColor(0xFFFFFFFF);
        titleView.setTextSize(16f);
        titleView.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);

        TextView subtitleView = new TextView(this);
        subtitleView.setText(subtitle);
        subtitleView.setTextColor(0xDDFDEBF1);
        subtitleView.setTextSize(12f);
        subtitleView.setPadding(0, dp(4), 0, 0);

        row.addView(titleView);
        row.addView(subtitleView);
        MotionUtils.addPressScale(row);
        return row;
    }

    private void addSwitchRow(LinearLayout list, String title, String subtitle, String key, boolean defaultValue) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(13), dp(16), dp(13));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, dp(10));
        row.setLayoutParams(params);
        AppearanceManager.applyAccentStroke(this, row);

        LinearLayout textWrap = new LinearLayout(this);
        textWrap.setOrientation(LinearLayout.VERTICAL);
        row.addView(textWrap, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextColor(0xFFFFFFFF);
        titleView.setTextSize(16f);
        titleView.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);

        TextView subtitleView = new TextView(this);
        subtitleView.setText(subtitle);
        subtitleView.setTextColor(0xDDFDEBF1);
        subtitleView.setTextSize(12f);
        subtitleView.setPadding(0, dp(4), dp(10), 0);

        textWrap.addView(titleView);
        textWrap.addView(subtitleView);

        SwitchCompat switchView = new SwitchCompat(this);
        switchView.setChecked(getSharedPreferences("chat_option_preferences", MODE_PRIVATE).getBoolean(key, defaultValue));
        switchView.setThumbTintList(AppearanceManager.chatAccentTint(this));
        switchView.setTrackTintList(AppearanceManager.chatAccentTint(this));
        switchView.setOnCheckedChangeListener((buttonView, checked) ->
                getSharedPreferences("chat_option_preferences", MODE_PRIVATE).edit().putBoolean(key, checked).apply());
        row.addView(switchView);

        row.setOnClickListener(v -> switchView.setChecked(!switchView.isChecked()));
        MotionUtils.addPressScale(row);
        list.addView(row);
    }

    @Override
    public void finish() {
        super.finish();
        MotionUtils.applyBackTransition(this);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
