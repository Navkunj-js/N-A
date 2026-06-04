package com.navkunj.ishqify;

import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.view.View;
import android.widget.RelativeLayout;
import android.content.Intent;

import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    // ðŸ’– Navigation Layouts

    LinearLayout navStory, navMessages, navHome, navMemories, navMore;

    // ðŸ’– Icons

    ImageView iconStory, iconMessages, iconHome, iconMemories, iconMore;

    // ðŸ’– Texts

    TextView textStory, textMessages, textHome, textMemories, textMore;

    // ðŸ’– Timer Texts

    TextView dayText, hourText, minuteText, secondText;
    ImageView leftProfileImage, rightProfileImage, surpriseLeftImage, surpriseRightImage;
    TextView leftProfileName, rightProfileName, loveNoteGreeting, loveNoteBody, loveNoteSignature;

    // ðŸ’– Timer Handler

    Handler handler = new Handler();

    private String currentUser;
    private String partnerUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);

        currentUser = AppIdentity.getUser(this);
        if (currentUser == null) {
            startActivity(new Intent(this, IdentityActivity.class));
            finish();
            return;
        }
        partnerUser = AppIdentity.getPartner(currentUser);

        Log.d("CRASH_TEST", "1");




        // ðŸ”¥ Initialize Nav Layouts


        navStory = findViewById(R.id.navStory);
        Log.d("CRASH_TEST", "2");
        navMessages = findViewById(R.id.navMessages);
        navHome = findViewById(R.id.navHome);
        navMemories = findViewById(R.id.navMemories);
        navMore = findViewById(R.id.navMore);



        // ðŸ”¥ Initialize Icons

        iconStory = findViewById(R.id.iconStory);
        iconMessages = findViewById(R.id.iconMessages);
        iconHome = findViewById(R.id.iconHome);
        iconMemories = findViewById(R.id.iconMemories);
        iconMore = findViewById(R.id.iconMore);

        // ðŸ”¥ Initialize Texts

        textStory = findViewById(R.id.textStory);
        textMessages = findViewById(R.id.textMessages);
        textHome = findViewById(R.id.textHome);
        textMemories = findViewById(R.id.textMemories);
        textMore = findViewById(R.id.textMore);
        leftProfileImage = findViewById(R.id.leftProfileImage);
        rightProfileImage = findViewById(R.id.rightProfileImage);
        leftProfileName = findViewById(R.id.leftProfileName);
        rightProfileName = findViewById(R.id.rightProfileName);
        loveNoteGreeting = findViewById(R.id.loveNoteGreeting);
        loveNoteBody = findViewById(R.id.loveNoteBody);
        loveNoteSignature = findViewById(R.id.loveNoteSignature);
        surpriseLeftImage = findViewById(R.id.surpriseLeftImage);
        surpriseRightImage = findViewById(R.id.surpriseRightImage);

        // ðŸ’– Timer Views

        dayText = findViewById(R.id.dayText);
        Log.d("CRASH_TEST", "3");
        hourText = findViewById(R.id.hourText);
        minuteText = findViewById(R.id.minuteText);
        secondText = findViewById(R.id.secondText);

        // ðŸ’– Start Timer

        startLoveTimer();
        updateProfileUi();

        // &eth;&Yuml;&rsquo;&ndash; Default Selected

        selectTab(navHome);
//        Log.d("CRASH_TEST", "4");
        // ðŸ”¥ Click Listeners

        navStory.setOnClickListener(v -> selectTab(navStory));

        navMessages.setOnClickListener(v -> {

            selectTab(navMessages);

            Class<?> destination = ChatSession.isPaired(this)
                    ? ChatActivity.class
                    : PairChatActivity.class;
            Intent intent = new Intent(MainActivity.this, destination);
            if (destination == ChatActivity.class) {
                intent.putExtra("sender", currentUser);
                intent.putExtra("partner", partnerUser);
            }

            startActivity(intent);

        });




        navHome.setOnClickListener(v -> selectTab(navHome));

        navMemories.setOnClickListener(v -> {
            selectTab(navMemories);
            startActivity(new Intent(MainActivity.this, MemoriesActivity.class));
        });

        navMore.setOnClickListener(v -> selectTab(navMore));

    }

    // ðŸ’– TAB SELECTION

    @Override
    protected void onResume() {
        super.onResume();
        currentUser = AppIdentity.getUser(this);
        if (currentUser == null) return;
        partnerUser = AppIdentity.getPartner(currentUser);
        updateProfileUi();
        if (navHome != null) selectTab(navHome);
    }

    private void selectTab(LinearLayout selectedTab){

        resetTabs();

        // ðŸŒ¸ Selected Background

        selectedTab.setBackgroundResource(R.drawable.selected_tab_bg);

        // âœ¨ Animation

        selectedTab.animate()
                .scaleX(1.06f)
                .scaleY(1.06f)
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

        if (leftProfileImage != null) leftProfileImage.setImageResource(currentAvatar);
        if (rightProfileImage != null) rightProfileImage.setImageResource(partnerAvatar);
        if (surpriseLeftImage != null) surpriseLeftImage.setImageResource(currentAvatar);
        if (surpriseRightImage != null) surpriseRightImage.setImageResource(partnerAvatar);

        if (leftProfileName != null) {
            leftProfileName.setText(currentIsNav ? "Nav \uD83D\uDC97" : "Anu \uD83C\uDF80");
            leftProfileName.setBackgroundResource(currentIsNav ? R.drawable.boy_name_bg : R.drawable.girl_name_bg);
        }
        if (rightProfileName != null) {
            rightProfileName.setText(currentIsNav ? "Anu \uD83C\uDF80" : "Nav \uD83D\uDC97");
            rightProfileName.setBackgroundResource(currentIsNav ? R.drawable.girl_name_bg : R.drawable.boy_name_bg);
        }
        if (loveNoteGreeting != null) loveNoteGreeting.setText("Hey " + currentUser + ",");
        if (loveNoteBody != null) {
            loveNoteBody.setText("Just a reminder... you're the\nbest part of my every day. \uD83D\uDC97");
        }
        if (loveNoteSignature != null) loveNoteSignature.setText("- " + partnerUser + " \u2661");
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

        navMessages.setScaleX(1f);
        navMessages.setScaleY(1f);

        navHome.setScaleX(1f);
        navHome.setScaleY(1f);

        navMemories.setScaleX(1f);
        navMemories.setScaleY(1f);

        navMore.setScaleX(1f);
        navMore.setScaleY(1f);

        // ðŸŒ¸ Inactive Colors

        int inactiveColor = Color.parseColor("#FDEBF1");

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
}

