package org.flexstudios.expenses;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        EditText usernameEditText = findViewById(R.id.usernameEditText);
        Button loginButton = findViewById(R.id.loginButton);

        loginButton.setOnClickListener(v -> {
            String username = usernameEditText.getText().toString().trim().toLowerCase();
            if (isValidUsername(username)) {
                Heart.userID = username;
                Intent intent = new Intent(MainActivity.this, TripSelectorActivity.class);
                startActivity(intent);
                finish();
            } else {
                Toast.makeText(this, "Invalid username. Use only alphanumeric, -, _, and spaces.", Toast.LENGTH_LONG).show();
            }
        });
    }

    private boolean isValidUsername(String username) {
        if (username.isEmpty()) return false;
        // Check if it matches alphanumeric, -, _, and spaces
        return username.matches("^[a-z0-9\\-_ ]+$");
    }
}