package org.flexstudios.expenses;

import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class UserAdapter extends RecyclerView.Adapter<UserAdapter.UserViewHolder> {

    private List<String> users;
    private List<String> selectedUsers;
    private boolean multiSelect;
    private OnUserClickListener listener;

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
        
        String initials = TripAdapter.getInitials(user);
        holder.userIcon.setText(initials);
        
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL);
        shape.setColor(TripAdapter.getSoftColor(user));
        holder.userIcon.setBackground(shape);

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

    @Override
    public int getItemCount() {
        return users.size();
    }

    static class UserViewHolder extends RecyclerView.ViewHolder {
        TextView userIcon, userName;
        CheckBox checkBox;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            userIcon = itemView.findViewById(R.id.userIcon);
            userName = itemView.findViewById(R.id.userName);
            checkBox = itemView.findViewById(R.id.userCheckBox);
        }
    }
}