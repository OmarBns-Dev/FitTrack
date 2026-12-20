package com.fittrack.app;

import android.content.Context;
import android.database.Cursor;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNav;
    private Fragment homeFragment;
    private Fragment libraryFragment;
    private Fragment workoutFragment;
    private Fragment progressFragment;
    private Fragment profileFragment;
    private Fragment activeFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bottomNav = findViewById(R.id.bottom_nav);
        FragmentManager manager = getSupportFragmentManager();

        if (savedInstanceState == null) {
            homeFragment = new HomeFragment();
            libraryFragment = new LibraryFragment();
            workoutFragment = new WorkoutFragment();
            progressFragment = new ProgressFragment();
            profileFragment = new ProfileFragment();

            manager.beginTransaction()
                    .add(R.id.fragment_container, profileFragment, "profile").hide(profileFragment)
                    .add(R.id.fragment_container, progressFragment, "progress").hide(progressFragment)
                    .add(R.id.fragment_container, workoutFragment, "workout").hide(workoutFragment)
                    .add(R.id.fragment_container, libraryFragment, "library").hide(libraryFragment)
                    .add(R.id.fragment_container, homeFragment, "home")
                    .commit();
            activeFragment = homeFragment;
        } else {
            homeFragment = manager.findFragmentByTag("home");
            libraryFragment = manager.findFragmentByTag("library");
            workoutFragment = manager.findFragmentByTag("workout");
            progressFragment = manager.findFragmentByTag("progress");
            profileFragment = manager.findFragmentByTag("profile");
            activeFragment = homeFragment;
            for (Fragment fragment : manager.getFragments()) {
                if (!fragment.isHidden()) {
                    activeFragment = fragment;
                }
            }
        }

        bottomNav.setOnItemSelectedListener(item -> {
            showFragment(getFragmentForItem(item.getItemId()));
            return true;
        });
    }

    private Fragment getFragmentForItem(int itemId) {
        if (itemId == R.id.nav_library) {
            return libraryFragment;
        } else if (itemId == R.id.nav_workout) {
            return workoutFragment;
        } else if (itemId == R.id.nav_progress) {
            return progressFragment;
        } else if (itemId == R.id.nav_profile) {
            return profileFragment;
        }
        return homeFragment;
    }

    private void showFragment(Fragment fragment) {
        if (fragment == activeFragment) {
            return;
        }
        getSupportFragmentManager().beginTransaction()
                .hide(activeFragment)
                .show(fragment)
                .commit();
        activeFragment = fragment;
    }

    public void openTab(int itemId) {
        bottomNav.setSelectedItemId(itemId);
    }

    public static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    public static String formatWeight(double weight) {
        if (weight == Math.floor(weight)) {
            return String.valueOf((long) weight);
        }
        return String.format(Locale.US, "%.1f", weight);
    }

    public static String formatVolume(double volume) {
        return String.format(Locale.US, "%,d", Math.round(volume));
    }

    public static String formatTimer(long totalSeconds) {
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        if (hours > 0) {
            return String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format(Locale.US, "%02d:%02d", minutes, seconds);
    }

    public static String formatDuration(long totalSeconds) {
        long minutes = (totalSeconds + 59) / 60;
        if (minutes >= 60) {
            return String.format(Locale.US, "%dh %02dm", minutes / 60, minutes % 60);
        }
        return minutes + " min";
    }

    public static String formatDate(long millis, String pattern) {
        return new SimpleDateFormat(pattern, Locale.getDefault()).format(new Date(millis));
    }

    public static double parseNumber(String text) {
        try {
            return Double.parseDouble(text.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static View createWorkoutItem(LayoutInflater inflater, ViewGroup parent, Cursor cursor) {
        View item = inflater.inflate(R.layout.item_workout, parent, false);
        TextView name = item.findViewById(R.id.text_workout_name);
        TextView date = item.findViewById(R.id.text_workout_date);
        TextView details = item.findViewById(R.id.text_workout_details);
        TextView duration = item.findViewById(R.id.text_workout_duration);

        long startTime = cursor.getLong(cursor.getColumnIndexOrThrow("start_time"));
        int exerciseCount = cursor.getInt(cursor.getColumnIndexOrThrow("exercise_count"));
        int setCount = cursor.getInt(cursor.getColumnIndexOrThrow("set_count"));
        double volume = cursor.getDouble(cursor.getColumnIndexOrThrow("volume"));

        name.setText(cursor.getString(cursor.getColumnIndexOrThrow("name")));
        date.setText(formatDate(startTime, "EEE, d MMM  •  HH:mm"));
        details.setText(exerciseCount + " exercises  •  " + setCount + " sets  •  " + formatVolume(volume) + " kg");
        duration.setText(formatDuration(cursor.getLong(cursor.getColumnIndexOrThrow("duration"))));
        return item;
    }

    public static void buildBarChart(LinearLayout container, float[] fractions, String[] values, String[] labels, int highlightIndex) {
        Context context = container.getContext();
        container.removeAllViews();
        int maxBarHeight = dp(context, 100);

        for (int i = 0; i < fractions.length; i++) {
            LinearLayout column = new LinearLayout(context);
            column.setOrientation(LinearLayout.VERTICAL);
            column.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
            column.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

            TextView valueText = new TextView(context);
            valueText.setText(values[i]);
            valueText.setTextSize(10);
            valueText.setTextColor(ContextCompat.getColor(context, i == highlightIndex ? R.color.accent : R.color.text_secondary));
            column.addView(valueText);

            View bar = new View(context);
            int barHeight = Math.max(dp(context, 6), Math.round(maxBarHeight * fractions[i]));
            LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(dp(context, 20), barHeight);
            barParams.topMargin = dp(context, 4);
            bar.setLayoutParams(barParams);
            if (fractions[i] <= 0) {
                bar.setBackgroundResource(R.drawable.bg_bar_empty);
            } else if (i == highlightIndex) {
                bar.setBackgroundResource(R.drawable.bg_bar_highlight);
            } else {
                bar.setBackgroundResource(R.drawable.bg_bar);
            }
            column.addView(bar);

            TextView labelText = new TextView(context);
            labelText.setText(labels[i]);
            labelText.setTextSize(11);
            labelText.setPadding(0, dp(context, 6), 0, 0);
            labelText.setTextColor(ContextCompat.getColor(context, i == highlightIndex ? R.color.text_primary : R.color.text_hint));
            column.addView(labelText);

            container.addView(column);
        }
    }
}
