package org.flexstudios.expenses;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class MoneyTransferActivity extends AppCompatActivity {

    private static final int REQ_SENDER = 1;
    private static final int REQ_RECIPIENT = 2;

    private String sender;
    private String recipient;
    private Button btnSender, btnRecipient;
    private boolean isSettleUp;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_money_transfer);
        isSettleUp = getIntent().getBooleanExtra("is_settle_up", false);
        if (isSettleUp) {
            ((TextView)findViewById(R.id.tvTitle)).setText("Settle Up");
        }

        btnSender = findViewById(R.id.btnSender);
        btnRecipient = findViewById(R.id.btnRecipient);
        EditText etAmount = findViewById(R.id.etAmount);
        Button btnConfirm = findViewById(R.id.btnConfirmTransfer);

        btnSender.setOnClickListener(v -> {
            Intent intent = new Intent(this, UserSelectorActivity.class);
            intent.putExtra("multi_select", false);
            startActivityForResult(intent, REQ_SENDER);
        });

        btnRecipient.setOnClickListener(v -> {
            Intent intent = new Intent(this, UserSelectorActivity.class);
            intent.putExtra("multi_select", false);
            startActivityForResult(intent, REQ_RECIPIENT);
        });

        btnConfirm.setOnClickListener(v -> {
            String amtStr = etAmount.getText().toString().trim();
            if (sender == null || recipient == null || amtStr.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            if (sender.equals(recipient)) {
                Toast.makeText(this, "Sender and recipient cannot be the same", Toast.LENGTH_SHORT).show();
                return;
            }

            double amount = AddExpenseActivity.parseAmount(amtStr);
            if (amount <= 0) {
                Toast.makeText(this, "Enter an amount above 0", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Minimal change implementation: Register as a special expense
            // A paid to B -> Payer: A, Participant: B (only)
            Expense transferExpense = new Expense(
                    System.currentTimeMillis(),
                    sender + " paid " + recipient,
                    Expense.DESC_TRANSFER,
                    sender,
                    amount
            );
            transferExpense.addParticipant(recipient, amount);

            Brain brain = new Brain();
            brain.addExpense(this, transferExpense);
            
            Toast.makeText(this, "Transfer recorded!", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && data != null) {
            if (requestCode == REQ_SENDER) {
                sender = data.getStringExtra("selected_user");
                btnSender.setText(sender.equals(Heart.userID) ? "you" : sender);
            } else if (requestCode == REQ_RECIPIENT) {
                recipient = data.getStringExtra("selected_user");
                btnRecipient.setText(recipient.equals(Heart.userID) ? "you" : recipient);
            }
        }
    }
}