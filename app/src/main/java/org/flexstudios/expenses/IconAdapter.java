package org.flexstudios.expenses;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class IconAdapter extends RecyclerView.Adapter<IconAdapter.ViewHolder> {

    private final List<String> iconNames;
    private final Map<String, Integer> iconMap;
    private String selectedIcon;
    private final OnIconClickListener listener;

    public interface OnIconClickListener {
        void onIconClick(String iconName);
    }

    public IconAdapter(String selectedIcon, OnIconClickListener listener) {
        this.iconMap = IconManager.getAllIcons();
        this.iconNames = new ArrayList<>(iconMap.keySet());
        this.selectedIcon = selectedIcon;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_icon, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String name = iconNames.get(position);
        int resId = iconMap.get(name);

        if (name.equals("None")) {
            holder.ivIcon.setVisibility(View.GONE);
            holder.tvIconText.setVisibility(View.VISIBLE);
        } else {
            holder.ivIcon.setVisibility(View.VISIBLE);
            holder.tvIconText.setVisibility(View.GONE);
            holder.ivIcon.setImageResource(resId);
        }

        if (name.equals(selectedIcon)) {
            holder.card.setStrokeWidth(4);
            holder.card.setStrokeColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.primary));
            holder.card.setCardBackgroundColor(Color.parseColor("#E0F2F1")); // Light teal tint
            
            int color = ContextCompat.getColor(holder.itemView.getContext(), R.color.primary);
            holder.ivIcon.setImageTintList(ColorStateList.valueOf(color));
            holder.tvIconText.setTextColor(color);
        } else {
            holder.card.setStrokeWidth(0);
            holder.card.setCardBackgroundColor(Color.parseColor("#F5F5F5")); // Light gray
            
            int color = Color.parseColor("#757575");
            holder.ivIcon.setImageTintList(ColorStateList.valueOf(color));
            holder.tvIconText.setTextColor(color);
        }

        holder.itemView.setOnClickListener(v -> {
            selectedIcon = name;
            notifyDataSetChanged();
            listener.onIconClick(name);
        });
    }

    @Override
    public int getItemCount() {
        return iconNames.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivIcon;
        TextView tvIconText;
        MaterialCardView card;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.ivIcon);
            tvIconText = itemView.findViewById(R.id.tvIconText);
            card = itemView.findViewById(R.id.cardIcon);
        }
    }
}