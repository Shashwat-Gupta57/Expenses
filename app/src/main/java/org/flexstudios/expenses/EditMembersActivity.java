package org.flexstudios.expenses;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.recyclerview.widget.LinearLayoutManager;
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

public class EditMembersActivity extends AppCompatActivity {

    private MemberAdapter adapter;
    private ActivityResultLauncher<Intent> successorLauncher;
    private String memberToRemove; // Temp store for the member being removed
    private int memberPosition;    // Temp store for the member's position

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        setContentView(R.layout.activity_edit_members);

        if (Heart.currentTrip == null) { finish(); return; }

        RecyclerView rvMembers = findViewById(R.id.rvMembers);
        EditText etNewMember = findViewById(R.id.etNewMember);
        Button btnAddMember = findViewById(R.id.btnAddMember);

        adapter = new MemberAdapter(Heart.currentTrip.participants, (member, position) -> {
            removeMemberWithCheck(member, position);
        });
        rvMembers.setLayoutManager(new LinearLayoutManager(this));
        rvMembers.setAdapter(adapter);

        btnAddMember.setOnClickListener(v -> {
            String name = etNewMember.getText().toString().trim().toLowerCase();
            if (!name.isEmpty() && !Heart.currentTrip.participants.contains(name)) {
                provisionAndAddMember(name);
                etNewMember.setText("");
            }
        });

        // Register for Activity Result
        successorLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String successor = result.getData().getStringExtra("selected_user");
                    if (successor != null && memberToRemove != null) {
                        performTransferAndRemoval(memberToRemove, successor, memberPosition);
                    }
                }
            });
    }

    private void provisionAndAddMember(String username) {
        DatabaseReference mappingRef = FirebaseDatabase.getInstance(MainActivity.DB_URL).getReference("user_mapping").child(username);
        mappingRef.get().addOnCompleteListener(task -> {
            if (task.isSuccessful() && !task.getResult().exists()) {
                Map<String, Object> provision = new HashMap<>();
                provision.put("registered", false);
                mappingRef.setValue(provision);
            }
            Heart.currentTrip.participants.add(username);
            syncMembersToCloud();
            addTripToUser(username);
            adapter.notifyItemInserted(Heart.currentTrip.participants.size() - 1);
        });
    }

    private void syncMembersToCloud() {
        if (Heart.currentTrip.tripID == null) return;
        DatabaseReference ref = FirebaseDatabase.getInstance(MainActivity.DB_URL).getReference("trips")
                .child(Heart.currentTrip.tripID).child("participants");
        Map<String, Boolean> partsMap = new HashMap<>();
        for (String p : Heart.currentTrip.participants) partsMap.put(p, true);
        ref.setValue(partsMap);
        Heart.saveTrips(this);
    }

    private void addTripToUser(String username) {
        DatabaseReference ref = FirebaseDatabase.getInstance(MainActivity.DB_URL).getReference("users")
                .child(username).child("ti").child(Heart.currentTrip.tripID);
        ref.setValue(true);
    }

    private void removeMemberWithCheck(String member, int position) {
        if (member.equals(Heart.userID)) {
            Toast.makeText(this, "You cannot remove yourself", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean isInvolved = false;
        for (Expense e : Heart.currentTrip.expenses) {
            if (e.payer.equals(member) || e.participants.containsKey(member)) {
                isInvolved = true;
                break;
            }
        }

        if (isInvolved) {
            memberToRemove = member;
            memberPosition = position;
            Intent intent = new Intent(this, SuccessorSelectorActivity.class);
            intent.putExtra("exclude_user", member);
            successorLauncher.launch(intent);
        } else {
            performRemoval(member, position);
        }
    }

    private void performTransferAndRemoval(String memberToRemove, String successor, int position) {
        Brain brain = new Brain();
        for (int i = 0; i < Heart.currentTrip.expenses.size(); i++) {
            Expense e = Heart.currentTrip.expenses.get(i);
            boolean changed = false;
            if (e.payer.equals(memberToRemove)) {
                e.payer = successor;
                changed = true;
            }
            if (e.participants.containsKey(memberToRemove)) {
                double amount = e.participants.remove(memberToRemove);
                double existingShare = e.participants.getOrDefault(successor, 0.0);
                e.participants.put(successor, existingShare + amount);
                changed = true;
            }
            if (changed) {
                brain.updateExpense(this, i, e);
            }
        }
        performRemoval(memberToRemove, position);
    }

    private void performRemoval(String member, int position) {
        Heart.currentTrip.participants.remove(member);
        syncMembersToCloud();
        FirebaseDatabase.getInstance(MainActivity.DB_URL).getReference("users")
                .child(member).child("ti").child(Heart.currentTrip.tripID).removeValue();
        Heart.saveTrips(this);
        adapter.notifyItemRemoved(position);
        adapter.notifyItemRangeChanged(position, Heart.currentTrip.participants.size());
    }

    private static class MemberAdapter extends RecyclerView.Adapter<MemberAdapter.ViewHolder> {
        private List<String> members;
        private OnRemoveClickListener listener;
        private Map<String, Boolean> registeredCache = new HashMap<>();

        public interface OnRemoveClickListener { void onRemoveClick(String member, int position); }
        public MemberAdapter(List<String> members, OnRemoveClickListener listener) { this.members = members; this.listener = listener; }

        @NonNull @Override public ViewHolder onCreateViewHolder(@NonNull ViewGroup p, int vt) {
            return new ViewHolder(LayoutInflater.from(p.getContext()).inflate(R.layout.item_user, p, false));
        }

        @Override public void onBindViewHolder(@NonNull ViewHolder h, int pos) {
            String m = members.get(pos);
            h.tvName.setText(m);
            h.tvIcon.setText(""); h.tvIcon.setVisibility(View.GONE); h.iconUnregistered.setVisibility(View.GONE);
            checkIfRegistered(m, h);
            h.btnAction.setVisibility(View.VISIBLE);
            h.btnAction.setImageResource(android.R.drawable.ic_menu_delete);
            h.btnAction.setOnClickListener(v -> listener.onRemoveClick(m, pos));
        }

        private void checkIfRegistered(String username, ViewHolder holder) {
            if (registeredCache.containsKey(username)) { updateIcon(holder, registeredCache.get(username)); return; }
            DatabaseReference userRef = FirebaseDatabase.getInstance(MainActivity.DB_URL).getReference("user_mapping").child(username);
            userRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    boolean registered = snapshot.exists() && snapshot.child("registered").getValue(Boolean.class) != null && snapshot.child("registered").getValue(Boolean.class);
                    registeredCache.put(username, registered);
                    if (holder.tvName.getText().toString().equals(username)) {
                        updateIcon(holder, registered);
                    }
                }
                @Override public void onCancelled(@NonNull DatabaseError error) {}
            });
        }

        private void updateIcon(ViewHolder holder, boolean registered) {
            String name = holder.tvName.getText().toString();
            if (registered) {
                holder.tvIcon.setVisibility(View.VISIBLE);
                holder.iconUnregistered.setVisibility(View.GONE);
                holder.tvIcon.setText(TripAdapter.getInitials(name));
                GradientDrawable s = new GradientDrawable(); s.setShape(GradientDrawable.OVAL); s.setColor(TripAdapter.getSoftColor(name));
                holder.tvIcon.setBackground(s);
            } else {
                holder.tvIcon.setVisibility(View.GONE);
                holder.iconUnregistered.setVisibility(View.VISIBLE);
                GradientDrawable shape = new GradientDrawable(); shape.setShape(GradientDrawable.OVAL); shape.setColor(Color.LTGRAY);
                holder.iconUnregistered.setBackground(shape);
            }
        }

        @Override public int getItemCount() { return members.size(); }
        
        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvIcon; ImageView btnAction, iconUnregistered;
            public ViewHolder(View v) { super(v); tvName = v.findViewById(R.id.userName); tvIcon = v.findViewById(R.id.userIcon); btnAction = v.findViewById(R.id.ivActionIcon); iconUnregistered = v.findViewById(R.id.userIconUnregistered); }
        }
    }
}