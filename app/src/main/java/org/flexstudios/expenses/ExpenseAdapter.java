package org.flexstudios.expenses;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.ExpenseViewHolder> {

    private List<Expense> expenses;

    public ExpenseAdapter(List<Expense> expenses) {
        this.expenses = expenses;
    }

    @NonNull
    @Override
    public ExpenseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_expense, parent, false);
        return new ExpenseViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ExpenseViewHolder holder, int position) {
        Expense expense = expenses.get(position);
        holder.tvDesc.setText(expense.name);
        holder.tvPayer.setText("Paid by " + (expense.payer.equals(Heart.userID) ? "you" : expense.payer));
        holder.tvAmount.setText(String.format("₹ %.2f", expense.amount));

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(v.getContext(), ExpenseViewerActivity.class);
            intent.putExtra("expense_index", position);
            v.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return expenses != null ? expenses.size() : 0;
    }

    static class ExpenseViewHolder extends RecyclerView.ViewHolder {
        TextView tvDesc, tvPayer, tvAmount;

        public ExpenseViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDesc = itemView.findViewById(R.id.tvExpenseDesc);
            tvPayer = itemView.findViewById(R.id.tvExpensePayer);
            tvAmount = itemView.findViewById(R.id.tvExpenseAmount);
        }
    }
}