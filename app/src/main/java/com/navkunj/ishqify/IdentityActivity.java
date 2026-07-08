package com.navkunj.ishqify;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.FirebaseDatabase;

public class IdentityActivity extends AppCompatActivity {

    private LinearLayout anuChoice;
    private LinearLayout navChoice;
    private EditText accessCodeInput;
    private String selectedUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_identity);
        MotionUtils.applyScreenTransition(this);

        anuChoice = findViewById(R.id.choiceAnu);
        navChoice = findViewById(R.id.choiceNav);
        accessCodeInput = findViewById(R.id.accessCodeInput);
        TextView loginButton = findViewById(R.id.loginButton);

        anuChoice.setOnClickListener(view -> selectUser(AppIdentity.ANU));
        navChoice.setOnClickListener(view -> selectUser(AppIdentity.NAV));
        loginButton.setOnClickListener(view -> login());
        MotionUtils.addPressScale(anuChoice);
        MotionUtils.addPressScale(navChoice);
        MotionUtils.addPressScale(loginButton);
        MotionUtils.revealStaggered(new android.view.View[]{anuChoice, navChoice, accessCodeInput, loginButton}, 120, 70);
    }

    private void selectUser(String user) {
        selectedUser = user;
        anuChoice.setAlpha(AppIdentity.ANU.equals(user) ? 1f : 0.62f);
        navChoice.setAlpha(AppIdentity.NAV.equals(user) ? 1f : 0.62f);
    }

    private void login() {
        if (!AppIdentity.isValidUser(selectedUser)) {
            Toast.makeText(this, "Choose Nav or Anu first.", Toast.LENGTH_SHORT).show();
            return;
        }

        String code = accessCodeInput.getText().toString();
        if (!AppIdentity.isValidAccessCode(code)) {
            accessCodeInput.setError("Wrong access code");
            return;
        }

        AppIdentity.saveUser(this, selectedUser);
        ChatSession.startSharedRoom(this, selectedUser);
        LoveNotificationScheduler.syncForCurrentUser(this);
        FcmTokenManager.syncToken(this);
        registerSharedRoomMember();
    }

    private void registerSharedRoomMember() {
        String deviceId = DeviceIdentity.getOrCreate(this);
        FirebaseDatabase.getInstance()
                .getReference("rooms")
                .child(ChatSession.getSharedRoomId())
                .child("members")
                .child(deviceId)
                .setValue(selectedUser)
                .addOnSuccessListener(unused -> openMain())
                .addOnFailureListener(error -> {
                    Toast.makeText(this, "Login saved, but sync failed: " + error.getMessage(), Toast.LENGTH_LONG).show();
                    openMain();
                });
    }

    private void openMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        MotionUtils.applyScreenTransition(this);
        finish();
    }

    @Override
    public void finish() {
        super.finish();
        MotionUtils.applyBackTransition(this);
    }
}
