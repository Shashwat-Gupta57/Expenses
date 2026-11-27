package org.flexstudios.expenses;

import android.app.Activity;
import android.app.Application;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.database.FirebaseDatabase;

public class ExpensesApp extends Application {

    public static final String PREF_THEME = "theme_mode";

    @Override
    public void onCreate() {
        super.onCreate();
        // Must run before any other FirebaseDatabase use: queues writes offline and survives restarts.
        FirebaseDatabase.getInstance(MainActivity.DB_URL).setPersistenceEnabled(true);

        AppCompatDelegate.setDefaultNightMode(getSharedPreferences("UserPrefs", MODE_PRIVATE)
                .getInt(PREF_THEME, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM));

        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityPostCreated(@NonNull Activity activity, @Nullable Bundle state) {
                // targetSdk 35+ forces edge-to-edge on Android 15+; pad every screen once here instead of per activity.
                if (Build.VERSION.SDK_INT >= 35) {
                    View content = activity.findViewById(android.R.id.content);
                    ViewCompat.setOnApplyWindowInsetsListener(content, (v, insets) -> {
                        Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
                        v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                        return WindowInsetsCompat.CONSUMED;
                    });
                }
                // Toolbar screens that aren't top-level tabs get an "up" arrow.
                MaterialToolbar toolbar = activity.findViewById(R.id.toolbar);
                if (toolbar != null && activity.findViewById(R.id.bottom_navigation) == null
                        && activity instanceof AppCompatActivity) {
                    toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
                    toolbar.setNavigationOnClickListener(v ->
                            ((AppCompatActivity) activity).getOnBackPressedDispatcher().onBackPressed());
                }
            }
            @Override public void onActivityCreated(@NonNull Activity a, @Nullable Bundle s) {}
            @Override public void onActivityStarted(@NonNull Activity a) {}
            @Override public void onActivityResumed(@NonNull Activity a) {}
            @Override public void onActivityPaused(@NonNull Activity a) {}
            @Override public void onActivityStopped(@NonNull Activity a) {}
            @Override public void onActivitySaveInstanceState(@NonNull Activity a, @NonNull Bundle s) {}
            @Override public void onActivityDestroyed(@NonNull Activity a) {}
        });
    }
}
