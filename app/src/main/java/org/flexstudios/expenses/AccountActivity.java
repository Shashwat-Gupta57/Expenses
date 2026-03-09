package org.flexstudios.expenses;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;

public class AccountActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_account);
        // Inside onCreate, before setContentView
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);

        TextView tvIcon = findViewById(R.id.tvProfileIcon);
        TextView tvName = findViewById(R.id.tvProfileName);
        TextView tvID = findViewById(R.id.tvProfileID);
        TextView tvEmail = findViewById(R.id.tvProfileEmail);
        Button btnSignOut = findViewById(R.id.btnSignOut);

        tvName.setText(Heart.userDisplayName);
        tvID.setText("@" + Heart.userID);
        tvEmail.setText(Heart.userEmail);

        String initials = TripAdapter.getInitials(Heart.userDisplayName != null ? Heart.userDisplayName : Heart.userID);
        tvIcon.setText(initials);
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL);
        shape.setColor(TripAdapter.getSoftColor(Heart.userID));
        tvIcon.setBackground(shape);

        btnSignOut.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestIdToken(getString(R.string.default_web_client_id))
                    .requestEmail()
                    .build();
            GoogleSignInClient client = GoogleSignIn.getClient(this, gso);
            client.signOut().addOnCompleteListener(task -> {
                Heart.clearUserInfo(this);
                Intent intent = new Intent(AccountActivity.this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            });
        });

        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setSelectedItemId(R.id.nav_account);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_trips) {
                startActivity(new Intent(this, TripSelectorActivity.class));
                finish();
                return true;
            }
            return id == R.id.nav_account;
        });
    }
}