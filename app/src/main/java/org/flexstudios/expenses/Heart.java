package org.flexstudios.expenses;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Heart {
    public static String userID;
    public static String userEmail;
    public static String userDisplayName;
    public static List<Trip> trips = new ArrayList<>();
    public static Trip currentTrip;
    private static final String FILE_NAME = "all_trips_cache.json";
    private static final String PREFS_NAME = "UserPrefs";
    private static final Set<String> currentlyFetching = new HashSet<>();

    public static void saveTrips(Context context) {
        if (userID == null) return;
        Map<String, List<Trip>> allAccountsData = loadAllAccountsData(context);
        allAccountsData.put(userID.toLowerCase(), trips);
        Gson gson = new Gson();
        try (FileOutputStream fos = context.openFileOutput(FILE_NAME, Context.MODE_PRIVATE);
             OutputStreamWriter osw = new OutputStreamWriter(fos)) {
            osw.write(gson.toJson(allAccountsData));
        } catch (IOException e) { e.printStackTrace(); }
    }

    public static void loadTrips(Context context) {
        if (userID == null) { trips = new ArrayList<>(); return; }
        Map<String, List<Trip>> allAccountsData = loadAllAccountsData(context);
        List<Trip> userTrips = allAccountsData.get(userID.toLowerCase());
        trips = (userTrips != null) ? userTrips : new ArrayList<>();
    }

    private static Map<String, List<Trip>> loadAllAccountsData(Context context) {
        File file = new File(context.getFilesDir(), FILE_NAME);
        if (!file.exists()) return new HashMap<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(context.openFileInput(FILE_NAME)))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            Type type = new TypeToken<HashMap<String, ArrayList<Trip>>>(){}.getType();
            Map<String, List<Trip>> data = new Gson().fromJson(sb.toString(), type);
            return (data != null) ? data : new HashMap<>();
        } catch (IOException e) { return new HashMap<>(); }
    }

    public static void syncWithCloud(Context context, Runnable onComplete) {
        if (userID == null) { if (onComplete != null) onComplete.run(); return; }
        DatabaseReference userTripsRef = FirebaseDatabase.getInstance(MainActivity.DB_URL).getReference("users")
                .child(userID.toLowerCase()).child("ti");

        userTripsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                for (DataSnapshot tripSnap : snapshot.getChildren()) {
                    String id = tripSnap.getKey();
                    if (id == null) continue;
                    boolean alreadyInList = false;
                    for (Trip t : trips) { if (id.equals(t.tripID)) { alreadyInList = true; break; } }
                    if (!alreadyInList && !currentlyFetching.contains(id)) fetchTripFromCloud(id, context, onComplete);
                }
                if (onComplete != null) onComplete.run();
            }
            @Override public void onCancelled(DatabaseError error) { if (onComplete != null) onComplete.run(); }
        });
    }

    private static void fetchTripFromCloud(String tripID, Context context, Runnable onComplete) {
        currentlyFetching.add(tripID);
        DatabaseReference tripRef = FirebaseDatabase.getInstance(MainActivity.DB_URL).getReference("trips").child(tripID);
        tripRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                currentlyFetching.remove(tripID);
                String metadata = snapshot.child("metadata").getValue(String.class);
                if (metadata == null) return;
                for (Trip t : trips) { if (tripID.equals(t.tripID)) return; }

                Trip trip = new Trip("", "", "");
                EncodingManager.parseTripMetadata(trip, metadata);
                trip.tripID = tripID;
                
                trip.startDate = snapshot.child("startDate").getValue(String.class);
                trip.endDate = snapshot.child("endDate").getValue(String.class);
                
                DataSnapshot pSnap = snapshot.child("participants");
                for (DataSnapshot s : pSnap.getChildren()) if (!trip.participants.contains(s.getKey())) trip.participants.add(s.getKey());
                
                for (DataSnapshot exp : snapshot.child("expenses").getChildren()) {
                    Expense e = EncodingManager.deserializeExpense(exp.getValue(String.class));
                    if (e != null) trip.expenses.add(e);
                }
                trips.add(trip);
                saveTrips(context);
                if (onComplete != null) onComplete.run();
            }
            @Override public void onCancelled(DatabaseError error) { currentlyFetching.remove(tripID); }
        });
    }

    public static void saveUserInfo(Context context) {
        SharedPreferences.Editor ed = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit();
        ed.putString("userID", userID);
        ed.putString("userEmail", userEmail);
        ed.putString("userDisplayName", userDisplayName);
        ed.apply();
    }

    public static void loadUserInfo(Context context) {
        SharedPreferences p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        userID = p.getString("userID", null);
        userEmail = p.getString("userEmail", null);
        userDisplayName = p.getString("userDisplayName", null);
    }

    public static void saveFCMToken(Context context, String token) {
        if (userID == null || userID.isEmpty()) return;

        DatabaseReference tokenRef = FirebaseDatabase.getInstance(MainActivity.DB_URL)
                .getReference("users")
                .child(userID)
                .child("info")
                .child("fcmToken");
        tokenRef.setValue(token);
        Log.d("Heart", "FCM Token saved to Firebase for user: " + userID);
    }

    public static void clearUserInfo(Context context) {
        userID = userEmail = userDisplayName = null;
        trips.clear();
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply();
    }
}