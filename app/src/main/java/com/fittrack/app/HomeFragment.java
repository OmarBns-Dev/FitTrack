package com.fittrack.app;

import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.Calendar;

public class HomeFragment extends Fragment {

    private DatabaseHelper db;
    private TextView textWelcome;
    private TextView textGoal;
    private TextView textAvatar;
    private TextView textWeight;
    private TextView textWorkouts;
    private TextView textWeek;
    private TextView textWeekTotal;
    private TextView textNoRecent;
    private LinearLayout chartWeek;
    private LinearLayout layoutRecent;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = new DatabaseHelper(requireContext());

        textWelcome = view.findViewById(R.id.text_welcome);
        textGoal = view.findViewById(R.id.text_goal);
        textAvatar = view.findViewById(R.id.text_home_avatar);
        textWeight = view.findViewById(R.id.text_home_weight);
        textWorkouts = view.findViewById(R.id.text_home_workouts);
        textWeek = view.findViewById(R.id.text_home_week);
        textWeekTotal = view.findViewById(R.id.text_week_total);
        textNoRecent = view.findViewById(R.id.text_no_recent);
        chartWeek = view.findViewById(R.id.chart_week);
        layoutRecent = view.findViewById(R.id.layout_recent);

        Button startButton = view.findViewById(R.id.btn_home_start);
        startButton.setOnClickListener(v -> ((MainActivity) requireActivity()).openTab(R.id.nav_workout));
        textAvatar.setOnClickListener(v -> ((MainActivity) requireActivity()).openTab(R.id.nav_profile));

        refresh();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden && db != null) {
            refresh();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden()) {
            refresh();
        }
    }

    private void refresh() {
        String name = db.getUserName();
        if (name.isEmpty()) {
            textWelcome.setText(R.string.welcome_new);
            textAvatar.setText("?");
        } else {
            textWelcome.setText(getString(R.string.welcome_back, name));
            textAvatar.setText(name.substring(0, 1).toUpperCase());
        }
        textGoal.setText(getString(R.string.goal_label, db.getGoal()));

        double weight = db.getCurrentWeight();
        textWeight.setText(weight > 0 ? MainActivity.formatWeight(weight) : "--");
        textWorkouts.setText(String.valueOf(db.getWorkoutCount()));

        Calendar calendar = Calendar.getInstance();
        int todayIndex = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        calendar.add(Calendar.DAY_OF_MONTH, -todayIndex);
        long weekStart = calendar.getTimeInMillis();

        textWeek.setText(String.valueOf(db.getWorkoutCountSince(weekStart)));
        showWeeklyChart(db.getWeeklyMinutes(weekStart), todayIndex);
        showRecentWorkouts();
    }

    private void showWeeklyChart(int[] minutes, int todayIndex) {
        String[] days = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
        int maxMinutes = 0;
        int totalMinutes = 0;
        for (int value : minutes) {
            maxMinutes = Math.max(maxMinutes, value);
            totalMinutes += value;
        }

        float[] fractions = new float[7];
        String[] values = new String[7];
        for (int i = 0; i < 7; i++) {
            fractions[i] = maxMinutes == 0 ? 0 : (float) minutes[i] / maxMinutes;
            values[i] = minutes[i] > 0 ? minutes[i] + "m" : "";
        }

        textWeekTotal.setText(getString(R.string.week_total, totalMinutes));
        MainActivity.buildBarChart(chartWeek, fractions, values, days, todayIndex);
    }

    private void showRecentWorkouts() {
        layoutRecent.removeAllViews();
        Cursor cursor = db.getWorkoutHistory(3);
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        while (cursor.moveToNext()) {
            layoutRecent.addView(MainActivity.createWorkoutItem(inflater, layoutRecent, cursor));
        }
        textNoRecent.setVisibility(cursor.getCount() == 0 ? View.VISIBLE : View.GONE);
        cursor.close();
    }
}
