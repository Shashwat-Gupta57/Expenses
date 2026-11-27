package org.flexstudios.expenses;

import android.content.Context;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Brain {
    HashMap<String, Double> BalanceSheet = new HashMap<>();
    List<Expense> expenseList = new ArrayList<>();
    private final Trip trip;

    public Brain() {
        this(Heart.currentTrip);
    }

    public Brain(Trip trip) {
        this.trip = trip;
        if (trip != null && trip.expenses != null) this.expenseList = trip.expenses;
    }

    public void addExpense(Context context, Expense expense) {
        expenseList.add(0, expense);
        Heart.saveTrips(context);
        calculate();
        pushExpenseToCloud(expense);
    }

    /** Replaces the expense with the same stamp. Looked up by stamp because sync can reorder the list. */
    public void updateExpense(Context context, Expense expense) {
        for (int i = 0; i < expenseList.size(); i++) {
            if (expenseList.get(i).expenseStamp == expense.expenseStamp) {
                expenseList.set(i, expense);
                Heart.saveTrips(context);
                calculate();
                pushExpenseToCloud(expense);
                return;
            }
        }
    }

    public void removeExpense(Context context, long expenseStamp) {
        if (!expenseList.removeIf(e -> e.expenseStamp == expenseStamp)) return;
        Heart.saveTrips(context);
        calculate();
        if (trip != null && trip.tripID != null) {
            FirebaseDatabase.getInstance(MainActivity.DB_URL).getReference("trips")
                    .child(trip.tripID).child("expenses").child(String.valueOf(expenseStamp))
                    .removeValue();
        }
    }

    private void pushExpenseToCloud(Expense expense) {
        if (trip == null || trip.tripID == null) return;
        DatabaseReference ref = FirebaseDatabase.getInstance(MainActivity.DB_URL).getReference("trips")
                .child(trip.tripID).child("expenses").child(String.valueOf(expense.expenseStamp));
        ref.setValue(EncodingManager.serializeExpense(expense));
    }

    public void calculate() {
        BalanceSheet.clear();
        for (Expense expense : expenseList) {
            String payer = expense.payer;
            for (Map.Entry<String, Double> entry : expense.getParticipants().entrySet()) {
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
                    BalanceSheet.put(key1, BalanceSheet.getOrDefault(key1, 0.0) + amount);
                }
            }
        }
    }

    public List<BalanceEntry> getPOVBalances(String userId) {
        List<BalanceEntry> povList = new ArrayList<>();
        for (Map.Entry<String, Double> entry : BalanceSheet.entrySet()) {
            String[] parts = entry.getKey().split("%-%");
            if (parts.length < 2) continue;
            String participant = parts[0];
            String payer = parts[1];
            double amount = entry.getValue();

            if (participant.equals(userId)) {
                povList.add(new BalanceEntry(payer, -amount));
            } else if (payer.equals(userId)) {
                povList.add(new BalanceEntry(participant, amount));
            }
        }
        Collections.sort(povList, (e1, e2) -> Double.compare(Math.abs(e2.amount), Math.abs(e1.amount)));
        return povList;
    }

    /** Net position of one person across the trip: positive = gets money back. */
    public double netFor(String userId) {
        double total = 0;
        for (BalanceEntry e : getPOVBalances(userId)) total += e.amount;
        return total;
    }

    /** Net position of every person: positive = gets money back. */
    public Map<String, Double> netBalances() {
        Map<String, Double> net = new HashMap<>();
        for (Expense e : expenseList) {
            for (Map.Entry<String, Double> p : e.getParticipants().entrySet()) {
                if (p.getKey().equals(e.payer)) continue;
                net.merge(e.payer, p.getValue(), Double::sum);
                net.merge(p.getKey(), -p.getValue(), Double::sum);
            }
        }
        return net;
    }

    /** Total real spending (transfers and settlements excluded). */
    public double totalSpend() {
        double t = 0;
        for (Expense e : expenseList) if (!e.isTransfer()) t += e.amount;
        return t;
    }

    /** What this person consumed across real expenses. */
    public double shareOf(String userId) {
        double t = 0;
        for (Expense e : expenseList) if (!e.isTransfer()) t += e.shareOf(userId);
        return t;
    }

    /**
     * Fewest-payments plan to settle everyone: repeatedly match the biggest debtor with the
     * biggest creditor. At most n-1 payments, and each person ends at zero.
     */
    public static List<Transfer> simplify(Map<String, Double> net) {
        Map<String, Double> left = new HashMap<>();
        for (Map.Entry<String, Double> e : net.entrySet()) {
            if (Math.abs(e.getValue()) >= 0.01) left.put(e.getKey(), e.getValue());
        }
        List<Transfer> out = new ArrayList<>();
        while (true) {
            String debtor = null, creditor = null;
            for (Map.Entry<String, Double> e : left.entrySet()) {
                if (debtor == null || e.getValue() < left.get(debtor)) debtor = e.getKey();
                if (creditor == null || e.getValue() > left.get(creditor)) creditor = e.getKey();
            }
            if (debtor == null || left.get(debtor) > -0.01 || left.get(creditor) < 0.01) break;
            double amt = Math.min(-left.get(debtor), left.get(creditor));
            out.add(new Transfer(debtor, creditor, amt));
            left.put(debtor, left.get(debtor) + amt);
            left.put(creditor, left.get(creditor) - amt);
            if (Math.abs(left.get(debtor)) < 0.01) left.remove(debtor);
            if (Math.abs(left.get(creditor)) < 0.01) left.remove(creditor);
        }
        return out;
    }

    public static class Transfer {
        public final String from, to;
        public final double amount;
        public Transfer(String from, String to, double amount) { this.from = from; this.to = to; this.amount = amount; }
    }

    public static class BalanceEntry {
        public String otherUser;
        public double amount;

        public BalanceEntry(String otherUser, double amount) {
            this.otherUser = otherUser;
            this.amount = amount;
        }
    }
}
