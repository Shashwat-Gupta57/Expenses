package org.flexstudios.expenses;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SplitInputAdapter extends RecyclerView.Adapter<SplitInputAdapter.ViewHolder> {

    private List<String> participants;
    private String type; // "UNEQUAL" or "PERCENT"
    private Map<String, Double> values = new HashMap<>();

    public SplitInputAdapter(List<String> participants, String type) {
        this.participants = participants;
        this.type = type;
        for (String p : participants) values.put(p, 0.0);
    }

    public Map<String, Double> getValues() {
        return values;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_split_input, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String user = participants.get(position);
        holder.tvName.setText(user);
        holder.tvUnit.setText(type.equals("PERCENT") ? "%" : "₹");
        
        holder.etValue.removeTextChangedListener(holder.textWatcher);
        Double val = values.get(user);
        holder.etValue.setText(val == 0 ? "" : String.valueOf(val));
        
        holder.textWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                try {
                    values.put(user, s.toString().isEmpty() ? 0.0 : Double.parseDouble(s.toString()));
                } catch (Exception e) {
                    values.put(user, 0.0);
                }
            }
        };
        holder.etValue.addTextChangedListener(holder.textWatcher);
    }

    @Override
    public int getItemCount() {
        return participants.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvUnit;
        EditText etValue;
        TextWatcher textWatcher;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvUserName);
            tvUnit = itemView.findViewById(R.id.tvUnit);
            etValue = itemView.findViewById(R.id.etSplitValue);
        }
    }
}