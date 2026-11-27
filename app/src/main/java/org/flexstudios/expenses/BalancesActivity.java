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

        LinearLayout llSuggested = findViewById(R.id.llSuggested);
        List<Brain.Transfer> plan = Brain.simplify(brain.netBalances());
        if (plan.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("Everyone is settled up 🎉");
            llSuggested.addView(tv);
        }
        for (Brain.Transfer t : plan) {
            TextView tv = new TextView(this);
            tv.setText(name(t.from) + " → " + name(t.to) + "   " + TripAdapter.money(t.amount));
            tv.setTextSize(15);
            tv.setPadding(0, 6, 0, 6);
            llSuggested.addView(tv);
        }
    }

    private static String name(String user) {
        return user.equals(Heart.userID) ? "You" : user;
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
            
            holder.tvIcon.setText(TripAdapter.getInitials(member));
            holder.tvIcon.setBackground(TripAdapter.circle(TripAdapter.getSoftColor(member)));

            List<Brain.BalanceEntry> pov = brain.getPOVBalances(member);
            double total = 0;
            holder.llDetails.removeAllViews();

            for (Brain.BalanceEntry entry : pov) {
                total += entry.amount;
                TextView tv = new TextView(BalancesActivity.this);
                String detailText = entry.amount > 0 
                        ? "• " + name(entry.otherUser) + " owes " + (member.equals(Heart.userID) ? "you" : member) + " " + TripAdapter.money(entry.amount)
                        : "• " + name(member) + " owes " + (entry.otherUser.equals(Heart.userID) ? "you" : entry.otherUser) + " " + TripAdapter.money(Math.abs(entry.amount));
                tv.setText(detailText);
                tv.setPadding(16, 4, 16, 4);
                tv.setTextSize(13);
                holder.llDetails.addView(tv);
            }

            holder.tvStatus.setText(Math.abs(total) < 0.01 ? "settled up"
                    : total > 0 ? "gets back " + TripAdapter.money(total) : "owes " + TripAdapter.money(Math.abs(total)));
            holder.tvStatus.setTextColor(TripAdapter.balanceColor(BalancesActivity.this, total));

            holder.llDetails.setVisibility(expandedStates[position] ? View.VISIBLE : View.GONE);
            holder.ivArrow.setRotation(expandedStates[position] ? 180 : 0);

            holder.itemView.setOnClickListener(v -> {
                int p = holder.getAdapterPosition();
                if (p == RecyclerView.NO_POSITION) return;
                expandedStates[p] = !expandedStates[p];
                notifyItemChanged(p);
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