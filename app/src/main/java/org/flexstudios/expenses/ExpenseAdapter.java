package org.flexstudios.expenses;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ExpenseAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_EXPENSE = 1;

    private List<Object> items = new ArrayList<>();
    private List<Expense> originalExpenses;

    public ExpenseAdapter(List<Expense> expenses) {
        this.originalExpenses = expenses;
        groupExpenses();
    }

    private void groupExpenses() {
        items.clear();
        if (originalExpenses == null || originalExpenses.isEmpty()) return;

        // Sort by date descending
        Collections.sort(originalExpenses, (e1, e2) -> {
            long t1 = e1.paidOn != 0 ? e1.paidOn : e1.expenseStamp;
            long t2 = e2.paidOn != 0 ? e2.paidOn : e2.expenseStamp;
            return Long.compare(t2, t1);
        });

        SimpleDateFormat monthYearFormat = new SimpleDateFormat("MMMM yyyy", Locale.ENGLISH);
        String lastMonthYear = "";

        for (Expense expense : originalExpenses) {
            long time = expense.paidOn != 0 ? expense.paidOn : expense.expenseStamp;
            String currentMonthYear = monthYearFormat.format(new Date(time));
            if (!currentMonthYear.equals(lastMonthYear)) {
                items.add(currentMonthYear);
                lastMonthYear = currentMonthYear;
            }
            items.add(expense);
        }
    }

    @Override
    public int getItemViewType(int position) {
        return (items.get(position) instanceof String) ? TYPE_HEADER : TYPE_EXPENSE;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_HEADER) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_month_header, parent, false);
            return new HeaderViewHolder(v);
        } else {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_expense, parent, false);
            return new ExpenseViewHolder(v);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof HeaderViewHolder) {
            ((HeaderViewHolder) holder).tvHeader.setText((String) items.get(position));
        } else {
            ExpenseViewHolder expHolder = (ExpenseViewHolder) holder;
            Expense expense = (Expense) items.get(position);

            long time = expense.paidOn != 0 ? expense.paidOn : expense.expenseStamp;
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(time);
            
            SimpleDateFormat dayFormat = new SimpleDateFormat("dd", Locale.ENGLISH);
            SimpleDateFormat monthShortFormat = new SimpleDateFormat("MMM", Locale.ENGLISH);
            
            expHolder.tvDay.setText(dayFormat.format(cal.getTime()));
            expHolder.tvMonth.setText(monthShortFormat.format(cal.getTime()));

            String summary;
            boolean isTransfer = (expense.description != null && expense.description.equals("Money Transfer")) || (expense.name != null && expense.name.contains(" paid "));
            
            if (isTransfer) {
                summary = expense.name;
                expHolder.ivIcon.setImageResource(R.drawable.ic_money);
                expHolder.ivIcon.setImageTintList(ColorStateList.valueOf(Color.parseColor("#2E7D32"))); // Green for money
            } else {
                String payerName = expense.payer.equals(Heart.userID) ? "You" : expense.payer;
                summary = String.format("%s paid for \"%s\" ₹%.2f", payerName, expense.name, expense.amount);
                expHolder.ivIcon.setImageResource(R.drawable.ic_bill);
                expHolder.ivIcon.setImageTintList(ColorStateList.valueOf(Color.parseColor("#E65100"))); // Orange for bills
            }
            expHolder.tvSummary.setText(summary);

            expHolder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(v.getContext(), ExpenseViewerActivity.class);
                intent.putExtra("expense_stamp", expense.expenseStamp);
                v.getContext().startActivity(intent);
            });
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public void updateData(List<Expense> newExpenses) {
        this.originalExpenses = newExpenses;
        groupExpenses();
        notifyDataSetChanged();
    }

    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        TextView tvHeader;
        public HeaderViewHolder(View v) { super(v); tvHeader = v.findViewById(R.id.tvMonthHeader); }
    }

    static class ExpenseViewHolder extends RecyclerView.ViewHolder {
        TextView tvMonth, tvDay, tvSummary;
        ImageView ivIcon;
        public ExpenseViewHolder(@NonNull View v) {
            super(v);
            tvMonth = v.findViewById(R.id.tvExpenseMonth);
            tvDay = v.findViewById(R.id.tvExpenseDay);
            tvSummary = v.findViewById(R.id.tvExpenseSummary);
            ivIcon = v.findViewById(R.id.ivExpenseIcon);
        }
    }
}