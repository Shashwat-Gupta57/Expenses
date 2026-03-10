package org.flexstudios.expenses;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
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
            pushExpenseToCloud(expense);
            sendNotificationForExpense(expense, "New Expense Added");
        }
    }

    public void updateExpense(Context context, int index, Expense expense) {
        if (expenseList != null && index >= 0 && index < expenseList.size()) {
            expenseList.set(index, expense);
            Heart.saveTrips(context);
            calculate();
            pushExpenseToCloud(expense);
            sendNotificationForExpense(expense, "Expense Updated");
        }
    }

    public void removeExpense(Context context, int index) {
        if (expenseList != null && index >= 0 && index < expenseList.size()) {
            Expense removed = expenseList.remove(index);
            Heart.saveTrips(context);
            calculate();
            
            if (Heart.currentTrip != null && Heart.currentTrip.tripID != null) {
                FirebaseDatabase.getInstance(MainActivity.DB_URL).getReference("trips")
                        .child(Heart.currentTrip.tripID)
                        .child("expenses")
                        .child(String.valueOf(removed.expenseStamp))
                        .removeValue();
                sendNotificationForExpense(removed, "Expense Deleted");
            }
        }
    }

    private void pushExpenseToCloud(Expense expense) {
        if (Heart.currentTrip == null || Heart.currentTrip.tripID == null) return;
        DatabaseReference ref = FirebaseDatabase.getInstance(MainActivity.DB_URL).getReference("trips")
                .child(Heart.currentTrip.tripID)
                .child("expenses")
                .child(String.valueOf(expense.expenseStamp));
        
        String encoded = EncodingManager.serializeExpense(expense);
        ref.setValue(encoded);
    }

    public void calculate() {
        BalanceSheet.clear();
        if (expenseList == null) return;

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
                    double currentDebt = BalanceSheet.getOrDefault(key1, 0.0);
                    BalanceSheet.put(key1, currentDebt + amount);
                }
            }
        }
    }

    public List<BalanceEntry> getPOVBalances(String userId) {
        List<BalanceEntry> povList = new ArrayList<>();
        for (Map.Entry<String, Double> entry : BalanceSheet.entrySet()) {
            String[] parts = entry.getKey().split("%-%", 2);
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

    public static class BalanceEntry {
        public String otherUser;
        public double amount;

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

    private void sendNotificationForExpense(Expense expense, String title) {
        if (Heart.currentTrip == null) return;
        List<String> recipients = new ArrayList<>(Heart.currentTrip.participants);
        recipients.remove(Heart.userID); // Don't notify yourself

        DatabaseReference usersRef = FirebaseDatabase.getInstance(MainActivity.DB_URL).getReference("users");
        for (String user : recipients) {
            usersRef.child(user).child("info").child("fcmToken").addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    String token = snapshot.getValue(String.class);
                    if (token != null) {
                        new Thread(() -> {
                            try {
                                JSONObject notification = new JSONObject();
                                notification.put("title", title);
                                notification.put("body", Heart.currentTrip.Name + ": " + expense.name);

                                JSONObject data = new JSONObject();
                                data.put("tripId", Heart.currentTrip.tripID);

                                JSONObject message = new JSONObject();
                                message.put("to", token);
                                message.put("notification", notification);
                                message.put("data", data);

                                URL url = new URL("https://fcm.googleapis.com/fcm/send");
                                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                                conn.setRequestMethod("POST");
                                conn.setRequestProperty("Authorization", "key=" + "YOUR_SERVER_KEY");
                                conn.setRequestProperty("Content-Type", "application/json");
                                conn.setDoOutput(true);

                                OutputStream os = conn.getOutputStream();
                                os.write(message.toString().getBytes());
                                os.flush();
                                os.close();

                                int responseCode = conn.getResponseCode();
                                Log.d("FCM", "Response Code : " + responseCode);
                            } catch (Exception e) {
                                Log.e("FCM", "Error sending notification", e);
                            }
                        }).start();
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                }
            });
        }
    }
}