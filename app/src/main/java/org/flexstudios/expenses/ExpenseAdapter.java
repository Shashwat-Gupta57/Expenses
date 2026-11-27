package org.flexstudios.expenses;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ExpenseAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_EXPENSE = 1;

    private final List<Object> items = new ArrayList<>();
    private final SimpleDateFormat monthYear = new SimpleDateFormat("MMMM yyyy", Locale.ENGLISH);
    private final SimpleDateFormat day = new SimpleDateFormat("dd", Locale.ENGLISH);
    private final SimpleDateFormat monthShort = new SimpleDateFormat("MMM", Locale.ENGLISH);

    public ExpenseAdapter(List<Expense> expenses) {
        setHasStableIds(true); // lets RecyclerView animate changes after notifyDataSetChanged
        groupExpenses(expenses);
    }

    private static long when(Expense e) {
        return e.paidOn != 0 ? e.paidOn : e.expenseStamp;
    }

    private void groupExpenses(List<Expense> expenses) {
        items.clear();
        if (expenses == null) return;
        List<Expense> sorted = new ArrayList<>(expenses);
        sorted.sort((a, b) -> Long.compare(when(b), when(a)));
        String last = "";
        for (Expense e : sorted) {
            String header = monthYear.format(new Date(when(e)));
            if (!header.equals(last)) { items.add(header); last = header; }
            items.add(e);
        }
    }

    @Override
    public long getItemId(int position) {
        Object o = items.get(position);
        return o instanceof Expense ? ((Expense) o).expenseStamp : o.hashCode();
    }

    @Override
    public int getItemViewType(int position) {
        return (items.get(position) instanceof String) ? TYPE_HEADER : TYPE_EXPENSE;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        return viewType == TYPE_HEADER
                ? new HeaderViewHolder(inf.inflate(R.layout.item_month_header, parent, false))
                : new ExpenseViewHolder(inf.inflate(R.layout.item_expense, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof HeaderViewHolder) {
            ((HeaderViewHolder) holder).tvHeader.setText((String) items.get(position));
            return;
        }
        ExpenseViewHolder h = (ExpenseViewHolder) holder;
        Expense e = (Expense) items.get(position);
        Context ctx = h.itemView.getContext();
        String me = Heart.userID;
        Date date = new Date(when(e));
        h.tvDay.setText(day.format(date));
        h.tvMonth.setText(monthShort.format(date));

        String payerName = e.payer != null && e.payer.equals(me) ? "You" : e.payer;
        double myShare = e.shareOf(me);
        String label;
        double value;
        int color;
        if (e.isTransfer()) {
            h.ivIcon.setImageResource(R.drawable.ic_money);
            h.ivIcon.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.positive)));
            h.tvTitle.setText(e.name);
            h.tvSummary.setText("Payment · " + TripAdapter.money(e.amount));
            if (me != null && me.equals(e.payer)) { label = "you paid"; value = e.amount; color = R.color.positive; }
            else if (myShare > 0) { label = "you received"; value = myShare; color = R.color.negative; }
            else { label = "not involved"; value = 0; color = R.color.neutral; }
        } else {
            h.ivIcon.setImageResource(R.drawable.ic_bill);
            h.ivIcon.setImageTintList(ColorStateList.valueOf(MaterialColors.getColor(h.ivIcon, com.google.android.material.R.attr.colorTertiary)));
            h.tvTitle.setText(e.name);
            h.tvSummary.setText(payerName + " paid " + TripAdapter.money(e.amount));
            double lent = e.amount - myShare;
            if (me != null && me.equals(e.payer) && lent > 0.01) { label = "you lent"; value = lent; color = R.color.positive; }
            else if (me != null && !me.equals(e.payer) && myShare > 0.01) { label = "you borrowed"; value = myShare; color = R.color.negative; }
            else { label = "not involved"; value = 0; color = R.color.neutral; }
        }
        int c = ContextCompat.getColor(ctx, color);
        h.tvShareLabel.setText(label);
        h.tvShareLabel.setTextColor(c);
        h.tvShareAmount.setText(value > 0 ? TripAdapter.money(value) : "");
        h.tvShareAmount.setTextColor(c);

        h.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(v.getContext(), ExpenseViewerActivity.class);
            intent.putExtra("expense_stamp", e.expenseStamp);
            v.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public void updateData(List<Expense> newExpenses) {
        groupExpenses(newExpenses);
        notifyDataSetChanged();
    }

    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        TextView tvHeader;
        HeaderViewHolder(View v) { super(v); tvHeader = v.findViewById(R.id.tvMonthHeader); }
    }

    static class ExpenseViewHolder extends RecyclerView.ViewHolder {
        TextView tvMonth, tvDay, tvTitle, tvSummary, tvShareLabel, tvShareAmount;
        ImageView ivIcon;
        ExpenseViewHolder(@NonNull View v) {
            super(v);
            tvMonth = v.findViewById(R.id.tvExpenseMonth);
            tvDay = v.findViewById(R.id.tvExpenseDay);
            tvTitle = v.findViewById(R.id.tvExpenseTitle);
            tvSummary = v.findViewById(R.id.tvExpenseSummary);
            tvShareLabel = v.findViewById(R.id.tvShareLabel);
            tvShareAmount = v.findViewById(R.id.tvShareAmount);
            ivIcon = v.findViewById(R.id.ivExpenseIcon);
        }
    }
}
