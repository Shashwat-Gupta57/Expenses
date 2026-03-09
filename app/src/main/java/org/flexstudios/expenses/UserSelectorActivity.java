package org.flexstudios.expenses;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UserSelectorActivity extends AppCompatActivity {

    private boolean multiSelect;
    private List<String> currentSelection = new ArrayList<>();
    private boolean showBalances;
    private String excludeUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        setContentView(R.layout.activity_user_selector);

        multiSelect = getIntent().getBooleanExtra("multi_select", false);
        showBalances = getIntent().getBooleanExtra("show_balances", false);
        excludeUser = getIntent().getStringExtra("exclude_user");
        
        ArrayList<String> initial = getIntent().getStringArrayListExtra("initial_selection");
        if (initial != null) currentSelection.addAll(initial);
        
        List<String> users = new ArrayList<>(Heart.currentTrip.participants);
        if (excludeUser != null) {
            users.remove(excludeUser);
        }

        RecyclerView rvUsers = findViewById(R.id.rvUsers);
        Button btnDone = findViewById(R.id.btnDone);

        if (multiSelect) {
            btnDone.setVisibility(View.VISIBLE);
            btnDone.setOnClickListener(v -> {
                Intent data = new Intent();
                data.putStringArrayListExtra("selected_users", new ArrayList<>(currentSelection));
                setResult(RESULT_OK, data);
                finish();
            });
        }

        UserAdapter adapter = new UserAdapter(users, currentSelection, multiSelect, new UserAdapter.OnUserClickListener() {
            @Override
            public void onUserClick(String username) {
                if (!multiSelect) {
                    Intent data = new Intent();
                    data.putExtra("selected_user", username);
                    setResult(RESULT_OK, data);
                    finish();
                }
            }

            @Override
            public void onSelectionChanged(List<String> selection) {
                currentSelection = selection;
            }
        });

        if (showBalances) {
            Brain brain = new Brain();
            brain.calculate();
            List<Brain.BalanceEntry> povBalances = brain.getPOVBalances(Heart.userID);
            Map<String, Double> balancesMap = new HashMap<>();
            for (Brain.BalanceEntry entry : povBalances) {
                balancesMap.put(entry.otherUser, entry.amount);
            }
            adapter.setBalances(balancesMap);
        }

        rvUsers.setLayoutManager(new LinearLayoutManager(this));
        rvUsers.setAdapter(adapter);
    }
}