package org.flexstudios.expenses;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class BalancesActivity extends AppCompatActivity {

    private Brain brain;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Inside onCreate, before setContentView
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        setContentView(R.layout.activity_balances);

        if (Heart.currentTrip == null) {
            finish();
            return;
        }

        brain = new Brain();
        brain.calculate();

        RecyclerView rvBalances = findViewById(R.id.rvBalances);
        rvBalances.setLayoutManager(new LinearLayoutManager(this));
        rvBalances.setAdapter(new BalancesAdapter(Heart.currentTrip.participants));
    }

    private class BalancesAdapter extends RecyclerView.Adapter<BalancesAdapter.ViewHolder> {
        private final List<String> members;
        private final boolean[] expandedStates;

        public BalancesAdapter(List<String> members) {
            this.members = members;
            this.expandedStates = new boolean[members.size()];
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_balance_row, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            String member = members.get(position);
            holder.tvName.setText(member.equals(Heart.userID) ? "You" : member);
            
            String initials = TripAdapter.getInitials(member);
            holder.tvIcon.setText(initials);
            GradientDrawable shape = new GradientDrawable();
            shape.setShape(GradientDrawable.OVAL);
            shape.setColor(TripAdapter.getSoftColor(member));
            holder.tvIcon.setBackground(shape);

            List<Brain.BalanceEntry> pov = brain.getPOVBalances(member);
            double total = 0;
            holder.llDetails.removeAllViews();

            for (Brain.BalanceEntry entry : pov) {
                total += entry.amount;
                TextView tv = new TextView(BalancesActivity.this);
                String detailText = entry.amount > 0 
                        ? String.format("• %s owes %s ₹%.2f", entry.otherUser, (member.equals(Heart.userID) ? "you" : member), entry.amount)
                        : String.format("• %s owes %s ₹%.2f", (member.equals(Heart.userID) ? "You" : member), entry.otherUser, Math.abs(entry.amount));
                tv.setText(detailText);
                tv.setPadding(16, 4, 16, 4);
                tv.setTextSize(13);
                holder.llDetails.addView(tv);
            }

            if (total > 0) {
                holder.tvStatus.setText(String.format("gets back ₹%.2f", total));
                holder.tvStatus.setTextColor(Color.parseColor("#2E7D32"));
            } else if (total < 0) {
                holder.tvStatus.setText(String.format("owes ₹%.2f", Math.abs(total)));
                holder.tvStatus.setTextColor(Color.parseColor("#C62828"));
            } else {
                holder.tvStatus.setText("settled up");
                holder.tvStatus.setTextColor(Color.GRAY);
            }

            holder.llDetails.setVisibility(expandedStates[position] ? View.VISIBLE : View.GONE);
            holder.ivArrow.setRotation(expandedStates[position] ? 180 : 0);

            holder.itemView.setOnClickListener(v -> {
                expandedStates[position] = !expandedStates[position];
                notifyItemChanged(position);
            });
        }

        @Override
        public int getItemCount() {
            return members.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvIcon, tvName, tvStatus;
            ImageView ivArrow;
            LinearLayout llDetails;

            public ViewHolder(View v) {
                super(v);
                tvIcon = v.findViewById(R.id.userIcon);
                tvName = v.findViewById(R.id.userName);
                tvStatus = v.findViewById(R.id.tvStatus);
                ivArrow = v.findViewById(R.id.ivArrow);
                llDetails = v.findViewById(R.id.llDetails);
            }
        }
    }
}