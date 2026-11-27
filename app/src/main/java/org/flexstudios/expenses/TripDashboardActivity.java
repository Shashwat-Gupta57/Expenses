package org.flexstudios.expenses;

import android.content.Intent;
import androidx.core.graphics.ColorUtils;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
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
    private TextView tvOverallBalance, tvTripDescription, tvParticipantCount, tvTripDates, tvTripInitialsHeader, tvSpendSummary, tvEmpty;
    private LinearLayout llIndividualBalances;
    private DatabaseReference expenseRef, tripDetailsRef;
    private ChildEventListener expenseSyncListener;
    private ValueEventListener tripDetailsSyncListener;
    private ImageView ivIconHeader;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trip_dashboard);
        if (Heart.currentTrip == null) { finish(); return; }

        brain = new Brain();
        tvOverallBalance = findViewById(R.id.tvOverallBalance);
        llIndividualBalances = findViewById(R.id.llIndividualBalances);
        tvParticipantCount = findViewById(R.id.tvParticipantCount);
        tvTripDates = findViewById(R.id.tvTripDates);
        tvTripDescription = findViewById(R.id.tvTripDescription);
        ivIconHeader = findViewById(R.id.ivTripIconHeader);
        tvTripInitialsHeader = findViewById(R.id.tvTripInitialsHeader);
        tvSpendSummary = findViewById(R.id.tvSpendSummary);
        tvEmpty = findViewById(R.id.tvEmptyExpenses);

        setupExpensesList();
        setupRealtimeSync();

        findViewById(R.id.fabAddExpense).setOnClickListener(v -> startActivity(new Intent(this, AddExpenseActivity.class)));
        findViewById(R.id.btnEditTrip).setOnClickListener(v -> startActivity(new Intent(this, EditTripActivity.class)));
        
        findViewById(R.id.btnMoneyTransfer).setOnClickListener(v -> startActivity(new Intent(this, MoneyTransferActivity.class)));
        findViewById(R.id.btnSettleUp).setOnClickListener(v -> startActivity(new Intent(this, SettleUpActivity.class)));
        findViewById(R.id.btnCharts).setOnClickListener(v -> startActivity(new Intent(this, ChartsActivity.class)));
        findViewById(R.id.btnBalances).setOnClickListener(v -> startActivity(new Intent(this, BalancesActivity.class)));
        findViewById(R.id.btnShare).setOnClickListener(v -> shareSummary());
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
            tvEmpty.setVisibility(Heart.currentTrip.expenses.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private void updateHeader() {
        ((TextView)findViewById(R.id.tvTripNameLarge)).setText(Heart.currentTrip.Name);
        tvTripDescription.setText(Heart.currentTrip.Description);
        tvTripDescription.setVisibility(Heart.currentTrip.Description == null || Heart.currentTrip.Description.isEmpty() ? View.GONE : View.VISIBLE);
        updateDateAndMemberCount();
        
        if (Heart.currentTrip.icon == null || Heart.currentTrip.icon.equals("None") || Heart.currentTrip.icon.equals("Default")) {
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

        // Low-alpha wash of the trip colour keeps theme text readable in light and dark mode.
        findViewById(R.id.headerLayout).setBackgroundColor(ColorUtils.setAlphaComponent(TripAdapter.getSoftColor(Heart.currentTrip.Name), 0x40));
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
            tv.setText(entry.amount > 0 ? entry.otherUser + " owes you " + TripAdapter.money(entry.amount)
                    : "You owe " + entry.otherUser + " " + TripAdapter.money(Math.abs(entry.amount)));
            tv.setTextColor(TripAdapter.balanceColor(this, entry.amount));
            tv.setTextSize(14);
            tv.setPadding(0, 4, 0, 4);
            llIndividualBalances.addView(tv);
        }
        tvOverallBalance.setText(Math.abs(totalBalance) < 0.01 ? "You're all settled up"
                : (totalBalance > 0 ? "You are owed " : "You owe ") + TripAdapter.money(Math.abs(totalBalance)));
        tvOverallBalance.setTextColor(TripAdapter.balanceColor(this, totalBalance));
        tvSpendSummary.setText("Trip total " + TripAdapter.money(brain.totalSpend())
                + " · Your share " + TripAdapter.money(brain.shareOf(Heart.userID)));
    }

    private void shareSummary() {
        brain.calculate();
        StringBuilder sb = new StringBuilder(Heart.currentTrip.Name).append("\n")
                .append("Total spent: ").append(TripAdapter.money(brain.totalSpend())).append("\n\n");
        List<Brain.Transfer> plan = Brain.simplify(brain.netBalances());
        if (plan.isEmpty()) sb.append("Everyone is settled up 🎉");
        else {
            sb.append("To settle up:\n");
            for (Brain.Transfer t : plan) sb.append("• ").append(t.from).append(" pays ").append(t.to)
                    .append(" ").append(TripAdapter.money(t.amount)).append("\n");
        }
        Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, sb.toString().trim());
        startActivity(Intent.createChooser(send, "Share trip summary"));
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