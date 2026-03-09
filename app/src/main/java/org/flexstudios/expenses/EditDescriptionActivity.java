package org.flexstudios.expenses;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

public class EditDescriptionActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_description);
        // Inside onCreate, before setContentView
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);

        if (Heart.currentTrip == null) {
            finish();
            return;
        }

        EditText etDescription = findViewById(R.id.etDescription);
        Button btnSave = findViewById(R.id.btnSaveDescription);

        etDescription.setText(Heart.currentTrip.Description);

        btnSave.setOnClickListener(v -> {
            Heart.currentTrip.Description = etDescription.getText().toString().trim();
            Heart.saveTrips(this);
            Toast.makeText(this, "Description updated!", Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}