package org.flexstudios.expenses;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButtonToggleGroup;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Map;

public class AddExpenseActivity extends AppCompatActivity {

    private static final int REQ_PAYER = 1;
    private static final int REQ_PARTICIPANTS = 2;

    private String payer;
    private ArrayList<String> selectedParticipants = new ArrayList<>();
    private String splitType = "EQUAL";
    private long paidOnDate;

    private Button btnPayer, btnParticipants;
    private RecyclerView rvSplitInput;
    private SplitInputAdapter splitInputAdapter;
    private Brain brain;
    private EditText etDate;

    private boolean editMode = false;
    private Expense existingExpense;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_expense);

        brain = new Brain();
        
        editMode = getIntent().getBooleanExtra("edit_mode", false);
        long editStamp = getIntent().getLongExtra("expense_stamp", -1);

        EditText etDescription = findViewById(R.id.etDescription);
        EditText etAmount = findViewById(R.id.etAmount);
        etDate = findViewById(R.id.etDate);
        btnPayer = findViewById(R.id.btnPayer);
        btnParticipants = findViewById(R.id.btnParticipants);
        rvSplitInput = findViewById(R.id.rvSplitInput);
        MaterialButtonToggleGroup toggleGroup = findViewById(R.id.toggleGroupSplitType);
        Button btnSave = findViewById(R.id.btnSaveExpense);

        rvSplitInput.setLayoutManager(new LinearLayoutManager(this));

        if (editMode) {
            for (Expense e : Heart.currentTrip.expenses) if (e.expenseStamp == editStamp) existingExpense = e;
            if (existingExpense == null) { finish(); return; } // deleted elsewhere meanwhile
        }
        if (existingExpense != null) {
            payer = existingExpense.payer;
            selectedParticipants = new ArrayList<>(existingExpense.getParticipants().keySet());
            paidOnDate = existingExpense.paidOn;
            etDescription.setText(existingExpense.name);
            etAmount.setText(String.format(java.util.Locale.US, "%.2f", existingExpense.amount).replaceAll("\\.00$", ""));
            ((TextView)findViewById(R.id.tvTitle)).setText("Edit expense");
            btnSave.setText("Update");
        } else {
            payer = Heart.userID;
            selectedParticipants.addAll(Heart.currentTrip.participants);
            paidOnDate = System.currentTimeMillis();
        }

        updateUI();

        etDate.setOnClickListener(v -> showDatePicker());

        btnPayer.setOnClickListener(v -> {
            Intent intent = new Intent(this, UserSelectorActivity.class);
            intent.putExtra("multi_select", false);
            ArrayList<String> initial = new ArrayList<>();
            initial.add(payer);
            intent.putStringArrayListExtra("initial_selection", initial);
            startActivityForResult(intent, REQ_PAYER);
        });

        btnParticipants.setOnClickListener(v -> {
            Intent intent = new Intent(this, UserSelectorActivity.class);
            intent.putExtra("multi_select", true);
            intent.putStringArrayListExtra("initial_selection", new ArrayList<>(selectedParticipants));
            startActivityForResult(intent, REQ_PARTICIPANTS);
        });

        toggleGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                if (checkedId == R.id.btnEqual) splitType = "EQUAL";
                else if (checkedId == R.id.btnUnequal) splitType = "UNEQUAL";
                else if (checkedId == R.id.btnPercentage) splitType = "PERCENT";
                updateUI();
            }
        });

        btnSave.setOnClickListener(v -> {
            String desc = etDescription.getText().toString().trim();
            String amtStr = etAmount.getText().toString().trim();

            if (desc.isEmpty() || amtStr.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            double totalAmt = parseAmount(amtStr);
            if (totalAmt <= 0) {
                ((com.google.android.material.textfield.TextInputLayout) findViewById(R.id.tilAmount)).setError("Enter an amount above 0");
                return;
            }
            long stamp = editMode ? existingExpense.expenseStamp : System.currentTimeMillis();
            Expense expense = new Expense(stamp, desc, "", payer, totalAmt);
            expense.paidOn = paidOnDate;

            if (selectedParticipants.isEmpty()) {
                Toast.makeText(this, "Please select at least one participant", Toast.LENGTH_SHORT).show();
                return;
            }

            if (splitType.equals("EQUAL")) {
                double share = totalAmt / selectedParticipants.size();
                for (String p : selectedParticipants) expense.addParticipant(p, share);
                saveAndFinish(expense);
            } else {
                validateAndSaveAdvanced(expense, totalAmt);
            }
        });
    }

    private void showDatePicker() {
        final Calendar c = Calendar.getInstance();
        c.setTimeInMillis(paidOnDate);
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH);
        int day = c.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, y, m, d) -> {
                    Calendar selected = Calendar.getInstance();
                    selected.set(y, m, d);
                    paidOnDate = selected.getTimeInMillis();
                    etDate.setText(CreateTripActivity.formatDateInWords(d + "/" + (m + 1) + "/" + y));
                }, year, month, day);
        datePickerDialog.show();
    }

    private void validateAndSaveAdvanced(Expense expense, double totalAmt) {
        if (splitInputAdapter == null) return;
        Map<String, Double> inputValues = splitInputAdapter.getValues();
        double runningTotal = 0;
        for (Double val : inputValues.values()) runningTotal += val;

        if (splitType.equals("PERCENT")) {
            if (runningTotal > 100.1) {
                Toast.makeText(this, "Total percentage cannot exceed 100%", Toast.LENGTH_SHORT).show();
                return;
            }
            for (Map.Entry<String, Double> entry : inputValues.entrySet()) {
                expense.addParticipant(entry.getKey(), (entry.getValue() / 100.0) * totalAmt);
            }
            checkRemainderAndSave(expense, totalAmt, (runningTotal / 100.0) * totalAmt);
        } else {
            if (runningTotal > totalAmt + 0.01) {
                Toast.makeText(this, "Total exceeds expense amount", Toast.LENGTH_SHORT).show();
                return;
            }
            for (Map.Entry<String, Double> entry : inputValues.entrySet()) {
                expense.addParticipant(entry.getKey(), entry.getValue());
            }
            checkRemainderAndSave(expense, totalAmt, runningTotal);
        }
    }

    private void checkRemainderAndSave(Expense expense, double totalAmt, double currentTotal) {
        double remainder = totalAmt - currentTotal;
        if (remainder > 0.01) {
            new AlertDialog.Builder(this)
                .setTitle("Remaining balance")
                .setMessage(String.format("₹ %.2f is remaining. Add this to %s (Payer)?", remainder, payer))
                .setPositiveButton("Yes", (dialog, which) -> {
                    double payerExisting = expense.getParticipants().getOrDefault(payer, 0.0);
                    expense.addParticipant(payer, payerExisting + remainder);
                    saveAndFinish(expense);
                })
                .setNegativeButton("Cancel", null)
                .show();
        } else {
            saveAndFinish(expense);
        }
    }

    private void saveAndFinish(Expense expense) {
        if (existingExpense != null) {
            generateEditComment(expense);
            expense.comments = existingExpense.getComments();
            brain.updateExpense(this, expense);
        } else {
            brain.addExpense(this, expense);
        }
        finish();
    }

    /** Returns -1 for anything that isn't a plain positive number ("", ".", "1,000"). */
    static double parseAmount(String s) {
        try {
            double v = Double.parseDouble(s.replace(",", ""));
            return Double.isFinite(v) ? v : -1;
        } catch (NumberFormatException e) { return -1; }
    }

    private void generateEditComment(Expense newExpense) {
        StringBuilder changes = new StringBuilder("Updated expense:");
        boolean changed = false;

        if (!existingExpense.name.equals(newExpense.name)) {
            changes.append("\n• Name: ").append(existingExpense.name).append(" → ").append(newExpense.name);
            changed = true;
        }
        if (Math.abs(existingExpense.amount - newExpense.amount) > 0.01) {
            changes.append(String.format("\n• Amount: ₹%.2f → ₹%.2f", existingExpense.amount, newExpense.amount));
            changed = true;
        }
        if (!existingExpense.payer.equals(newExpense.payer)) {
            changes.append("\n• Payer: ").append(existingExpense.payer).append(" → ").append(newExpense.payer);
            changed = true;
        }
        
        if (existingExpense.paidOn != newExpense.paidOn) {
            Calendar c1 = Calendar.getInstance(); c1.setTimeInMillis(existingExpense.paidOn);
            String d1 = c1.get(Calendar.DAY_OF_MONTH) + "/" + (c1.get(Calendar.MONTH) + 1) + "/" + c1.get(Calendar.YEAR);
            Calendar c2 = Calendar.getInstance(); c2.setTimeInMillis(newExpense.paidOn);
            String d2 = c2.get(Calendar.DAY_OF_MONTH) + "/" + (c2.get(Calendar.MONTH) + 1) + "/" + c2.get(Calendar.YEAR);
            
            changes.append("\n• Date: ").append(CreateTripActivity.formatDateInWords(d1))
                   .append(" → ").append(CreateTripActivity.formatDateInWords(d2));
            changed = true;
        }

        // Simple participant change detection
        if (!existingExpense.getParticipants().keySet().equals(newExpense.getParticipants().keySet())) {
            changes.append("\n• Participants changed");
            changed = true;
        }

        if (changed) {
            existingExpense.getComments().add(new Expense.Comment(
                "System",
                changes.toString(),
                System.currentTimeMillis()
            ));
        }
    }

    private void updateUI() {
        btnPayer.setText(payer != null && payer.equals(Heart.userID) ? "you" : payer);
        
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(paidOnDate);
        etDate.setText(CreateTripActivity.formatDateInWords(cal.get(Calendar.DAY_OF_MONTH) + "/" + (cal.get(Calendar.MONTH) + 1) + "/" + cal.get(Calendar.YEAR)));
        
        String participantText;
        if (selectedParticipants.size() == Heart.currentTrip.participants.size()) {
            participantText = "equally";
        } else if (selectedParticipants.isEmpty()) {
            participantText = "0 people";
        } else {
            participantText = selectedParticipants.size() + " people";
        }
        btnParticipants.setText(participantText);
        
        if (splitType.equals("EQUAL")) {
            rvSplitInput.setVisibility(View.GONE);
        } else {
            rvSplitInput.setVisibility(View.VISIBLE);
            splitInputAdapter = new SplitInputAdapter(selectedParticipants, splitType);
            rvSplitInput.setAdapter(splitInputAdapter);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && data != null) {
            if (requestCode == REQ_PAYER) {
                payer = data.getStringExtra("selected_user");
            } else if (requestCode == REQ_PARTICIPANTS) {
                ArrayList<String> result = data.getStringArrayListExtra("selected_users");
                if (result != null) {
                    selectedParticipants.clear();
                    selectedParticipants.addAll(result);
                }
            }
            updateUI();
        }
    }
}