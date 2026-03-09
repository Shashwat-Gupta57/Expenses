package org.flexstudios.expenses;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class SuccessorSelectorActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        setContentView(R.layout.activity_successor_selector);

        String excludeUser = getIntent().getStringExtra("exclude_user");
        List<String> userList = new ArrayList<>(Heart.currentTrip.participants);
        if (excludeUser != null) {
            userList.remove(excludeUser);
        }

        RecyclerView rvSuccessors = findViewById(R.id.rvSuccessors);
        rvSuccessors.setLayoutManager(new LinearLayoutManager(this));
        
        UserAdapter adapter = new UserAdapter(userList, null, false, new UserAdapter.OnUserClickListener() {
            @Override
            public void onUserClick(String username) {
                Intent data = new Intent();
                data.putExtra("selected_user", username);
                setResult(RESULT_OK, data);
                finish();
            }
            @Override public void onSelectionChanged(List<String> selectedUsers) {}
        });
        
        rvSuccessors.setAdapter(adapter);
    }
}