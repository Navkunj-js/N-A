package com.navkunj.ishqify;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

public class IdentityActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_identity);

        LinearLayout anuChoice = findViewById(R.id.choiceAnu);
        LinearLayout navChoice = findViewById(R.id.choiceNav);

        anuChoice.setOnClickListener(view -> chooseUser(AppIdentity.ANU));
        navChoice.setOnClickListener(view -> chooseUser(AppIdentity.NAV));
    }

    private void chooseUser(String user) {
        AppIdentity.saveUser(this, user);
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
