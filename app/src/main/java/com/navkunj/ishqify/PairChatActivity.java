package com.navkunj.ishqify;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

public class PairChatActivity extends AppCompatActivity {

    private EditText codeInput;
    private RadioGroup roleGroup;
    private static final String PRIVATE_CODE = "NAVANU";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pair_chat);

        codeInput = findViewById(R.id.etPairCode);
        roleGroup = findViewById(R.id.roleGroup);

        findViewById(R.id.btnPairChat).setOnClickListener(view -> pairChat());
    }

    private void pairChat() {
        String code = codeInput.getText().toString().trim().toUpperCase(Locale.US);

        if (TextUtils.isEmpty(code)) {
            codeInput.setError("Code enter karo");
            return;
        }
        if (!PRIVATE_CODE.equals(code)) {
            codeInput.setError("Wrong couple code");
            return;
        }
        String selectedRole = getSelectedRole();
        if (selectedRole == null) {
            Toast.makeText(this, "Choose Nav or Anu", Toast.LENGTH_SHORT).show();
            return;
        }

        String roomId = hashCodeForRoom(code);
        String deviceId = DeviceIdentity.getOrCreate(this);

        FirebaseDatabase.getInstance()
                .getReference("rooms")
                .child(roomId)
                .runTransaction(new Transaction.Handler() {
                    @NonNull
                    @Override
                    public Transaction.Result doTransaction(@NonNull MutableData currentData) {
                        MutableData members = currentData.child("members");
                        if (members.hasChild(deviceId)) {
                            members.child(deviceId).setValue(selectedRole);
                            return Transaction.success(currentData);
                        }
                        if (members.getChildrenCount() >= 2) {
                            return Transaction.abort();
                        }
                        for (MutableData child : members.getChildren()) {
                            String existingRole = child.getValue(String.class);
                            if (selectedRole.equals(existingRole)) {
                                return Transaction.abort();
                            }
                        }
                        currentData.child("members").child(deviceId).setValue(selectedRole);
                        return Transaction.success(currentData);
                    }

                    @Override
                    public void onComplete(DatabaseError error, boolean committed, DataSnapshot snapshot) {
                        if (error != null) {
                            Toast.makeText(PairChatActivity.this, "Pairing nahi hui. Dobara try karo.", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        if (!committed) {
                            Toast.makeText(PairChatActivity.this, "Is code se already two partners paired hain.", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        String displayName = snapshot.child("members").child(deviceId).getValue(String.class);
                        ChatSession.save(
                                PairChatActivity.this,
                                roomId,
                                displayName == null ? "Partner" : displayName
                        );
                        startActivity(new Intent(PairChatActivity.this, ChatActivity.class));
                        finish();
                    }
                });
    }

    private String getSelectedRole() {
        int selectedId = roleGroup.getCheckedRadioButtonId();
        if (selectedId == R.id.radioNav) {
            return "Nav";
        }
        if (selectedId == R.id.radioAnu) {
            return "Anu";
        }
        return null;
    }

    private String hashCodeForRoom(String code) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(("SOULSYNC:" + code).getBytes(StandardCharsets.UTF_8));
            StringBuilder roomId = new StringBuilder();
            for (byte value : bytes) {
                roomId.append(String.format(Locale.US, "%02x", value));
            }
            return roomId.toString();
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 unavailable", error);
        }
    }
}
