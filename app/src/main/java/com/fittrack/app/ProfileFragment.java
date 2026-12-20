package com.fittrack.app;

import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Locale;

public class ProfileFragment extends Fragment {

    private DatabaseHelper db;
    private String[] goals;
    private EditText editName;
    private EditText editAge;
    private EditText editHeight;
    private EditText editWeight;
    private Spinner spinnerGoal;
    private TextView textAvatar;
    private TextView textProfileName;
    private TextView textProfileGoal;
    private TextView textBmi;
    private TextView textBmiCategory;
    private TextView textBmiHint;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = new DatabaseHelper(requireContext());
        goals = getResources().getStringArray(R.array.fitness_goals);

        editName = view.findViewById(R.id.edit_name);
        editAge = view.findViewById(R.id.edit_age);
        editHeight = view.findViewById(R.id.edit_height);
        editWeight = view.findViewById(R.id.edit_weight);
        spinnerGoal = view.findViewById(R.id.spinner_goal);
        textAvatar = view.findViewById(R.id.text_avatar);
        textProfileName = view.findViewById(R.id.text_profile_name);
        textProfileGoal = view.findViewById(R.id.text_profile_goal);
        textBmi = view.findViewById(R.id.text_bmi);
        textBmiCategory = view.findViewById(R.id.text_bmi_category);
        textBmiHint = view.findViewById(R.id.text_bmi_hint);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), R.layout.spinner_item, goals);
        adapter.setDropDownViewResource(R.layout.spinner_item);
        spinnerGoal.setAdapter(adapter);

        Button saveButton = view.findViewById(R.id.btn_save_profile);
        Button clearButton = view.findViewById(R.id.btn_clear_history);
        Button resetButton = view.findViewById(R.id.btn_reset_data);

        saveButton.setOnClickListener(v -> saveProfile());
        clearButton.setOnClickListener(v -> confirmAction(R.string.clear_history_message, () -> {
            db.clearWorkoutHistory();
            Toast.makeText(requireContext(), R.string.history_cleared, Toast.LENGTH_SHORT).show();
        }));
        resetButton.setOnClickListener(v -> confirmAction(R.string.reset_data_message, () -> {
            db.resetAllData();
            Toast.makeText(requireContext(), R.string.data_reset, Toast.LENGTH_SHORT).show();
            loadProfile();
        }));

        loadProfile();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden && db != null) {
            loadProfile();
        }
    }

    private void loadProfile() {
        Cursor cursor = db.getProfile();
        if (cursor.moveToFirst()) {
            String name = cursor.getString(cursor.getColumnIndexOrThrow("name"));
            int age = cursor.getInt(cursor.getColumnIndexOrThrow("age"));
            double height = cursor.getDouble(cursor.getColumnIndexOrThrow("height"));
            double weight = cursor.getDouble(cursor.getColumnIndexOrThrow("weight"));
            String goal = cursor.getString(cursor.getColumnIndexOrThrow("goal"));

            editName.setText(name);
            editAge.setText(age > 0 ? String.valueOf(age) : "");
            editHeight.setText(height > 0 ? MainActivity.formatWeight(height) : "");
            editWeight.setText(weight > 0 ? MainActivity.formatWeight(weight) : "");
            for (int i = 0; i < goals.length; i++) {
                if (goals[i].equals(goal)) {
                    spinnerGoal.setSelection(i);
                }
            }
            showHeader(name, goal);
            showBmi(height, weight);
        }
        cursor.close();
    }

    private void showHeader(String name, String goal) {
        if (name == null || name.isEmpty()) {
            textAvatar.setText("?");
            textProfileName.setText(R.string.your_name);
        } else {
            textAvatar.setText(name.substring(0, 1).toUpperCase());
            textProfileName.setText(name);
        }
        textProfileGoal.setText(getString(R.string.goal_label, goal));
    }

    private void showBmi(double height, double weight) {
        if (height <= 0 || weight <= 0) {
            textBmi.setText("--");
            textBmiCategory.setVisibility(View.GONE);
            textBmiHint.setVisibility(View.VISIBLE);
            return;
        }
        double meters = height / 100.0;
        double bmi = weight / (meters * meters);
        String category;
        if (bmi < 18.5) {
            category = "Underweight";
        } else if (bmi < 25) {
            category = "Healthy";
        } else if (bmi < 30) {
            category = "Overweight";
        } else {
            category = "Obese";
        }
        textBmi.setText(String.format(Locale.US, "%.1f", bmi));
        textBmiCategory.setText(category);
        textBmiCategory.setVisibility(View.VISIBLE);
        textBmiHint.setVisibility(View.GONE);
    }

    private void saveProfile() {
        String name = editName.getText().toString().trim();
        if (name.isEmpty()) {
            editName.setError(getString(R.string.enter_name));
            return;
        }
        int age = (int) Math.max(0, MainActivity.parseNumber(editAge.getText().toString()));
        double height = Math.max(0, MainActivity.parseNumber(editHeight.getText().toString()));
        double weight = Math.max(0, MainActivity.parseNumber(editWeight.getText().toString()));
        String goal = spinnerGoal.getSelectedItem().toString();

        if (weight <= 0) {
            weight = db.getCurrentWeight();
        } else if (weight != db.getCurrentWeight()) {
            db.addWeight(weight);
        }
        db.saveProfile(name, age, height, weight, goal);

        Toast.makeText(requireContext(), R.string.profile_saved, Toast.LENGTH_SHORT).show();
        showHeader(name, goal);
        showBmi(height, weight);
    }

    private void confirmAction(int messageId, Runnable action) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.confirm_title)
                .setMessage(messageId)
                .setPositiveButton(R.string.delete, (dialog, which) -> action.run())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
