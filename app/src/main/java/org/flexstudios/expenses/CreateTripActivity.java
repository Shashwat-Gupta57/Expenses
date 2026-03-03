package org.flexstudios.expenses;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class CreateTripActivity extends AppCompatActivity {

    private String startDateStr = "";
    private String endDateStr = "";
    private LinearLayout participantsContainer;
    private List<EditText> participantEditTexts = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_trip);

        EditText tripNameEditText = findViewById(R.id.tripNameEditText);
        EditText tripDescEditText = findViewById(R.id.tripDescEditText);
        EditText startDateEditText = findViewById(R.id.startDateEditText);
        EditText endDateEditText = findViewById(R.id.endDateEditText);
        participantsContainer = findViewById(R.id.participantsContainer);
        Button btnAddMember = findViewById(R.id.btnAddMember);
        Button btnSaveTrip = findViewById(R.id.btnSaveTrip);

        // Add first member field by default
        addMemberField();

        startDateEditText.setOnClickListener(v -> showDatePicker(date -> {
            startDateStr = date;
            startDateEditText.setText(formatDateInWords(date));
        }));

        endDateEditText.setOnClickListener(v -> showDatePicker(date -> {
            endDateStr = date;
            endDateEditText.setText(formatDateInWords(date));
        }));

        btnAddMember.setOnClickListener(v -> addMemberField());

        btnSaveTrip.setOnClickListener(v -> {
            String name = tripNameEditText.getText().toString().trim();
            String desc = tripDescEditText.getText().toString().trim();

            if (!name.isEmpty()) {
                Trip newTrip = new Trip(name, desc, Heart.userID.toLowerCase());
                newTrip.startDate = startDateStr;
                newTrip.endDate = endDateStr;
                
                for (EditText et : participantEditTexts) {
                    String p = et.getText().toString().trim().toLowerCase();
                    if (!p.isEmpty() && !newTrip.participants.contains(p)) {
                        newTrip.participants.add(p);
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

    private void addMemberField() {
        TextInputLayout til = new TextInputLayout(this, null, com.google.android.material.R.attr.textInputOutlinedStyle);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, 0, 16);
        til.setLayoutParams(params);
        til.setHint("Member Username");

        TextInputEditText et = new TextInputEditText(til.getContext());
        et.setSingleLine(true);
        til.addView(et);
        
        participantsContainer.addView(til);
        participantEditTexts.add(et);
    }

    private void showDatePicker(OnDateSelectedListener listener) {
        final Calendar c = Calendar.getInstance();
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH);
        int day = c.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, y, m, d) -> {
                    String date = d + "/" + (m + 1) + "/" + y;
                    listener.onDateSelected(date);
                }, year, month, day);
        datePickerDialog.show();
    }

    public static String formatDateInWords(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return "";
        try {
            String[] parts = dateStr.split("/");
            int day = Integer.parseInt(parts[0]);
            int month = Integer.parseInt(parts[1]);
            
            String[] months = {"January", "February", "March", "April", "May", "June", 
                               "July", "August", "September", "October", "November", "December"};
            
            String suffix;
            if (day >= 11 && day <= 13) suffix = "th";
            else {
                switch (day % 10) {
                    case 1: suffix = "st"; break;
                    case 2: suffix = "nd"; break;
                    case 3: suffix = "rd"; break;
                    default: suffix = "th"; break;
                }
            }
            
            return day + suffix + " " + months[month - 1];
        } catch (Exception e) {
            return dateStr;
        }
    }

    interface OnDateSelectedListener {
        void onDateSelected(String date);
    }
}