package org.flexstudios.expenses;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;

public class EditDatesActivity extends AppCompatActivity {

    private String startDate = "";
    private String endDate = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_dates);

        if (Heart.currentTrip == null) {
            finish();
            return;
        }

        EditText etStartDate = findViewById(R.id.etStartDate);
        EditText etEndDate = findViewById(R.id.etEndDate);
        Button btnSave = findViewById(R.id.btnSaveDates);

        startDate = Heart.currentTrip.startDate;
        endDate = Heart.currentTrip.endDate;

        etStartDate.setText(CreateTripActivity.formatDateInWords(startDate));
        etEndDate.setText(CreateTripActivity.formatDateInWords(endDate));

        etStartDate.setOnClickListener(v -> showDatePicker(date -> {
            startDate = date;
            etStartDate.setText(CreateTripActivity.formatDateInWords(date));
        }));

        etEndDate.setOnClickListener(v -> showDatePicker(date -> {
            endDate = date;
            etEndDate.setText(CreateTripActivity.formatDateInWords(date));
        }));

        btnSave.setOnClickListener(v -> {
            Heart.currentTrip.startDate = startDate;
            Heart.currentTrip.endDate = endDate;
            Heart.saveTrips(this);
            Toast.makeText(this, "Dates updated!", Toast.LENGTH_SHORT).show();
            finish();
        });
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

    interface OnDateSelectedListener {
        void onDateSelected(String date);
    }
}