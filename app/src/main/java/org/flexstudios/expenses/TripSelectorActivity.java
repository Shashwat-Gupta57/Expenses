package org.flexstudios.expenses;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class TripSelectorActivity extends AppCompatActivity {

    private RecyclerView recyclerViewTrips;
    private TripAdapter tripAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_trip_selector);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Load trips from file
        Heart.loadTrips(this);

        recyclerViewTrips = findViewById(R.id.recyclerViewTrips);
        recyclerViewTrips.setLayoutManager(new LinearLayoutManager(this));
        tripAdapter = new TripAdapter(Heart.trips);
        recyclerViewTrips.setAdapter(tripAdapter);

        Button btnCreateNewTrip = findViewById(R.id.btnCreateNewTrip);
        btnCreateNewTrip.setOnClickListener(v -> {
            Intent intent = new Intent(TripSelectorActivity.this, CreateTripActivity.class);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh list when returning from CreateTripActivity
        if (tripAdapter != null) {
            tripAdapter.notifyDataSetChanged();
        }
    }
}