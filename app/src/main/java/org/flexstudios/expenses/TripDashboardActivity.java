package org.flexstudios.expenses;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

public class TripDashboardActivity extends AppCompatActivity {

    private ExpenseAdapter expenseAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trip_dashboard);

        if (Heart.currentTrip == null) {
            finish();
            return;
        }

        setupHeader();
        setupExpensesList();

        ExtendedFloatingActionButton fabAddExpense = findViewById(R.id.fabAddExpense);
        fabAddExpense.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddExpenseActivity.class);
            startActivity(intent);
        });
    }

    private void setupHeader() {
        ConstraintLayout headerLayout = findViewById(R.id.headerLayout);
        TextView tvTripNameLarge = findViewById(R.id.tvTripNameLarge);
        TextView tvTripDates = findViewById(R.id.tvTripDates);
        TextView tvParticipantCount = findViewById(R.id.tvParticipantCount);
        TextView tvTripDescription = findViewById(R.id.tvTripDescription);
        TextView tvTripIconLarge = findViewById(R.id.tvTripIconLarge);

        tvTripNameLarge.setText(Heart.currentTrip.Name);
        tvTripDescription.setText(Heart.currentTrip.Description);
        
        String dateText = (Heart.currentTrip.startDate != null && !Heart.currentTrip.startDate.isEmpty()) 
                ? Heart.currentTrip.startDate + (Heart.currentTrip.endDate != null && !Heart.currentTrip.endDate.isEmpty() ? " - " + Heart.currentTrip.endDate : "")
                : "No dates set";
        tvTripDates.setText(dateText);

        int pCount = Heart.currentTrip.participants != null ? Heart.currentTrip.participants.size() : 0;
        tvParticipantCount.setText(pCount + (pCount == 1 ? " person" : " people"));

        tvTripIconLarge.setText(TripAdapter.getInitials(Heart.currentTrip.Name));
        headerLayout.setBackgroundColor(TripAdapter.getSoftColor(Heart.currentTrip.Name));
    }

    private void setupExpensesList() {
        RecyclerView rvExpenses = findViewById(R.id.rvExpenses);
        rvExpenses.setLayoutManager(new LinearLayoutManager(this));
        expenseAdapter = new ExpenseAdapter(Heart.currentTrip.expenses);
        rvExpenses.setAdapter(expenseAdapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (expenseAdapter != null) {
            expenseAdapter.notifyDataSetChanged();
        }
    }
}