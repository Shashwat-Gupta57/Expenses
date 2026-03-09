package org.flexstudios.expenses;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SettleUpActivity extends AppCompatActivity {

    private Brain brain;
    private List<Brain.BalanceEntry> debts = new ArrayList<>();
    private UserAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settle_up);
// Inside onCreate, before setContentView
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        if (Heart.currentTrip == null) {
            finish();
            return;
        }

        brain = new Brain();
        RecyclerView rvDebts = findViewById(R.id.rvDebts);
        TextView tvEmpty = findViewById(R.id.tvEmpty);

        loadDebts();

        if (debts.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            rvDebts.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            rvDebts.setVisibility(View.VISIBLE);
            
            List<String> userNames = new ArrayList<>();
            Map<String, Double> balancesMap = new HashMap<>();
            for (Brain.BalanceEntry entry : debts) {
                userNames.add(entry.otherUser);
                balancesMap.put(entry.otherUser, entry.amount);
            }

            adapter = new UserAdapter(userNames, null, false, new UserAdapter.OnUserClickListener() {
                @Override
                public void onUserClick(String username) {
                    showSettleConfirmation(username, balancesMap.get(username));
                }

                @Override
                public void onSelectionChanged(List<String> selectedUsers) {}
            });
            adapter.setBalances(balancesMap);
            rvDebts.setLayoutManager(new LinearLayoutManager(this));
            rvUsersToSettle(rvDebts);
        }
    }

    private void rvUsersToSettle(RecyclerView rv) {
        rv.setAdapter(adapter);
    }

    private void loadDebts() {
        brain.calculate();
        List<Brain.BalanceEntry> allPov = brain.getPOVBalances(Heart.userID);
        debts.clear();
        for (Brain.BalanceEntry entry : allPov) {
            if (entry.amount < 0) {
                debts.add(entry);
            }
        }
    }

    private void showSettleConfirmation(String person, double amount) {
        final double absAmount = Math.abs(amount);
        new AlertDialog.Builder(this)
                .setTitle("Confirm Settlement")
                .setMessage(String.format("You are settling ₹%.2f with %s. This will virtually transfer the money. Continue?", absAmount, person))
                .setPositiveButton("Yes, Settle", (dialog, which) -> {
                    performSettle(person, absAmount);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void performSettle(String recipient, double amount) {
        Expense settlement = new Expense(
                System.currentTimeMillis(),
                "Settled with " + recipient,
                "Settle Up Payment",
                Heart.userID,
                amount
        );
        settlement.addParticipant(recipient, amount);

        brain.addExpense(this, settlement);
        Toast.makeText(this, "Balance settled with " + recipient, Toast.LENGTH_SHORT).show();
        finish();
    }
}