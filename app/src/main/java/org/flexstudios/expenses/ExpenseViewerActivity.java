package org.flexstudios.expenses;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ExpenseViewerActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense_viewer);

        int expenseIndex = getIntent().getIntExtra("expense_index", -1);
        if (expenseIndex == -1 || Heart.currentTrip == null || expenseIndex >= Heart.currentTrip.expenses.size()) {
            finish();
            return;
        }

        Expense expense = Heart.currentTrip.expenses.get(expenseIndex);

        TextView tvTitle = findViewById(R.id.tvViewDesc);
        TextView tvAmount = findViewById(R.id.tvViewAmount);
        TextView tvPayer = findViewById(R.id.tvViewPayer);
        RecyclerView rvSplit = findViewById(R.id.rvSplitDetails);

        tvTitle.setText(expense.name);
        tvAmount.setText(String.format("₹ %.2f", expense.amount));
        tvPayer.setText("Paid by " + (expense.payer.equals(Heart.userID) ? "you" : expense.payer));

        rvSplit.setLayoutManager(new LinearLayoutManager(this));
        
        List<Map.Entry<String, Double>> splitList = new ArrayList<>(expense.participants.entrySet());
        rvSplit.setAdapter(new SplitDetailsAdapter(splitList));
    }

    private static class SplitDetailsAdapter extends RecyclerView.Adapter<SplitDetailsAdapter.ViewHolder> {
        private final List<Map.Entry<String, Double>> data;

        public SplitDetailsAdapter(List<Map.Entry<String, Double>> data) {
            this.data = data;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_split_input, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Map.Entry<String, Double> entry = data.get(position);
            holder.tvName.setText(entry.getKey());
            holder.etValue.setText(String.format("%.2f", entry.getValue()));
            holder.etValue.setEnabled(false);
            holder.tvUnit.setText("₹");
        }

        @Override
        public int getItemCount() {
            return data.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvUnit;
            EditText etValue;
            public ViewHolder(View v) {
                super(v);
                tvName = v.findViewById(R.id.tvUserName);
                tvUnit = v.findViewById(R.id.tvUnit);
                etValue = v.findViewById(R.id.etSplitValue);
            }
        }
    }
}