package org.flexstudios.expenses;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class UserSelectorActivity extends AppCompatActivity {

    private boolean multiSelect;
    private List<String> currentSelection = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_selector);

        multiSelect = getIntent().getBooleanExtra("multi_select", false);
        ArrayList<String> initial = getIntent().getStringArrayListExtra("initial_selection");
        if (initial != null) currentSelection.addAll(initial);
        
        List<String> users = Heart.currentTrip.participants;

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

        rvUsers.setLayoutManager(new LinearLayoutManager(this));
        rvUsers.setAdapter(adapter);
    }
}