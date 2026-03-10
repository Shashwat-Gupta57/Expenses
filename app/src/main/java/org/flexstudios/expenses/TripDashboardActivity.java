package org.flexstudios.expenses;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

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
    private TextView tvOverallBalance, tvTripDescription, tvParticipantCount, tvTripDates, tvTripInitialsHeader;
    private LinearLayout llIndividualBalances;
    private DatabaseReference expenseRef, tripDetailsRef;
    private ChildEventListener expenseSyncListener;
    private ValueEventListener tripDetailsSyncListener;
    private ImageView ivIconHeader;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trip_dashboard);
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        if (Heart.currentTrip == null) { finish(); return; }

        brain = new Brain();
        tvOverallBalance = findViewById(R.id.tvOverallBalance);
        llIndividualBalances = findViewById(R.id.llIndividualBalances);
        tvParticipantCount = findViewById(R.id.tvParticipantCount);
        tvTripDates = findViewById(R.id.tvTripDates);
        tvTripDescription = findViewById(R.id.tvTripDescription);
        ivIconHeader = findViewById(R.id.ivTripIconHeader);
        tvTripInitialsHeader = findViewById(R.id.tvTripInitialsHeader);

        setupExpensesList();
        setupRealtimeSync();

        findViewById(R.id.fabAddExpense).setOnClickListener(v -> startActivity(new Intent(this, AddExpenseActivity.class)));
        findViewById(R.id.btnEditTrip).setOnClickListener(v -> startActivity(new Intent(this, EditTripActivity.class)));
        
        findViewById(R.id.btnMoneyTransfer).setOnClickListener(v -> startActivity(new Intent(this, MoneyTransferActivity.class)));
        findViewById(R.id.btnSettleUp).setOnClickListener(v -> startActivity(new Intent(this, SettleUpActivity.class)));
        findViewById(R.id.btnCharts).setOnClickListener(v -> startActivity(new Intent(this, ChartsActivity.class)));
        findViewById(R.id.btnBalances).setOnClickListener(v -> startActivity(new Intent(this, BalancesActivity.class)));
    }

    private void setupRealtimeSync() {
        if (Heart.currentTrip.tripID == null) return;
        String tripID = Heart.currentTrip.tripID;
        
        expenseRef = FirebaseDatabase.getInstance(MainActivity.DB_URL).getReference("trips").child(tripID).child("expenses");
        expenseSyncListener = new ChildEventListener() {
            @Override public void onChildAdded(@NonNull DataSnapshot s, @Nullable String p) { handleExpenseChange(s); }
            @Override public void onChildChanged(@NonNull DataSnapshot s, @Nullable String p) { handleExpenseChange(s); }
            @Override public void onChildRemoved(@NonNull DataSnapshot snapshot) {
                String key = snapshot.getKey();
                if (key != null) {
                    long stamp = Long.parseLong(key);
                    Heart.currentTrip.expenses.removeIf(e -> e.expenseStamp == stamp);
                    Heart.saveTrips(TripDashboardActivity.this);
                    runOnUiThread(TripDashboardActivity.this::refreshUI);
                }
            }
            @Override public void onChildMoved(@NonNull DataSnapshot s, @Nullable String p) {} 
            @Override public void onCancelled(@NonNull DatabaseError e) {}
        };
        expenseRef.addChildEventListener(expenseSyncListener);

        tripDetailsRef = FirebaseDatabase.getInstance(MainActivity.DB_URL).getReference("trips").child(tripID);
        tripDetailsSyncListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String metadata = snapshot.child("metadata").getValue(String.class);
                EncodingManager.parseTripMetadata(Heart.currentTrip, metadata);

                Heart.currentTrip.startDate = snapshot.child("startDate").getValue(String.class);
                Heart.currentTrip.endDate = snapshot.child("endDate").getValue(String.class);

                Heart.currentTrip.participants.clear();
                DataSnapshot pSnap = snapshot.child("participants");
                for (DataSnapshot s : pSnap.getChildren()) Heart.currentTrip.participants.add(s.getKey());
                
                Heart.saveTrips(TripDashboardActivity.this);
                runOnUiThread(TripDashboardActivity.this::refreshUI);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        };
        tripDetailsRef.addValueEventListener(tripDetailsSyncListener);
    }

    private void handleExpenseChange(DataSnapshot snapshot) {
        String val = snapshot.getValue(String.class);
        if (val == null) return;
        Expense incoming = EncodingManager.deserializeExpense(val);
        if (incoming != null) {
            Heart.currentTrip.expenses.removeIf(e -> e.expenseStamp == incoming.expenseStamp);
            Heart.currentTrip.expenses.add(incoming);
            Heart.saveTrips(this);
            runOnUiThread(this::refreshUI);
        }
    }
    
    private void refreshUI() {
        if (expenseAdapter != null) {
            updateHeader();
            expenseAdapter.updateData(Heart.currentTrip.expenses);
        }
    }

    private void updateHeader() {
        ((TextView)findViewById(R.id.tvTripNameLarge)).setText(Heart.currentTrip.Name);
        tvTripDescription.setText(Heart.currentTrip.Description);
        updateDateAndMemberCount();
        
        if (Heart.currentTrip.icon == null || Heart.currentTrip.icon.equals("None")) {
            if (ivIconHeader != null) ivIconHeader.setVisibility(View.GONE);
            if (tvTripInitialsHeader != null) {
                tvTripInitialsHeader.setVisibility(View.VISIBLE);
                tvTripInitialsHeader.setText(TripAdapter.getInitials(Heart.currentTrip.Name));
            }
        } else {
            if (tvTripInitialsHeader != null) tvTripInitialsHeader.setVisibility(View.GONE);
            if (ivIconHeader != null) {
                ivIconHeader.setVisibility(View.VISIBLE);
                ivIconHeader.setImageResource(IconManager.getIconResId(Heart.currentTrip.icon));
            }
        }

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
        refreshUI();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (expenseRef != null && expenseSyncListener != null) expenseRef.removeEventListener(expenseSyncListener);
        if (tripDetailsRef != null && tripDetailsSyncListener != null) tripDetailsRef.removeEventListener(tripDetailsSyncListener);
    }
}