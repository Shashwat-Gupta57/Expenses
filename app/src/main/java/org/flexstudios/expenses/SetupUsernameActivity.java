package org.flexstudios.expenses;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class SetupUsernameActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup_username);
// Inside onCreate, before setContentView
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        EditText etUsername = findViewById(R.id.etUsername);
        Button btnFinish = findViewById(R.id.btnFinishSetup);

        btnFinish.setOnClickListener(v -> {
            String username = etUsername.getText().toString().trim().toLowerCase();
            if (isValidUsername(username)) {
                checkUsernameAvailabilityAndSave(username);
            } else {
                Toast.makeText(this, "Invalid username. Use only alphanumeric, -, _, and spaces.", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void checkUsernameAvailabilityAndSave(String username) {
        DatabaseReference mappingRef = FirebaseDatabase.getInstance(MainActivity.DB_URL)
                .getReference("user_mapping").child(username);
        
        // Force fresh check from server to avoid local cache issues
        mappingRef.get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                DataSnapshot snapshot = task.getResult();
                boolean isTaken = false;
                
                if (snapshot.exists()) {
                    // It's only taken if it's already registered to someone else.
                    // If it has no 'registered' flag or registered is false, it's claimable.
                    Boolean registered = snapshot.child("registered").getValue(Boolean.class);
                    String existingEmail = snapshot.child("email").getValue(String.class);
                    String myEmail = Heart.userEmail.replace(".", ",");

                    if (registered != null && registered && !myEmail.equals(existingEmail)) {
                        isTaken = true;
                    }
                }

                if (isTaken) {
                    Toast.makeText(this, "Username already taken", Toast.LENGTH_SHORT).show();
                } else {
                    saveUserToFirebase(username);
                }
            } else {
                String error = task.getException() != null ? task.getException().getMessage() : "Permission Denied";
                Toast.makeText(this, "Firebase Error: " + error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void saveUserToFirebase(String username) {
        Heart.userID = username;
        String emailEncoded = Heart.userEmail.replace(".", ",");
        DatabaseReference db = FirebaseDatabase.getInstance(MainActivity.DB_URL).getReference();
        
        Map<String, Object> updates = new HashMap<>();
        // Updated structure: user_mapping/@username/@email
        updates.put("user_mapping/" + username + "/email", emailEncoded);
        updates.put("user_mapping/" + username + "/registered", true);
        updates.put("user_mapping/" + username + "/displayName", Heart.userDisplayName);
        
        updates.put("users/" + username + "/info/email", Heart.userEmail);
        updates.put("users/" + username + "/info/displayName", Heart.userDisplayName);

        db.updateChildren(updates).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Heart.saveUserInfo(this);
                Intent intent = new Intent(SetupUsernameActivity.this, TripSelectorActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            } else {
                Toast.makeText(this, "Failed to save: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private boolean isValidUsername(String username) {
        return !username.isEmpty() && username.matches("^[a-z0-9\\-_ ]+$");
    }
}