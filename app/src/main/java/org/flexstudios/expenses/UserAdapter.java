package org.flexstudios.expenses;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UserAdapter extends RecyclerView.Adapter<UserAdapter.UserViewHolder> {

    private List<String> users;
    private List<String> selectedUsers;
    private boolean multiSelect;
    private OnUserClickListener listener;
    private Map<String, Double> balances;
    private Map<String, Boolean> registeredCache = new HashMap<>();

    public interface OnUserClickListener {
        void onUserClick(String username);
        void onSelectionChanged(List<String> selectedUsers);
    }

    public UserAdapter(List<String> users, List<String> initialSelection, boolean multiSelect, OnUserClickListener listener) {
        this.users = users;
        this.selectedUsers = initialSelection != null ? new ArrayList<>(initialSelection) : new ArrayList<>();
        this.multiSelect = multiSelect;
        this.listener = listener;
    }

    public void setBalances(Map<String, Double> balances) {
        this.balances = balances;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_user, parent, false);
        return new UserViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        String user = users.get(position);
        holder.userName.setText(user);
        
        // Reset state
        holder.userIcon.setVisibility(View.VISIBLE);
        holder.iconUnregistered.setVisibility(View.GONE);
        holder.userIcon.setText(TripAdapter.getInitials(user));
        
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL);
        shape.setColor(TripAdapter.getSoftColor(user));
        holder.userIcon.setBackground(shape);

        // Async check for registration status
        checkIfRegistered(user, holder);

        if (balances != null && balances.containsKey(user)) {
            double bal = balances.get(user);
            holder.userBalance.setVisibility(View.VISIBLE);
            if (bal > 0) {
                holder.userBalance.setText(String.format("owes you ₹%.2f", bal));
                holder.userBalance.setTextColor(Color.parseColor("#2E7D32"));
            } else if (bal < 0) {
                holder.userBalance.setText(String.format("you owe ₹%.2f", Math.abs(bal)));
                holder.userBalance.setTextColor(Color.parseColor("#C62828"));
            } else {
                holder.userBalance.setText("settled up");
                holder.userBalance.setTextColor(Color.GRAY);
            }
        } else {
            holder.userBalance.setVisibility(View.GONE);
        }

        if (multiSelect) {
            holder.checkBox.setVisibility(View.VISIBLE);
            holder.checkBox.setChecked(selectedUsers.contains(user));
            holder.itemView.setOnClickListener(v -> {
                if (selectedUsers.contains(user)) {
                    selectedUsers.remove(user);
                } else {
                    selectedUsers.add(user);
                }
                holder.checkBox.setChecked(selectedUsers.contains(user));
                listener.onSelectionChanged(selectedUsers);
            });
        } else {
            holder.checkBox.setVisibility(View.GONE);
            holder.itemView.setOnClickListener(v -> listener.onUserClick(user));
        }
    }

    private void checkIfRegistered(String username, UserViewHolder holder) {
        if (registeredCache.containsKey(username)) {
            updateIcon(holder, registeredCache.get(username));
            return;
        }

        DatabaseReference userRef = FirebaseDatabase.getInstance(MainActivity.DB_URL).getReference("users").child(username).child("info");
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                boolean registered = snapshot.exists();
                registeredCache.put(username, registered);
                updateIcon(holder, registered);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void updateIcon(UserViewHolder holder, boolean registered) {
        if (registered) {
            holder.userIcon.setVisibility(View.VISIBLE);
            holder.iconUnregistered.setVisibility(View.GONE);
        } else {
            holder.userIcon.setVisibility(View.GONE);
            holder.iconUnregistered.setVisibility(View.VISIBLE);
            GradientDrawable shape = new GradientDrawable();
            shape.setShape(GradientDrawable.OVAL);
            shape.setColor(Color.LTGRAY);
            holder.iconUnregistered.setBackground(shape);
        }
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    static class UserViewHolder extends RecyclerView.ViewHolder {
        TextView userIcon, userName, userBalance;
        ImageView iconUnregistered;
        CheckBox checkBox;
        ImageView btnAction;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            userIcon = itemView.findViewById(R.id.userIcon);
            userName = itemView.findViewById(R.id.userName);
            iconUnregistered = itemView.findViewById(R.id.userIconUnregistered);
            checkBox = itemView.findViewById(R.id.userCheckBox);
            btnAction = itemView.findViewById(R.id.ivActionIcon);
            userBalance = itemView.findViewById(R.id.tvUserBalance); 
        }
    }
}