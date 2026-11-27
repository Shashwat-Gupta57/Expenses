package org.flexstudios.expenses;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class TripAdapter extends RecyclerView.Adapter<TripAdapter.TripViewHolder> {

    private final List<Trip> trips;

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
        Context ctx = holder.itemView.getContext();
        holder.tripName.setText(trip.Name);
        int members = trip.participants != null ? trip.participants.size() : 0;
        holder.tripDesc.setText(trip.Description != null && !trip.Description.isEmpty()
                ? trip.Description : members + (members == 1 ? " person" : " people"));

        if (trip.icon == null || trip.icon.equals("None") || trip.icon.equals("Default")) {
            holder.tripIcon.setVisibility(View.GONE);
            holder.tvTripInitials.setVisibility(View.VISIBLE);
            holder.tvTripInitials.setText(getInitials(trip.Name));
        } else {
            holder.tvTripInitials.setVisibility(View.GONE);
            holder.tripIcon.setVisibility(View.VISIBLE);
            holder.tripIcon.setImageResource(IconManager.getIconResId(trip.icon));
        }
        holder.iconContainer.setBackground(circle(getSoftColor(trip.Name)));

        Brain brain = new Brain(trip);
        brain.calculate();
        double net = brain.netFor(Heart.userID);
        holder.balanceLabel.setText(Math.abs(net) < 0.01 ? "settled up" : net > 0 ? "you are owed" : "you owe");
        holder.balance.setText(Math.abs(net) < 0.01 ? "" : money(Math.abs(net)));
        int c = balanceColor(ctx, net);
        holder.balanceLabel.setTextColor(c);
        holder.balance.setTextColor(c);

        holder.itemView.setOnClickListener(v -> {
            Heart.currentTrip = trip;
            v.getContext().startActivity(new Intent(v.getContext(), TripDashboardActivity.class));
        });
    }

    @Override
    public int getItemCount() {
        return trips.size();
    }

    public static String getInitials(String name) {
        if (name == null || name.trim().isEmpty()) return "?";
        StringBuilder initials = new StringBuilder();
        for (String part : name.trim().split("\\s+")) {
            if (!part.isEmpty()) initials.append(part.charAt(0));
            if (initials.length() == 2) break;
        }
        return initials.toString().toUpperCase();
    }

    /** Stable, mid-tone colour per name: readable under white text in both themes. */
    public static int getSoftColor(String seed) {
        float hue = ((seed != null ? seed.hashCode() : 0) & 0x7fffffff) % 360;
        return Color.HSVToColor(new float[]{hue, 0.45f, 0.72f});
    }

    public static GradientDrawable circle(int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL);
        shape.setColor(color);
        return shape;
    }

    public static String money(double amount) {
        return NumberFormat.getCurrencyInstance(new Locale("en", "IN")).format(amount);
    }

    public static int balanceColor(Context ctx, double amount) {
        return ContextCompat.getColor(ctx, Math.abs(amount) < 0.01 ? R.color.neutral
                : amount > 0 ? R.color.positive : R.color.negative);
    }

    static class TripViewHolder extends RecyclerView.ViewHolder {
        ImageView tripIcon;
        TextView tripName, tripDesc, tvTripInitials, balanceLabel, balance;
        View iconContainer;

        public TripViewHolder(@NonNull View itemView) {
            super(itemView);
            iconContainer = itemView.findViewById(R.id.iconContainer);
            tripIcon = itemView.findViewById(R.id.tripIcon);
            tvTripInitials = itemView.findViewById(R.id.tvTripInitials);
            tripName = itemView.findViewById(R.id.tripName);
            tripDesc = itemView.findViewById(R.id.tripDesc);
            balanceLabel = itemView.findViewById(R.id.tripBalanceLabel);
            balance = itemView.findViewById(R.id.tripBalance);
        }
    }
}
