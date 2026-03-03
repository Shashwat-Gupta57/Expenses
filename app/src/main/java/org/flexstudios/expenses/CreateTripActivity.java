package org.flexstudios.expenses;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;

public class CreateTripActivity extends AppCompatActivity {

    private String startDate = "";
    private String endDate = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_trip);

        EditText tripNameEditText = findViewById(R.id.tripNameEditText);
        EditText tripDescEditText = findViewById(R.id.tripDescEditText);
        EditText startDateEditText = findViewById(R.id.startDateEditText);
        EditText endDateEditText = findViewById(R.id.endDateEditText);
        EditText participantsEditText = findViewById(R.id.participantsEditText);
        Button btnSaveTrip = findViewById(R.id.btnSaveTrip);

        startDateEditText.setOnClickListener(v -> showDatePicker(date -> {
            startDate = date;
            startDateEditText.setText(date);
        }));

        endDateEditText.setOnClickListener(v -> showDatePicker(date -> {
            endDate = date;
            endDateEditText.setText(date);
        }));

        btnSaveTrip.setOnClickListener(v -> {
            String name = tripNameEditText.getText().toString().trim();
            String desc = tripDescEditText.getText().toString().trim();
            String participantsStr = participantsEditText.getText().toString().trim();

            if (!name.isEmpty()) {
                Trip newTrip = new Trip(name, desc, Heart.userID);
                newTrip.startDate = startDate;
                newTrip.endDate = endDate;
                
                if (!participantsStr.isEmpty()) {
                    String[] parts = participantsStr.split(",");
                    for (String p : parts) {
                        String trimmed = p.trim();
                        if (!trimmed.isEmpty() && !newTrip.participants.contains(trimmed)) {
                            newTrip.participants.add(trimmed);
                        }
                    }
                }

                Heart.trips.add(newTrip);
                Heart.saveTrips(this);
                Toast.makeText(this, "Trip created!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Please enter a trip name", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showDatePicker(OnDateSelectedListener listener) {
        final Calendar c = Calendar.getInstance();
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH);
        int day = c.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, year1, monthOfYear, dayOfMonth) -> {
                    String date = dayOfMonth + "/" + (monthOfYear + 1) + "/" + year1;
                    listener.onDateSelected(date);
                }, year, month, day);
        datePickerDialog.show();
    }

    interface OnDateSelectedListener {
        void onDateSelected(String date);
    }
}