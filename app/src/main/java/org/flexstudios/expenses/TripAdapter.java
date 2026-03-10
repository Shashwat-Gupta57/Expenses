package org.flexstudios.expenses;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class TripAdapter extends RecyclerView.Adapter<TripAdapter.TripViewHolder> {

    private List<Trip> trips;

    public TripAdapter(List<Trip> trips) {
        this.trips = trips;
    }

    @NonNull
    @Override
    public TripViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_trip, parent, false);
        return new TripViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TripViewHolder holder, int position) {
        Trip trip = trips.get(position);
        holder.tripName.setText(trip.Name);
        holder.tripDesc.setText(trip.Description);
        
        if (trip.icon == null || trip.icon.equals("None") || trip.icon.equals("Default")) {
            holder.tripIcon.setVisibility(View.GONE);
            holder.tvTripInitials.setVisibility(View.VISIBLE);
            holder.tvTripInitials.setText(getInitials(trip.Name));
        } else {
            holder.tvTripInitials.setVisibility(View.GONE);
            holder.tripIcon.setVisibility(View.VISIBLE);
            holder.tripIcon.setImageResource(IconManager.getIconResId(trip.icon));
        }

        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL);
        shape.setColor(getSoftColor(trip.Name));
        holder.iconContainer.setBackground(shape);

        holder.itemView.setOnClickListener(v -> {
            Heart.currentTrip = trip; // Set current trip in Heart
            Intent intent = new Intent(v.getContext(), TripDashboardActivity.class);
            v.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return trips.size();
    }

    public static String getInitials(String name) {
        if (name == null || name.isEmpty()) return "?";
        StringBuilder initials = new StringBuilder();
        String[] parts = name.split("\\s+");
        for (String part : parts) if (!part.isEmpty()) initials.append(part.charAt(0));
        return initials.toString().toUpperCase();
    }

    public static int getSoftColor(String seed) {
        int hash = seed.hashCode();
        int r = (hash & 0xFF0000) >> 16;
        int g = (hash & 0x00FF00) >> 8;
        int b = (hash & 0x0000FF);
        r = (r + 255) / 2; g = (g + 255) / 2; b = (b + 255) / 2;
        return Color.rgb(r % 200 + 50, g % 200 + 50, b % 200 + 50);
    }

    static class TripViewHolder extends RecyclerView.ViewHolder {
        ImageView tripIcon;
        TextView tripName, tripDesc, tvTripInitials;
        View iconContainer;

        public TripViewHolder(@NonNull View itemView) {
            super(itemView);
            iconContainer = itemView.findViewById(R.id.iconContainer);
            tripIcon = itemView.findViewById(R.id.tripIcon);
            tvTripInitials = itemView.findViewById(R.id.tvTripInitials);
            tripName = itemView.findViewById(R.id.tripName);
            tripDesc = itemView.findViewById(R.id.tripDesc);
        }
    }
}