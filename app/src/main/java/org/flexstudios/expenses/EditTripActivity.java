package org.flexstudios.expenses;

import android.app.DatePickerDialog;
import android.content.Intent;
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
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EditTripActivity extends AppCompatActivity {

    private String startDate = "";
    private String endDate = "";
    private MemberAdapter adapter;
    private ActivityResultLauncher<Intent> successorLauncher;
    private String memberToRemove;
    private int memberPosition;
    private String selectedIcon;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        setContentView(R.layout.activity_edit_trip);

        if (Heart.currentTrip == null) { finish(); return; }

        EditText etTripName = findViewById(R.id.etTripName);
        EditText etTripDesc = findViewById(R.id.etTripDesc);
        EditText etStartDate = findViewById(R.id.etStartDate);
        EditText etEndDate = findViewById(R.id.etEndDate);
        EditText etNewMember = findViewById(R.id.etNewMember);
        Button btnAddMember = findViewById(R.id.btnAddMember);
        RecyclerView rvMembers = findViewById(R.id.rvMembers);
        RecyclerView rvIcons = findViewById(R.id.rvIcons);
        Button btnSave = findViewById(R.id.btnSaveTrip);

        // Populate existing data
        etTripName.setText(Heart.currentTrip.Name);
        etTripDesc.setText(Heart.currentTrip.Description);
        startDate = Heart.currentTrip.startDate;
        endDate = Heart.currentTrip.endDate;
        selectedIcon = Heart.currentTrip.icon;
        etStartDate.setText(CreateTripActivity.formatDateInWords(startDate));
        etEndDate.setText(CreateTripActivity.formatDateInWords(endDate));

        // Icon Picker
        IconAdapter iconAdapter = new IconAdapter(selectedIcon, iconName -> selectedIcon = iconName);
        rvIcons.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvIcons.setAdapter(iconAdapter);

        // Dates
        etStartDate.setOnClickListener(v -> showDatePicker(date -> {
            startDate = date;
            etStartDate.setText(CreateTripActivity.formatDateInWords(date));
        }));
        etEndDate.setOnClickListener(v -> showDatePicker(date -> {
            endDate = date;
            etEndDate.setText(CreateTripActivity.formatDateInWords(date));
        }));

        // Members
        adapter = new MemberAdapter(Heart.currentTrip.participants, (member, pos) -> removeMemberWithCheck(member, pos));
        rvMembers.setLayoutManager(new LinearLayoutManager(this));
        rvMembers.setAdapter(adapter);

        btnAddMember.setOnClickListener(v -> {
            String name = etNewMember.getText().toString().trim().toLowerCase();
            if (!name.isEmpty() && !Heart.currentTrip.participants.contains(name)) {
                provisionAndAddMember(name);
                etNewMember.setText("");
            }
        });

        // Save
        btnSave.setOnClickListener(v -> {
            String newName = etTripName.getText().toString().trim();
            String newDesc = etTripDesc.getText().toString().trim();
            if (newName.isEmpty()) { Toast.makeText(this, "Trip name cannot be empty", Toast.LENGTH_SHORT).show(); return; }
            saveAllChanges(newName, newDesc);
        });

        // Successor Launcher
        successorLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                String successor = result.getData().getStringExtra("selected_user");
                if (successor != null && memberToRemove != null) performTransferAndRemoval(memberToRemove, successor, memberPosition);
            }
        });
    }

    private void saveAllChanges(String name, String desc) {
        DatabaseReference tripRef = FirebaseDatabase.getInstance(MainActivity.DB_URL).getReference("trips").child(Heart.currentTrip.tripID);
        
        Map<String, Object> updates = new HashMap<>();
        String metadata = name + "|" + desc + "|" + Heart.currentTrip.Creator + "|" + System.currentTimeMillis() + "|" + selectedIcon;
        updates.put("metadata", metadata);
        updates.put("startDate", startDate);
        updates.put("endDate", endDate);

        tripRef.updateChildren(updates).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Heart.currentTrip.Name = name;
                Heart.currentTrip.Description = desc;
                Heart.currentTrip.startDate = startDate;
                Heart.currentTrip.endDate = endDate;
                Heart.currentTrip.icon = selectedIcon;
                Heart.saveTrips(this);
                Toast.makeText(this, "Trip updated!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Update failed: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showDatePicker(OnDateSelectedListener listener) {
        final Calendar c = Calendar.getInstance();
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH);
        int day = c.get(Calendar.DAY_OF_MONTH);
        new DatePickerDialog(this, (view, y, m, d) -> listener.onDateSelected(d + "/" + (m + 1) + "/" + y), year, month, day).show();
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
            FirebaseDatabase.getInstance(MainActivity.DB_URL).getReference("users").child(username).child("ti").child(Heart.currentTrip.tripID).setValue(true);
            adapter.notifyItemInserted(Heart.currentTrip.participants.size() - 1);
        });
    }

    private void syncMembersToCloud() {
        if (Heart.currentTrip.tripID == null) return;
        DatabaseReference ref = FirebaseDatabase.getInstance(MainActivity.DB_URL).getReference("trips").child(Heart.currentTrip.tripID).child("participants");
        Map<String, Boolean> partsMap = new HashMap<>();
        for (String p : Heart.currentTrip.participants) partsMap.put(p, true);
        ref.setValue(partsMap);
        Heart.saveTrips(this);
    }

    private void removeMemberWithCheck(String member, int position) {
        if (member.equals(Heart.userID)) { Toast.makeText(this, "You cannot remove yourself", Toast.LENGTH_SHORT).show(); return; }
        boolean isInvolved = false;
        for (Expense e : Heart.currentTrip.expenses) { if (e.payer.equals(member) || e.getParticipants().containsKey(member)) { isInvolved = true; break; } }
        if (isInvolved) {
            memberToRemove = member; memberPosition = position;
            Intent intent = new Intent(this, SuccessorSelectorActivity.class);
            intent.putExtra("exclude_user", member);
            successorLauncher.launch(intent);
        } else { performRemoval(member, position); }
    }

    private void performTransferAndRemoval(String member, String successor, int pos) {
        Brain brain = new Brain();
        for (int i = 0; i < Heart.currentTrip.expenses.size(); i++) {
            Expense e = Heart.currentTrip.expenses.get(i);
            boolean changed = false;
            if (e.payer.equals(member)) { e.payer = successor; changed = true; }
            if (e.getParticipants().containsKey(member)) {
                double amount = e.getParticipants().remove(member);
                double existingShare = e.getParticipants().getOrDefault(successor, 0.0);
                e.getParticipants().put(successor, existingShare + amount);
                changed = true;
            }
            if (changed) brain.updateExpense(this, i, e);
        }
        performRemoval(member, pos);
    }

    private void performRemoval(String member, int pos) {
        Heart.currentTrip.participants.remove(member);
        syncMembersToCloud();
        FirebaseDatabase.getInstance(MainActivity.DB_URL).getReference("users").child(member).child("ti").child(Heart.currentTrip.tripID).removeValue();
        Heart.saveTrips(this);
        adapter.notifyItemRemoved(pos);
    }

    interface OnDateSelectedListener { void onDateSelected(String date); }

    private static class MemberAdapter extends RecyclerView.Adapter<MemberAdapter.ViewHolder> {
        private List<String> members;
        private OnRemoveClickListener listener;
        public interface OnRemoveClickListener { void onRemoveClick(String member, int position); }
        public MemberAdapter(List<String> members, OnRemoveClickListener listener) { this.members = members; this.listener = listener; }
        @NonNull @Override public ViewHolder onCreateViewHolder(@NonNull ViewGroup p, int vt) { return new ViewHolder(LayoutInflater.from(p.getContext()).inflate(R.layout.item_user, p, false)); }
        @Override public void onBindViewHolder(@NonNull ViewHolder h, int pos) {
            String m = members.get(pos); h.tvName.setText(m); h.tvIcon.setText(TripAdapter.getInitials(m));
            GradientDrawable s = new GradientDrawable(); s.setShape(GradientDrawable.OVAL); s.setColor(TripAdapter.getSoftColor(m)); h.tvIcon.setBackground(s);
            h.btnAction.setVisibility(View.VISIBLE); h.btnAction.setImageResource(android.R.drawable.ic_menu_delete);
            h.btnAction.setOnClickListener(v -> listener.onRemoveClick(m, pos));
        }
        @Override public int getItemCount() { return members.size(); }
        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvIcon; ImageView btnAction;
            public ViewHolder(View v) { super(v); tvName = v.findViewById(R.id.userName); tvIcon = v.findViewById(R.id.userIcon); btnAction = v.findViewById(R.id.ivActionIcon); }
        }
    }
}