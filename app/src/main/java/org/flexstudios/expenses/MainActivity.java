package org.flexstudios.expenses;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.SignInButton;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;

public class MainActivity extends AppCompatActivity {

    public static final String DB_URL = "https://expenses-2026-default-rtdb.asia-southeast1.firebasedatabase.app";
    private static final int RC_SIGN_IN = 9001;
    private FirebaseAuth mAuth;
    private GoogleSignInClient mGoogleSignInClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Heart.loadUserInfo(this);
        mAuth = FirebaseAuth.getInstance();

        // Already signed in on this device: open straight away (works offline) instead of waiting on a lookup.
        if (mAuth.getCurrentUser() != null && Heart.userID != null) {
            startActivity(new Intent(this, TripSelectorActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();

        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);

        SignInButton signInButton = findViewById(R.id.btnGoogleSignIn);
        signInButton.setOnClickListener(v -> signIn());

        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            checkFirebaseForUser(currentUser);
        }
    }

    private void signIn() {
        Intent signInIntent = mGoogleSignInClient.getSignInIntent();
        startActivityForResult(signInIntent, RC_SIGN_IN);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == RC_SIGN_IN) {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                GoogleSignInAccount account = task.getResult(ApiException.class);
                firebaseAuthWithGoogle(account.getIdToken());
            } catch (ApiException e) {
                Log.w("MainActivity", "Google sign in failed", e);
                Toast.makeText(this, "Google sign in failed", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void firebaseAuthWithGoogle(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        checkFirebaseForUser(user);
                    } else {
                        Toast.makeText(MainActivity.this, "Sign-in failed. Check your connection and try again.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void checkFirebaseForUser(FirebaseUser user) {
        if (user == null || user.getEmail() == null) return;

        String emailEncoded = user.getEmail().replace(".", ",");
        DatabaseReference mappingRef = FirebaseDatabase.getInstance(DB_URL).getReference("user_mapping");
        Query query = mappingRef.orderByChild("email").equalTo(emailEncoded);
        
        query.get().addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                // Network failure is not "new user": don't send an existing user to pick a username.
                Toast.makeText(this, "Couldn't reach the server. Try again.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (task.getResult().exists()) {
                for (DataSnapshot child : task.getResult().getChildren()) {
                    Heart.userID = child.getKey();
                    break;
                }
                Heart.userEmail = user.getEmail();
                Heart.userDisplayName = user.getDisplayName();
                Heart.saveUserInfo(MainActivity.this);
                
                Intent intent = new Intent(MainActivity.this, TripSelectorActivity.class);
                startActivity(intent);
                finish();
            } else {
                Heart.userEmail = user.getEmail();
                Heart.userDisplayName = user.getDisplayName();
                Intent intent = new Intent(MainActivity.this, SetupUsernameActivity.class);
                startActivity(intent);
                finish();
            }
        });
    }
}