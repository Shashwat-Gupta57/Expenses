package org.flexstudios.expenses;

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
import androidx.appcompat.app.AppCompatDelegate;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButtonToggleGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AddExpenseActivity extends AppCompatActivity {

    private static final int REQ_PAYER = 1;
    private static final int REQ_PARTICIPANTS = 2;

    private String payer;
    private ArrayList<String> selectedParticipants = new ArrayList<>();
    private String splitType = "EQUAL";

    private Button btnPayer, btnParticipants;
    private RecyclerView rvSplitInput;
    private SplitInputAdapter splitInputAdapter;
    private Brain brain;

    private boolean editMode = false;
    private int expenseIndex = -1;
    private Expense existingExpense;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_expense);
// Inside onCreate, before setContentView
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        brain = new Brain();
        
        editMode = getIntent().getBooleanExtra("edit_mode", false);
        expenseIndex = getIntent().getIntExtra("expense_index", -1);

        EditText etDescription = findViewById(R.id.etDescription);
        EditText etAmount = findViewById(R.id.etAmount);
        btnPayer = findViewById(R.id.btnPayer);
        btnParticipants = findViewById(R.id.btnParticipants);
        rvSplitInput = findViewById(R.id.rvSplitInput);
        MaterialButtonToggleGroup toggleGroup = findViewById(R.id.toggleGroupSplitType);
        Button btnSave = findViewById(R.id.btnSaveExpense);

        rvSplitInput.setLayoutManager(new LinearLayoutManager(this));

        if (editMode && expenseIndex != -1) {
            existingExpense = Heart.currentTrip.expenses.get(expenseIndex);
            payer = existingExpense.payer;
            selectedParticipants = new ArrayList<>(existingExpense.participants.keySet());
            etDescription.setText(existingExpense.name);
            etAmount.setText(String.valueOf(existingExpense.amount));
            ((TextView)findViewById(R.id.tvTitle)).setText("Edit expense");
            btnSave.setText("Update");
            
            // Note: For simplicity in editing complex splits, we default back to EQUAL 
            // unless we want to implement logic to detect if it was EQUAL/UNEQUAL/PERCENT.
            // For now, let's keep it as is.
        } else {
            payer = Heart.userID;
            selectedParticipants.addAll(Heart.currentTrip.participants);
        }

        updateUI();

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

            double totalAmt = Double.parseDouble(amtStr);
            long stamp = editMode ? existingExpense.expenseStamp : System.currentTimeMillis();
            Expense expense = new Expense(stamp, desc, "", payer, totalAmt);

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
                    double payerExisting = expense.participants.getOrDefault(payer, 0.0);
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
        if (editMode && expenseIndex != -1) {
            Heart.currentTrip.expenses.set(expenseIndex, expense);
            Heart.saveTrips(this);
        } else {
            brain.addExpense(this, expense);
        }
        finish();
    }

    private void updateUI() {
        btnPayer.setText(payer.equals(Heart.userID) ? "you" : payer);
        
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