package org.flexstudios.expenses;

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

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class EditMembersActivity extends AppCompatActivity {

    private MemberAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_members);

        if (Heart.currentTrip == null) {
            finish();
            return;
        }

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
            if (!name.isEmpty()) {
                if (!Heart.currentTrip.participants.contains(name)) {
                    Heart.currentTrip.participants.add(name);
                    Heart.saveTrips(this);
                    adapter.notifyItemInserted(Heart.currentTrip.participants.size() - 1);
                    etNewMember.setText("");
                } else {
                    Toast.makeText(this, "Member already exists", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void removeMemberWithCheck(String member, int position) {
        if (member.equals(Heart.userID)) {
            Toast.makeText(this, "You cannot remove yourself", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean isParticipant = false;
        for (Expense e : Heart.currentTrip.expenses) {
            if (e.participants.containsKey(member)) {
                isParticipant = true;
                break;
            }
        }

        if (isParticipant) {
            new AlertDialog.Builder(this)
                .setTitle("Remove Member?")
                .setMessage(member + " is a participant in some expenses. If you remove them, their balance will be moved to the payer's account. Continue?")
                .setPositiveButton("Remove", (dialog, which) -> {
                    performRemoval(member, position);
                })
                .setNegativeButton("Cancel", null)
                .show();
        } else {
            performRemoval(member, position);
        }
    }

    private void performRemoval(String member, int position) {
        for (Expense e : Heart.currentTrip.expenses) {
            if (e.participants.containsKey(member)) {
                double amount = e.participants.remove(member);
                double payerAmt = e.participants.getOrDefault(e.payer, 0.0);
                e.participants.put(e.payer, payerAmt + amount);
            }
        }
        Heart.currentTrip.participants.remove(member);
        Heart.saveTrips(this);
        adapter.notifyItemRemoved(position);
        adapter.notifyItemRangeChanged(position, Heart.currentTrip.participants.size());
    }

    private static class MemberAdapter extends RecyclerView.Adapter<MemberAdapter.ViewHolder> {
        private List<String> members;
        private OnRemoveClickListener listener;

        public interface OnRemoveClickListener {
            void onRemoveClick(String member, int position);
        }

        public MemberAdapter(List<String> members, OnRemoveClickListener listener) {
            this.members = members;
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_user, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            String member = members.get(position);
            holder.tvName.setText(member);
            
            String initials = TripAdapter.getInitials(member);
            holder.tvIcon.setText(initials);
            GradientDrawable shape = new GradientDrawable();
            shape.setShape(GradientDrawable.OVAL);
            shape.setColor(TripAdapter.getSoftColor(member));
            holder.tvIcon.setBackground(shape);

            holder.btnAction.setVisibility(View.VISIBLE);
            holder.btnAction.setImageResource(android.R.drawable.ic_menu_delete);
            holder.btnAction.setOnClickListener(v -> listener.onRemoveClick(member, position));
        }

        @Override
        public int getItemCount() {
            return members.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvIcon;
            ImageView btnAction;
            public ViewHolder(View v) {
                super(v);
                tvName = v.findViewById(R.id.userName);
                tvIcon = v.findViewById(R.id.userIcon);
                btnAction = v.findViewById(R.id.ivActionIcon);
            }
        }
    }
}