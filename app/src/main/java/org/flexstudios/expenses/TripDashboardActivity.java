package org.flexstudios.expenses;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.List;

public class TripDashboardActivity extends AppCompatActivity {

    private ExpenseAdapter expenseAdapter;
    private Brain brain;
    private TextView tvOverallBalance, tvTripDescription, tvParticipantCount, tvTripDates;
    private LinearLayout llIndividualBalances;
    private DatabaseReference expenseRef, tripDetailsRef;
    private ChildEventListener expenseSyncListener;
    private ValueEventListener tripDetailsSyncListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trip_dashboard);
// Inside onCreate, before setContentView
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        if (Heart.currentTrip == null) { finish(); return; }

        brain = new Brain();
        tvOverallBalance = findViewById(R.id.tvOverallBalance);
        llIndividualBalances = findViewById(R.id.llIndividualBalances);
        tvParticipantCount = findViewById(R.id.tvParticipantCount);
        tvTripDates = findViewById(R.id.tvTripDates);
        tvTripDescription = findViewById(R.id.tvTripDescription);

        updateHeader();
        setupExpensesList();
        setupRealtimeSync();

        findViewById(R.id.fabAddExpense).setOnClickListener(v -> startActivity(new Intent(this, AddExpenseActivity.class)));
        tvParticipantCount.setOnClickListener(v -> startActivity(new Intent(this, EditMembersActivity.class)));
        tvTripDates.setOnClickListener(v -> startActivity(new Intent(this, EditDatesActivity.class)));
        tvTripDescription.setOnClickListener(v -> startActivity(new Intent(this, EditDescriptionActivity.class)));
        
        findViewById(R.id.btnMoneyTransfer).setOnClickListener(v -> startActivity(new Intent(this, MoneyTransferActivity.class)));
        findViewById(R.id.btnSettleUp).setOnClickListener(v -> startActivity(new Intent(this, SettleUpActivity.class)));
        findViewById(R.id.btnCharts).setOnClickListener(v -> startActivity(new Intent(this, ChartsActivity.class)));
        findViewById(R.id.btnBalances).setOnClickListener(v -> startActivity(new Intent(this, BalancesActivity.class)));
    }

    private void setupRealtimeSync() {
        if (Heart.currentTrip.tripID == null) return;
        String tripID = Heart.currentTrip.tripID;
        
        // Listener for Expenses
        expenseRef = FirebaseDatabase.getInstance(MainActivity.DB_URL).getReference("trips").child(tripID).child("expenses");
        expenseSyncListener = new ChildEventListener() {
            @Override
            public void onChildAdded(@NonNull DataSnapshot snapshot, @Nullable String prev) {
                String val = snapshot.getValue(String.class);
                if (val == null) return;
                Expense incoming = EncodingManager.deserializeExpense(val);
                if (incoming != null) {
                    boolean exists = false;
                    for (Expense e : Heart.currentTrip.expenses) if (e.expenseStamp == incoming.expenseStamp) { exists = true; break; }
                    if (!exists) {
                        Heart.currentTrip.expenses.add(0, incoming);
                        Heart.saveTrips(TripDashboardActivity.this);
                        runOnUiThread(() -> { expenseAdapter.notifyItemInserted(0); updateBalanceSummary(); });
                    }
                }
            }
            @Override public void onChildChanged(@NonNull DataSnapshot s, @Nullable String p) {} @Override public void onChildRemoved(@NonNull DataSnapshot s) {} @Override public void onChildMoved(@NonNull DataSnapshot s, @Nullable String p) {} @Override public void onCancelled(@NonNull DatabaseError e) {}
        };
        expenseRef.addChildEventListener(expenseSyncListener);

        // Listener for Trip Details (Description, Dates, Members)
        tripDetailsRef = FirebaseDatabase.getInstance(MainActivity.DB_URL).getReference("trips").child(tripID);
        tripDetailsSyncListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String metadata = snapshot.child("metadata").getValue(String.class);
                if (metadata != null) {
                    String[] parts = metadata.split("\\|");
                    if (parts.length > 1) Heart.currentTrip.Description = parts[1];
                }

                Heart.currentTrip.startDate = snapshot.child("startDate").getValue(String.class);
                Heart.currentTrip.endDate = snapshot.child("endDate").getValue(String.class);

                Heart.currentTrip.participants.clear();
                DataSnapshot pSnap = snapshot.child("participants");
                if (pSnap.getValue() instanceof String) {
                    String pStr = pSnap.getValue(String.class);
                    if (pStr != null) {
                        for (String p : pStr.split(",")) Heart.currentTrip.participants.add(p);
                    }
                } else {
                    for (DataSnapshot s : pSnap.getChildren()) Heart.currentTrip.participants.add(s.getKey());
                }
                Heart.saveTrips(TripDashboardActivity.this);
                runOnUiThread(() -> { updateHeader(); expenseAdapter.notifyDataSetChanged(); });
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        };
        tripDetailsRef.addValueEventListener(tripDetailsSyncListener);
    }

    private void updateHeader() {
        ((TextView)findViewById(R.id.tvTripNameLarge)).setText(Heart.currentTrip.Name);
        tvTripDescription.setText(Heart.currentTrip.Description);
        updateDateAndMemberCount();
        ((TextView)findViewById(R.id.tvTripIconLarge)).setText(TripAdapter.getInitials(Heart.currentTrip.Name));
        findViewById(R.id.headerLayout).setBackgroundColor(TripAdapter.getSoftColor(Heart.currentTrip.Name));
        updateBalanceSummary();
    }

    private void updateDateAndMemberCount() {
        String start = CreateTripActivity.formatDateInWords(Heart.currentTrip.startDate);
        String end = CreateTripActivity.formatDateInWords(Heart.currentTrip.endDate);
        tvTripDates.setText((!start.isEmpty()) ? start + (!end.isEmpty() ? " - " + end : "") : "No dates set");
        int pCount = Heart.currentTrip.participants.size();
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
            tv.setText(entry.amount > 0 ? String.format("%s owes you ₹%.2f", entry.otherUser, entry.amount) 
                    : String.format("You owe %s ₹%.2f", entry.otherUser, Math.abs(entry.amount)));
            tv.setTextColor(entry.amount > 0 ? Color.parseColor("#2E7D32") : Color.parseColor("#C62828"));
            tv.setTextSize(14);
            llIndividualBalances.addView(tv);
        }
        tvOverallBalance.setText(totalBalance == 0 ? "You are all settled up" 
                : String.format(totalBalance > 0 ? "You are owed ₹%.2f overall" : "You owe ₹%.2f overall", Math.abs(totalBalance)));
        tvOverallBalance.setTextColor(totalBalance == 0 ? Color.GRAY : (totalBalance > 0 ? Color.parseColor("#2E7D32") : Color.parseColor("#C62828")));
    }

    private void setupExpensesList() {
        RecyclerView rv = findViewById(R.id.rvExpenses);
        rv.setLayoutManager(new LinearLayoutManager(this));
        expenseAdapter = new ExpenseAdapter(Heart.currentTrip.expenses);
        rv.setAdapter(expenseAdapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (expenseAdapter != null) expenseAdapter.notifyDataSetChanged();
        updateHeader();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (expenseRef != null && expenseSyncListener != null) expenseRef.removeEventListener(expenseSyncListener);
        if (tripDetailsRef != null && tripDetailsSyncListener != null) tripDetailsRef.removeEventListener(tripDetailsSyncListener);
    }
}