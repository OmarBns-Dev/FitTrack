package com.fittrack.app;

import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;

public class ProgressFragment extends Fragment {

    private DatabaseHelper db;
    private EditText editNewWeight;
    private TextView textWorkouts;
    private TextView textTime;
    private TextView textVolume;
    private TextView textWeightChange;
    private TextView textChartEmpty;
    private TextView textNoWeight;
    private TextView textNoHistory;
    private LinearLayout chartWeight;
    private LinearLayout layoutWeightHistory;
    private LinearLayout layoutWorkoutHistory;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_progress, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = new DatabaseHelper(requireContext());

        editNewWeight = view.findViewById(R.id.edit_new_weight);
        textWorkouts = view.findViewById(R.id.text_stat_workouts);
        textTime = view.findViewById(R.id.text_stat_time);
        textVolume = view.findViewById(R.id.text_stat_volume);
        textWeightChange = view.findViewById(R.id.text_stat_weight_change);
        textChartEmpty = view.findViewById(R.id.text_chart_empty);
        textNoWeight = view.findViewById(R.id.text_no_weight);
        textNoHistory = view.findViewById(R.id.text_no_history);
        chartWeight = view.findViewById(R.id.chart_weight);
        layoutWeightHistory = view.findViewById(R.id.layout_weight_history);
        layoutWorkoutHistory = view.findViewById(R.id.layout_workout_history);

        Button logButton = view.findViewById(R.id.btn_log_weight);
        logButton.setOnClickListener(v -> logWeight());

        refresh();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden && db != null) {
            refresh();
        }
    }

    private void refresh() {
        showStatistics();
        showWeightHistory();
        showWorkoutHistory();
    }

    private void logWeight() {
        double weight = MainActivity.parseNumber(editNewWeight.getText().toString());
        if (weight <= 0 || weight > 500) {
            editNewWeight.setError(getString(R.string.enter_valid_weight));
            return;
        }
        db.addWeight(weight);
        editNewWeight.setText("");
        Toast.makeText(requireContext(), R.string.weight_saved, Toast.LENGTH_SHORT).show();
        refresh();
    }

    private void showStatistics() {
        textWorkouts.setText(String.valueOf(db.getWorkoutCount()));
        textTime.setText(MainActivity.formatDuration(db.getTotalDuration()));
        textVolume.setText(MainActivity.formatVolume(db.getTotalVolume()) + " kg");

        double first = db.getFirstWeight();
        double latest = db.getLatestWeight();
        if (first > 0 && latest > 0) {
            double change = latest - first;
            String sign = change > 0 ? "+" : "";
            textWeightChange.setText(sign + MainActivity.formatWeight(Math.round(change * 10) / 10.0) + " kg");
        } else {
            textWeightChange.setText("--");
        }
    }

    private void showWeightHistory() {
        layoutWeightHistory.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        Cursor cursor = db.getWeightHistory();

        ArrayList<Double> weights = new ArrayList<>();
        ArrayList<Long> dates = new ArrayList<>();
        while (cursor.moveToNext()) {
            weights.add(cursor.getDouble(cursor.getColumnIndexOrThrow("weight")));
            dates.add(cursor.getLong(cursor.getColumnIndexOrThrow("date")));
        }

        cursor.moveToPosition(-1);
        int position = 0;
        while (cursor.moveToNext() && position < 10) {
            long id = cursor.getLong(cursor.getColumnIndexOrThrow("id"));
            View item = inflater.inflate(R.layout.item_weight, layoutWeightHistory, false);
            TextView dateText = item.findViewById(R.id.text_weight_date);
            TextView valueText = item.findViewById(R.id.text_weight_value);
            TextView changeText = item.findViewById(R.id.text_weight_change);

            dateText.setText(MainActivity.formatDate(dates.get(position), "EEE, d MMM yyyy"));
            valueText.setText(MainActivity.formatWeight(weights.get(position)) + " kg");
            if (position + 1 < weights.size()) {
                double change = Math.round((weights.get(position) - weights.get(position + 1)) * 10) / 10.0;
                changeText.setText((change > 0 ? "+" : "") + MainActivity.formatWeight(change));
            }

            item.setOnLongClickListener(v -> {
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle(R.string.delete_weight_title)
                        .setPositiveButton(R.string.delete, (dialog, which) -> {
                            db.deleteWeight(id);
                            refresh();
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show();
                return true;
            });
            layoutWeightHistory.addView(item);
            position++;
        }
        cursor.close();

        textNoWeight.setVisibility(weights.isEmpty() ? View.VISIBLE : View.GONE);
        showWeightChart(weights, dates);
    }

    private void showWeightChart(ArrayList<Double> weights, ArrayList<Long> dates) {
        int count = Math.min(7, weights.size());
        if (count == 0) {
            chartWeight.setVisibility(View.GONE);
            textChartEmpty.setVisibility(View.VISIBLE);
            return;
        }
        chartWeight.setVisibility(View.VISIBLE);
        textChartEmpty.setVisibility(View.GONE);

        double min = Double.MAX_VALUE;
        double max = 0;
        for (int i = 0; i < count; i++) {
            min = Math.min(min, weights.get(i));
            max = Math.max(max, weights.get(i));
        }

        float[] fractions = new float[count];
        String[] values = new String[count];
        String[] labels = new String[count];
        for (int i = 0; i < count; i++) {
            int source = count - 1 - i;
            double weight = weights.get(source);
            fractions[i] = max == min ? 0.6f : (float) (0.25 + 0.75 * (weight - min) / (max - min));
            values[i] = MainActivity.formatWeight(weight);
            labels[i] = MainActivity.formatDate(dates.get(source), "d/M");
        }
        MainActivity.buildBarChart(chartWeight, fractions, values, labels, count - 1);
    }

    private void showWorkoutHistory() {
        layoutWorkoutHistory.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        Cursor cursor = db.getWorkoutHistory(30);
        while (cursor.moveToNext()) {
            long workoutId = cursor.getLong(cursor.getColumnIndexOrThrow("id"));
            String name = cursor.getString(cursor.getColumnIndexOrThrow("name"));
            View item = MainActivity.createWorkoutItem(inflater, layoutWorkoutHistory, cursor);
            item.setOnClickListener(v -> showWorkoutDetails(workoutId, name));
            item.setOnLongClickListener(v -> {
                confirmDeleteWorkout(workoutId);
                return true;
            });
            layoutWorkoutHistory.addView(item);
        }
        textNoHistory.setVisibility(cursor.getCount() == 0 ? View.VISIBLE : View.GONE);
        cursor.close();
    }

    private void showWorkoutDetails(long workoutId, String name) {
        StringBuilder details = new StringBuilder();
        Cursor cursor = db.getWorkoutSets(workoutId);
        String currentExercise = "";
        int setNumber = 0;
        while (cursor.moveToNext()) {
            String exercise = cursor.getString(cursor.getColumnIndexOrThrow("exercise_name"));
            int reps = cursor.getInt(cursor.getColumnIndexOrThrow("reps"));
            double weight = cursor.getDouble(cursor.getColumnIndexOrThrow("weight"));
            if (!exercise.equals(currentExercise)) {
                if (details.length() > 0) {
                    details.append("\n");
                }
                details.append(exercise).append("\n");
                currentExercise = exercise;
                setNumber = 0;
            }
            setNumber++;
            details.append("   ").append(getString(R.string.set_line, setNumber, reps, MainActivity.formatWeight(weight))).append("\n");
        }
        cursor.close();

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(name)
                .setMessage(details.toString().trim())
                .setPositiveButton(R.string.close, null)
                .show();
    }

    private void confirmDeleteWorkout(long workoutId) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_workout_title)
                .setMessage(R.string.delete_workout_message)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    db.deleteWorkout(workoutId);
                    refresh();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
