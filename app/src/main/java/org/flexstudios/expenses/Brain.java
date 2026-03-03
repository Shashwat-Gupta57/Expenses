package org.flexstudios.expenses;

import android.content.Context;
import android.util.Log;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Brain {
    HashMap<String, Double> BalanceSheet = new HashMap<>();
    ArrayList<Expense> expenseList = new ArrayList<>();

    public Brain() {
        if (Heart.currentTrip != null) {
            this.expenseList = (ArrayList<Expense>) Heart.currentTrip.expenses;
        }
    }

    public void addExpense(Context context, Expense expense) {
        if (expenseList != null) {
            expenseList.add(0, expense);
            Heart.saveTrips(context);
            calculate();
            display();
        }
    }

    public void calculate() {
        BalanceSheet.clear();
        if (expenseList == null) return;

        for (Expense expense : expenseList) {
            String payer = expense.payer;
            for (Map.Entry<String, Double> entry : expense.participants.entrySet()) {
                String participant = entry.getKey();
                double amount = entry.getValue();

                if (participant.equals(payer)) continue;

                String key1 = participant + "%-%" + payer;
                String key2 = payer + "%-%" + participant;

                if (BalanceSheet.containsKey(key2)) {
                    double existingReverseDebt = BalanceSheet.get(key2);
                    if (existingReverseDebt > amount) {
                        BalanceSheet.put(key2, existingReverseDebt - amount);
                    } else if (existingReverseDebt < amount) {
                        BalanceSheet.remove(key2);
                        BalanceSheet.put(key1, amount - existingReverseDebt);
                    } else {
                        BalanceSheet.remove(key2);
                    }
                } else {
                    double currentDebt = BalanceSheet.getOrDefault(key1, 0.0);
                    BalanceSheet.put(key1, currentDebt + amount);
                }
            }
        }
    }

    public List<BalanceEntry> getPOVBalances(String userId) {
        List<BalanceEntry> povList = new ArrayList<>();
        for (Map.Entry<String, Double> entry : BalanceSheet.entrySet()) {
            String[] parts = entry.getKey().split("%-%");
            String participant = parts[0];
            String payer = parts[1];
            double amount = entry.getValue();

            if (participant.equals(userId)) {
                // User owes someone
                povList.add(new BalanceEntry(payer, -amount));
            } else if (payer.equals(userId)) {
                // Someone owes user
                povList.add(new BalanceEntry(participant, amount));
            }
        }
        
        // Sort by absolute amount descending
        Collections.sort(povList, (e1, e2) -> Double.compare(Math.abs(e2.amount), Math.abs(e1.amount)));
        
        return povList;
    }

    public static class BalanceEntry {
        public String otherUser;
        public double amount; // Positive if they owe user, negative if user owes them

        public BalanceEntry(String otherUser, double amount) {
            this.otherUser = otherUser;
            this.amount = amount;
        }
    }

    public void display() {
        Log.d("BrainLog", "--- Current Balance Sheet ---");
        for (Map.Entry<String, Double> entry : BalanceSheet.entrySet()) {
            Log.d("BrainLog", "Key: " + entry.getKey() + " | Value: ₹" + String.format("%.2f", entry.getValue()));
        }
    }
}