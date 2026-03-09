package org.flexstudios.expenses;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class TripSelectorActivity extends AppCompatActivity {

    private RecyclerView recyclerViewTrips;
    private TripAdapter tripAdapter;
    private ValueEventListener tripListListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_trip_selector);
// Inside onCreate, before setContentView
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
            return insets;
        });

        Heart.loadTrips(this);

        recyclerViewTrips = findViewById(R.id.recyclerViewTrips);
        recyclerViewTrips.setLayoutManager(new LinearLayoutManager(this));
        tripAdapter = new TripAdapter(Heart.trips);
        recyclerViewTrips.setAdapter(tripAdapter);

        setupRealtimeTripSync();

        findViewById(R.id.cardCreateNewTrip).setOnClickListener(v -> {
            Intent intent = new Intent(TripSelectorActivity.this, CreateTripActivity.class);
            startActivity(intent);
        });

        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setSelectedItemId(R.id.nav_trips);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_account) {
                startActivity(new Intent(this, AccountActivity.class));
                return true;
            }
            return id == R.id.nav_trips;
        });
    }

    private void setupRealtimeTripSync() {
        if (Heart.userID == null) return;
        
        tripListListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                // This fires immediately when a new trip ID is added to your account
                Heart.syncWithCloud(TripSelectorActivity.this, () -> {
                    runOnUiThread(() -> tripAdapter.notifyDataSetChanged());
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };

        FirebaseDatabase.getInstance(MainActivity.DB_URL)
                .getReference("users")
                .child(Heart.userID.toLowerCase())
                .child("ti")
                .addValueEventListener(tripListListener);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tripAdapter != null) tripAdapter.notifyDataSetChanged();
        ((BottomNavigationView)findViewById(R.id.bottom_navigation)).setSelectedItemId(R.id.nav_trips);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (tripListListener != null && Heart.userID != null) {
            FirebaseDatabase.getInstance(MainActivity.DB_URL)
                    .getReference("users")
                    .child(Heart.userID.toLowerCase())
                    .child("ti")
                    .removeEventListener(tripListListener);
        }
    }
}