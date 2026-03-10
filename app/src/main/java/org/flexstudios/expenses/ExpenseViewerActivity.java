package org.flexstudios.expenses;

import android.content.Intent;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ExpenseViewerActivity extends AppCompatActivity {

    private long expenseStamp;
    private Expense expense;
    private CommentsAdapter commentsAdapter;
    private EditText etComment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        setContentView(R.layout.activity_expense_viewer);

        expenseStamp = getIntent().getLongExtra("expense_stamp", -1);
        if (expenseStamp == -1 || Heart.currentTrip == null) {
            finish();
            return;
        }

        setupUI();
    }

    private void setupUI() {
        // Find the expense by its unique stamp instead of index
        expense = null;
        for (Expense e : Heart.currentTrip.expenses) {
            if (e.expenseStamp == expenseStamp) {
                expense = e;
                break;
            }
        }

        if (expense == null) {
            finish();
            return;
        }

        TextView tvTitle = findViewById(R.id.tvViewDesc);
        TextView tvAmount = findViewById(R.id.tvViewAmount);
        TextView tvPayer = findViewById(R.id.tvViewPayer);
        RecyclerView rvSplit = findViewById(R.id.rvSplitDetails);
        RecyclerView rvComments = findViewById(R.id.rvComments);
        ImageButton btnEdit = findViewById(R.id.btnEditExpense);
        ImageButton btnDelete = findViewById(R.id.btnDeleteExpense);
        ImageButton btnSend = findViewById(R.id.btnSendComment);
        etComment = findViewById(R.id.etComment);

        tvTitle.setText(expense.name);
        tvAmount.setText(String.format("₹ %.2f", expense.amount));
        
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(expense.paidOn);
        String dateStr = CreateTripActivity.formatDateInWords(cal.get(Calendar.DAY_OF_MONTH) + "/" + (cal.get(Calendar.MONTH) + 1) + "/" + cal.get(Calendar.YEAR));
        
        tvPayer.setText("Paid by " + (expense.payer != null && expense.payer.equals(Heart.userID) ? "you" : (expense.payer != null ? expense.payer : "Unknown")) + " on " + dateStr);

        rvSplit.setLayoutManager(new LinearLayoutManager(this));
        List<Map.Entry<String, Double>> splitList = new ArrayList<>(expense.getParticipants().entrySet());
        rvSplit.setAdapter(new SplitDetailsAdapter(splitList));

        rvComments.setLayoutManager(new LinearLayoutManager(this));
        commentsAdapter = new CommentsAdapter(expense.getComments());
        rvComments.setAdapter(commentsAdapter);

        btnEdit.setOnClickListener(v -> {
            int currentIdx = Heart.currentTrip.expenses.indexOf(expense);
            Intent intent = new Intent(this, AddExpenseActivity.class);
            intent.putExtra("edit_mode", true);
            intent.putExtra("expense_index", currentIdx);
            startActivity(intent);
        });

        btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                .setTitle("Delete Expense")
                .setMessage("Are you sure you want to remove this expense?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    int currentIdx = Heart.currentTrip.expenses.indexOf(expense);
                    Brain brain = new Brain();
                    brain.removeExpense(this, currentIdx);
                    Toast.makeText(this, "Expense removed", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
        });

        btnSend.setOnClickListener(v -> {
            String text = etComment.getText().toString().trim();
            if (!text.isEmpty()) {
                addComment(text);
            }
        });
    }

    private void addComment(String text) {
        Expense.Comment newComment = new Expense.Comment(
                Heart.userID,
                text,
                System.currentTimeMillis()
        );
        expense.getComments().add(newComment);
        
        int currentIdx = Heart.currentTrip.expenses.indexOf(expense);
        Brain brain = new Brain();
        brain.updateExpense(this, currentIdx, expense);
        
        commentsAdapter.notifyItemInserted(expense.getComments().size() - 1);
        etComment.setText("");
        Toast.makeText(this, "Comment added", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        setupUI();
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
            return data != null ? data.size() : 0;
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

    private static class CommentsAdapter extends RecyclerView.Adapter<CommentsAdapter.CommentViewHolder> {
        private final List<Expense.Comment> comments;

        public CommentsAdapter(List<Expense.Comment> comments) {
            this.comments = comments;
        }

        @NonNull
        @Override
        public CommentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_comment, parent, false);
            return new CommentViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull CommentViewHolder holder, int position) {
            Expense.Comment c = comments.get(position);
            holder.tvSender.setText(c.sender != null && c.sender.equals(Heart.userID) ? "You" : (c.sender != null ? c.sender : "Unknown"));
            holder.tvText.setText(c.text);
            
            Calendar cal = Calendar.getInstance(Locale.ENGLISH);
            cal.setTimeInMillis(c.timestamp);
            String date = DateFormat.format("dd MMM, hh:mm a", cal).toString();
            holder.tvTime.setText(date);
        }

        @Override
        public int getItemCount() {
            return comments != null ? comments.size() : 0;
        }

        static class CommentViewHolder extends RecyclerView.ViewHolder {
            TextView tvSender, tvText, tvTime;
            public CommentViewHolder(View v) {
                super(v);
                tvSender = v.findViewById(R.id.tvCommentSender);
                tvText = v.findViewById(R.id.tvCommentText);
                tvTime = v.findViewById(R.id.tvCommentTime);
            }
        }
    }
}