package org.flexstudios.expenses;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class TripSelectorActivity extends AppCompatActivity {

    private TripAdapter tripAdapter;
    private View emptyState;
    private DatabaseReference tripIndexRef;
    private ValueEventListener tripListListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trip_selector);

        Heart.loadTrips(this);

        RecyclerView recyclerViewTrips = findViewById(R.id.recyclerViewTrips);
        emptyState = findViewById(R.id.emptyState);
        recyclerViewTrips.setLayoutManager(new LinearLayoutManager(this));
        tripAdapter = new TripAdapter(Heart.trips);
        recyclerViewTrips.setAdapter(tripAdapter);

        setupRealtimeTripSync();

        findViewById(R.id.fabNewTrip).setOnClickListener(v ->
                startActivity(new Intent(this, CreateTripActivity.class)));

        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setSelectedItemId(R.id.nav_trips);
        bottomNav.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_account) {
                startActivity(new Intent(this, AccountActivity.class));
                overridePendingTransition(0, 0);
                return false;
            }
            return true;
        });

        UpdateChecker.check(this, false);
    }

    private void refresh() {
        tripAdapter.notifyDataSetChanged();
        emptyState.setVisibility(Heart.trips.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void setupRealtimeTripSync() {
        if (Heart.userID == null) return;
        tripListListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Heart.syncWithCloud(TripSelectorActivity.this, snapshot, TripSelectorActivity.this::refresh);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        };
        tripIndexRef = FirebaseDatabase.getInstance(MainActivity.DB_URL)
                .getReference("users").child(Heart.userID.toLowerCase()).child("ti");
        tripIndexRef.addValueEventListener(tripListListener);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tripAdapter != null) refresh();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (tripIndexRef != null && tripListListener != null) tripIndexRef.removeEventListener(tripListListener);
    }
}
