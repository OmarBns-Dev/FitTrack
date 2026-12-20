package com.fittrack.app;

import android.database.Cursor;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;

public class WorkoutFragment extends Fragment {

    private DatabaseHelper db;
    private long workoutId = -1;
    private long startTime;
    private final ArrayList<Long> sessionExerciseIds = new ArrayList<>();
    private final ArrayList<String> sessionExerciseNames = new ArrayList<>();

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable elapsedTicker;
    private CountDownTimer restTimer;

    private LinearLayout layoutStart;
    private LinearLayout layoutActive;
    private LinearLayout layoutSessionExercises;
    private EditText editWorkoutName;
    private TextView textSessionName;
    private TextView textElapsed;
    private TextView textSummary;
    private TextView textRestTime;
    private TextView textNoExercises;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_workout, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = new DatabaseHelper(requireContext());

        layoutStart = view.findViewById(R.id.layout_start);
        layoutActive = view.findViewById(R.id.layout_active);
        layoutSessionExercises = view.findViewById(R.id.layout_session_exercises);
        editWorkoutName = view.findViewById(R.id.edit_workout_name);
        textSessionName = view.findViewById(R.id.text_session_name);
        textElapsed = view.findViewById(R.id.text_elapsed);
        textSummary = view.findViewById(R.id.text_session_summary);
        textRestTime = view.findViewById(R.id.text_rest_time);
        textNoExercises = view.findViewById(R.id.text_no_session_exercises);

        Button startButton = view.findViewById(R.id.btn_start);
        Button addExerciseButton = view.findViewById(R.id.btn_add_exercise);
        Button finishButton = view.findViewById(R.id.btn_finish);
        Button discardButton = view.findViewById(R.id.btn_discard);
        Button rest30 = view.findViewById(R.id.btn_rest_30);
        Button rest60 = view.findViewById(R.id.btn_rest_60);
        Button rest90 = view.findViewById(R.id.btn_rest_90);
        Button restStop = view.findViewById(R.id.btn_rest_stop);

        startButton.setOnClickListener(v -> startWorkout());
        addExerciseButton.setOnClickListener(v -> showExercisePicker());
        finishButton.setOnClickListener(v -> confirmFinish());
        discardButton.setOnClickListener(v -> confirmDiscard());
        rest30.setOnClickListener(v -> startRestTimer(30));
        rest60.setOnClickListener(v -> startRestTimer(60));
        rest90.setOnClickListener(v -> startRestTimer(90));
        restStop.setOnClickListener(v -> stopRestTimer());

        elapsedTicker = new Runnable() {
            @Override
            public void run() {
                if (workoutId != -1) {
                    long seconds = (System.currentTimeMillis() - startTime) / 1000;
                    textElapsed.setText(MainActivity.formatTimer(seconds));
                    handler.postDelayed(this, 1000);
                }
            }
        };

        textRestTime.setText(MainActivity.formatTimer(0));
        loadActiveWorkout();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden && db != null) {
            loadActiveWorkout();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacks(elapsedTicker);
        stopRestTimer();
    }

    private void loadActiveWorkout() {
        Cursor cursor = db.getActiveWorkout();
        if (cursor.moveToFirst()) {
            long activeId = cursor.getLong(cursor.getColumnIndexOrThrow("id"));
            if (activeId != workoutId) {
                workoutId = activeId;
                startTime = cursor.getLong(cursor.getColumnIndexOrThrow("start_time"));
                textSessionName.setText(cursor.getString(cursor.getColumnIndexOrThrow("name")));
                sessionExerciseIds.clear();
                sessionExerciseNames.clear();
                Cursor exercises = db.getWorkoutExercises(workoutId);
                while (exercises.moveToNext()) {
                    sessionExerciseIds.add(exercises.getLong(0));
                    sessionExerciseNames.add(exercises.getString(1));
                }
                exercises.close();
            }
            showActiveState();
        } else {
            workoutId = -1;
            sessionExerciseIds.clear();
            sessionExerciseNames.clear();
            showStartState();
        }
        cursor.close();
    }

    private void startWorkout() {
        String name = editWorkoutName.getText().toString().trim();
        if (name.isEmpty()) {
            name = getString(R.string.default_workout_name);
        }
        startTime = System.currentTimeMillis();
        workoutId = db.startWorkout(name, startTime);
        sessionExerciseIds.clear();
        sessionExerciseNames.clear();
        textSessionName.setText(name);
        editWorkoutName.setText("");
        showActiveState();
    }

    private void showStartState() {
        handler.removeCallbacks(elapsedTicker);
        stopRestTimer();
        layoutStart.setVisibility(View.VISIBLE);
        layoutActive.setVisibility(View.GONE);
    }

    private void showActiveState() {
        layoutStart.setVisibility(View.GONE);
        layoutActive.setVisibility(View.VISIBLE);
        handler.removeCallbacks(elapsedTicker);
        handler.post(elapsedTicker);
        renderSession();
    }

    private void renderSession() {
        layoutSessionExercises.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());

        for (int i = 0; i < sessionExerciseIds.size(); i++) {
            long exerciseId = sessionExerciseIds.get(i);
            String exerciseName = sessionExerciseNames.get(i);
            layoutSessionExercises.addView(createExerciseCard(inflater, exerciseId, exerciseName));
        }

        textNoExercises.setVisibility(sessionExerciseIds.isEmpty() ? View.VISIBLE : View.GONE);
        textSummary.setText(getString(R.string.session_summary,
                db.getWorkoutSetCount(workoutId),
                MainActivity.formatVolume(db.getWorkoutVolume(workoutId))));
    }

    private View createExerciseCard(LayoutInflater inflater, long exerciseId, String exerciseName) {
        View card = inflater.inflate(R.layout.item_session_exercise, layoutSessionExercises, false);
        TextView nameText = card.findViewById(R.id.text_session_exercise_name);
        TextView setCountText = card.findViewById(R.id.text_session_set_count);
        TextView setsText = card.findViewById(R.id.text_session_sets);
        EditText repsInput = card.findViewById(R.id.edit_reps);
        EditText weightInput = card.findViewById(R.id.edit_weight);
        Button addSetButton = card.findViewById(R.id.btn_add_set);
        Button undoButton = card.findViewById(R.id.btn_undo_set);
        ImageButton removeButton = card.findViewById(R.id.btn_remove_exercise);

        nameText.setText(exerciseName);

        StringBuilder lines = new StringBuilder();
        int setNumber = 0;
        long lastSetId = -1;
        Cursor cursor = db.getExerciseSets(workoutId, exerciseId);
        while (cursor.moveToNext()) {
            setNumber++;
            int reps = cursor.getInt(cursor.getColumnIndexOrThrow("reps"));
            double weight = cursor.getDouble(cursor.getColumnIndexOrThrow("weight"));
            lastSetId = cursor.getLong(cursor.getColumnIndexOrThrow("id"));
            if (lines.length() > 0) {
                lines.append("\n");
            }
            lines.append(getString(R.string.set_line, setNumber, reps, MainActivity.formatWeight(weight)));
            repsInput.setText(String.valueOf(reps));
            weightInput.setText(MainActivity.formatWeight(weight));
        }
        cursor.close();

        setCountText.setText(getString(R.string.set_count, setNumber));
        if (setNumber == 0) {
            setsText.setText(R.string.no_sets);
            undoButton.setVisibility(View.GONE);
        } else {
            setsText.setText(lines.toString());
            setsText.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
        }

        addSetButton.setOnClickListener(v -> {
            double reps = MainActivity.parseNumber(repsInput.getText().toString());
            if (reps < 1) {
                repsInput.setError(getString(R.string.enter_reps));
                return;
            }
            double weight = MainActivity.parseNumber(weightInput.getText().toString());
            if (weight < 0) {
                weight = 0;
            }
            db.addSet(workoutId, exerciseId, exerciseName, (int) reps, weight);
            renderSession();
        });

        long setToUndo = lastSetId;
        undoButton.setOnClickListener(v -> {
            db.deleteSet(setToUndo);
            renderSession();
        });

        int finalSetCount = setNumber;
        removeButton.setOnClickListener(v -> {
            if (finalSetCount == 0) {
                removeExercise(exerciseId);
                return;
            }
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.remove_exercise_title)
                    .setMessage(R.string.remove_exercise_message)
                    .setPositiveButton(R.string.remove, (dialog, which) -> removeExercise(exerciseId))
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        });

        return card;
    }

    private void removeExercise(long exerciseId) {
        db.deleteExerciseSets(workoutId, exerciseId);
        int index = sessionExerciseIds.indexOf(exerciseId);
        if (index >= 0) {
            sessionExerciseIds.remove(index);
            sessionExerciseNames.remove(index);
        }
        renderSession();
    }

    private void showExercisePicker() {
        Cursor cursor = db.getAllExercises();
        int count = cursor.getCount();
        long[] ids = new long[count];
        String[] names = new String[count];
        String[] labels = new String[count];
        boolean[] checked = new boolean[count];
        int index = 0;
        while (cursor.moveToNext()) {
            ids[index] = cursor.getLong(cursor.getColumnIndexOrThrow("id"));
            names[index] = cursor.getString(cursor.getColumnIndexOrThrow("name"));
            labels[index] = names[index] + "  (" + cursor.getString(cursor.getColumnIndexOrThrow("muscle_group")) + ")";
            checked[index] = sessionExerciseIds.contains(ids[index]);
            index++;
        }
        cursor.close();

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.choose_exercises)
                .setMultiChoiceItems(labels, checked, (dialog, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton(R.string.add, (dialog, which) -> {
                    for (int i = 0; i < count; i++) {
                        if (checked[i] && !sessionExerciseIds.contains(ids[i])) {
                            sessionExerciseIds.add(ids[i]);
                            sessionExerciseNames.add(names[i]);
                        }
                    }
                    renderSession();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void startRestTimer(int seconds) {
        stopRestTimer();
        textRestTime.setTextColor(ContextCompat.getColor(requireContext(), R.color.accent));
        restTimer = new CountDownTimer(seconds * 1000L, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                textRestTime.setText(MainActivity.formatTimer((millisUntilFinished + 999) / 1000));
            }

            @Override
            public void onFinish() {
                textRestTime.setText(MainActivity.formatTimer(0));
                textRestTime.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
                Toast.makeText(requireContext(), R.string.rest_done, Toast.LENGTH_LONG).show();
                restTimer = null;
            }
        };
        restTimer.start();
    }

    private void stopRestTimer() {
        if (restTimer != null) {
            restTimer.cancel();
            restTimer = null;
        }
        if (textRestTime != null && getContext() != null) {
            textRestTime.setText(MainActivity.formatTimer(0));
            textRestTime.setTextColor(ContextCompat.getColor(getContext(), R.color.text_primary));
        }
    }

    private void confirmFinish() {
        if (db.getWorkoutSetCount(workoutId) == 0) {
            Toast.makeText(requireContext(), R.string.need_one_set, Toast.LENGTH_SHORT).show();
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.finish_title)
                .setMessage(R.string.finish_message)
                .setPositiveButton(R.string.finish, (dialog, which) -> {
                    long duration = (System.currentTimeMillis() - startTime) / 1000;
                    db.finishWorkout(workoutId, duration);
                    workoutId = -1;
                    sessionExerciseIds.clear();
                    sessionExerciseNames.clear();
                    showStartState();
                    Toast.makeText(requireContext(), R.string.workout_saved, Toast.LENGTH_LONG).show();
                    ((MainActivity) requireActivity()).openTab(R.id.nav_progress);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void confirmDiscard() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.discard_title)
                .setMessage(R.string.discard_message)
                .setPositiveButton(R.string.discard, (dialog, which) -> {
                    db.deleteWorkout(workoutId);
                    workoutId = -1;
                    sessionExerciseIds.clear();
                    sessionExerciseNames.clear();
                    showStartState();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
