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
import com.google.android.material.color.MaterialColors;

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

        View item = holder.itemView;
        boolean selected = name.equals(selectedIcon);
        int primary = MaterialColors.getColor(item, com.google.android.material.R.attr.colorPrimary);
        int color = selected ? primary : MaterialColors.getColor(item, com.google.android.material.R.attr.colorOnSurfaceVariant);
        holder.card.setStrokeWidth(selected ? 4 : 0);
        holder.card.setStrokeColor(primary);
        holder.card.setCardBackgroundColor(MaterialColors.getColor(item, selected
                ? com.google.android.material.R.attr.colorPrimaryContainer
                : com.google.android.material.R.attr.colorSurfaceContainerHigh));
        holder.ivIcon.setImageTintList(ColorStateList.valueOf(color));
        holder.tvIconText.setTextColor(color);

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