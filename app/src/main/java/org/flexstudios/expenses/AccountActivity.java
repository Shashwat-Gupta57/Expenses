package org.flexstudios.expenses;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.button.MaterialButtonToggleGroup;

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
        tvIcon.setBackground(TripAdapter.circle(TripAdapter.getSoftColor(Heart.userID)));

        ((TextView) findViewById(R.id.tvVersion)).setText("Version " + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")");
        findViewById(R.id.btnCheckUpdates).setOnClickListener(v -> UpdateChecker.check(this, true));

        MaterialButtonToggleGroup themeGroup = findViewById(R.id.toggleTheme);
        int mode = AppCompatDelegate.getDefaultNightMode();
        themeGroup.check(mode == AppCompatDelegate.MODE_NIGHT_NO ? R.id.btnThemeLight
                : mode == AppCompatDelegate.MODE_NIGHT_YES ? R.id.btnThemeDark : R.id.btnThemeSystem);
        themeGroup.addOnButtonCheckedListener((g, id, checked) -> {
            if (!checked) return;
            int m = id == R.id.btnThemeLight ? AppCompatDelegate.MODE_NIGHT_NO
                    : id == R.id.btnThemeDark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
            getSharedPreferences("UserPrefs", MODE_PRIVATE).edit().putInt(ExpensesApp.PREF_THEME, m).apply();
            AppCompatDelegate.setDefaultNightMode(m);
        });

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
                finish(); // trip list is already underneath; starting a new one stacked duplicates
                overridePendingTransition(0, 0);
                return false;
            }
            return id == R.id.nav_account;
        });
    }
}