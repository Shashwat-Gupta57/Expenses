package org.flexstudios.expenses;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import java.util.List;

public class TripDashboardActivity extends AppCompatActivity {

    private ExpenseAdapter expenseAdapter;
    private Brain brain;
    private TextView tvOverallBalance;
    private LinearLayout llIndividualBalances;
    private TextView tvParticipantCount;
    private TextView tvTripDates;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trip_dashboard);

        if (Heart.currentTrip == null) {
            finish();
            return;
        }

        brain = new Brain();
        tvOverallBalance = findViewById(R.id.tvOverallBalance);
        llIndividualBalances = findViewById(R.id.llIndividualBalances);
        tvParticipantCount = findViewById(R.id.tvParticipantCount);
        tvTripDates = findViewById(R.id.tvTripDates);

        setupHeader();
        setupExpensesList();

        ExtendedFloatingActionButton fabAddExpense = findViewById(R.id.fabAddExpense);
        fabAddExpense.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddExpenseActivity.class);
            startActivity(intent);
        });

        tvParticipantCount.setOnClickListener(v -> {
            Intent intent = new Intent(this, EditMembersActivity.class);
            startActivity(intent);
        });

        tvTripDates.setOnClickListener(v -> {
            Intent intent = new Intent(this, EditDatesActivity.class);
            startActivity(intent);
        });

        Button btnMoneyTransfer = findViewById(R.id.btnMoneyTransfer);
        btnMoneyTransfer.setOnClickListener(v -> {
            Intent intent = new Intent(this, MoneyTransferActivity.class);
            startActivity(intent);
        });
        
        Button btnSettleUp = findViewById(R.id.btnSettleUp);
        btnSettleUp.setOnClickListener(v -> {
            Intent intent = new Intent(this, SettleUpActivity.class);
            startActivity(intent);
        });

        Button btnCharts = findViewById(R.id.btnCharts);
        btnCharts.setOnClickListener(v -> {
            Intent intent = new Intent(this, ChartsActivity.class);
            startActivity(intent);
        });

        Button btnBalances = findViewById(R.id.btnBalances);
        btnBalances.setOnClickListener(v -> {
            Intent intent = new Intent(this, BalancesActivity.class);
            startActivity(intent);
        });
    }

    private void setupHeader() {
        ConstraintLayout headerLayout = findViewById(R.id.headerLayout);
        TextView tvTripNameLarge = findViewById(R.id.tvTripNameLarge);
        TextView tvTripDescription = findViewById(R.id.tvTripDescription);
        TextView tvTripIconLarge = findViewById(R.id.tvTripIconLarge);

        tvTripNameLarge.setText(Heart.currentTrip.Name);
        tvTripDescription.setText(Heart.currentTrip.Description);
        
        updateDateAndMemberCount();

        tvTripIconLarge.setText(TripAdapter.getInitials(Heart.currentTrip.Name));
        headerLayout.setBackgroundColor(TripAdapter.getSoftColor(Heart.currentTrip.Name));
        
        updateBalanceSummary();
    }

    private void updateDateAndMemberCount() {
        String start = CreateTripActivity.formatDateInWords(Heart.currentTrip.startDate);
        String end = CreateTripActivity.formatDateInWords(Heart.currentTrip.endDate);
        
        String dateText = (!start.isEmpty()) 
                ? start + (!end.isEmpty() ? " - " + end : "")
                : "No dates set";
        tvTripDates.setText(dateText);

        int pCount = Heart.currentTrip.participants != null ? Heart.currentTrip.participants.size() : 0;
        tvParticipantCount.setText(pCount + (pCount == 1 ? " person" : " people"));
    }

    private void updateBalanceSummary() {
        brain.calculate();
        List<Brain.BalanceEntry> povBalances = brain.getPOVBalances(Heart.userID);
        
        double totalBalance = 0;
        llIndividualBalances.removeAllViews();

        for (Brain.BalanceEntry entry : povBalances) {
            totalBalance += entry.amount;
            
            TextView tv = new TextView(this);
            String text;
            int color;
            if (entry.amount > 0) {
                text = String.format("%s owes you ₹%.2f", entry.otherUser, entry.amount);
                color = Color.parseColor("#2E7D32"); // Green
            } else {
                text = String.format("You owe %s ₹%.2f", entry.otherUser, Math.abs(entry.amount));
                color = Color.parseColor("#C62828"); // Red
            }
            tv.setText(text);
            tv.setTextColor(color);
            tv.setTextSize(14);
            llIndividualBalances.addView(tv);
        }

        if (totalBalance > 0) {
            tvOverallBalance.setText(String.format("You are owed ₹%.2f overall", totalBalance));
            tvOverallBalance.setTextColor(Color.parseColor("#2E7D32"));
        } else if (totalBalance < 0) {
            tvOverallBalance.setText(String.format("You owe ₹%.2f overall", Math.abs(totalBalance)));
            tvOverallBalance.setTextColor(Color.parseColor("#C62828"));
        } else {
            tvOverallBalance.setText("You are all settled up");
            tvOverallBalance.setTextColor(Color.GRAY);
        }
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
        updateDateAndMemberCount();
        updateBalanceSummary();
    }
}