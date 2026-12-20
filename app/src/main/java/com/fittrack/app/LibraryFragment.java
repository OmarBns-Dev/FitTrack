package com.fittrack.app;

import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class LibraryFragment extends Fragment {

    private static final String ALL = "All";

    private DatabaseHelper db;
    private String[] muscleGroups;
    private String selectedGroup = ALL;
    private LinearLayout layoutFilters;
    private LinearLayout layoutExerciseList;
    private TextView textCount;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_library, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = new DatabaseHelper(requireContext());
        muscleGroups = getResources().getStringArray(R.array.muscle_groups);

        layoutFilters = view.findViewById(R.id.layout_filters);
        layoutExerciseList = view.findViewById(R.id.layout_exercise_list);
        textCount = view.findViewById(R.id.text_library_count);

        Button addButton = view.findViewById(R.id.btn_add_custom);
        addButton.setOnClickListener(v -> showAddExerciseDialog());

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
        textCount.setText(getString(R.string.library_count, db.getExerciseCount()));
        showFilters();
        showExercises();
    }

    private void showFilters() {
        layoutFilters.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        String[] filters = new String[muscleGroups.length + 1];
        filters[0] = ALL;
        System.arraycopy(muscleGroups, 0, filters, 1, muscleGroups.length);

        for (String filter : filters) {
            TextView chip = (TextView) inflater.inflate(R.layout.item_filter, layoutFilters, false);
            chip.setText(filter);
            if (filter.equals(selectedGroup)) {
                chip.setBackgroundResource(R.drawable.bg_chip_selected);
                chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.on_accent));
            }
            chip.setOnClickListener(v -> {
                selectedGroup = filter;
                showFilters();
                showExercises();
            });
            layoutFilters.addView(chip);
        }
    }

    private void showExercises() {
        layoutExerciseList.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());

        for (String group : muscleGroups) {
            if (!selectedGroup.equals(ALL) && !selectedGroup.equals(group)) {
                continue;
            }
            TextView header = (TextView) inflater.inflate(R.layout.item_header, layoutExerciseList, false);
            header.setText(group);
            layoutExerciseList.addView(header);

            Cursor cursor = db.getExercisesByGroup(group);
            while (cursor.moveToNext()) {
                layoutExerciseList.addView(createExerciseItem(inflater, cursor));
            }
            if (cursor.getCount() == 0) {
                TextView empty = new TextView(requireContext());
                empty.setText(R.string.no_exercises);
                empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
                layoutExerciseList.addView(empty);
            }
            cursor.close();
        }
    }

    private View createExerciseItem(LayoutInflater inflater, Cursor cursor) {
        View item = inflater.inflate(R.layout.item_exercise, layoutExerciseList, false);
        long id = cursor.getLong(cursor.getColumnIndexOrThrow("id"));
        String name = cursor.getString(cursor.getColumnIndexOrThrow("name"));
        String group = cursor.getString(cursor.getColumnIndexOrThrow("muscle_group"));
        String description = cursor.getString(cursor.getColumnIndexOrThrow("description"));
        boolean isCustom = cursor.getInt(cursor.getColumnIndexOrThrow("is_custom")) == 1;

        TextView initial = item.findViewById(R.id.text_exercise_initial);
        TextView nameText = item.findViewById(R.id.text_exercise_name);
        TextView groupText = item.findViewById(R.id.text_exercise_group);
        TextView descriptionText = item.findViewById(R.id.text_exercise_description);
        TextView customBadge = item.findViewById(R.id.text_exercise_custom);

        initial.setText(name.substring(0, 1).toUpperCase());
        nameText.setText(name);
        groupText.setText(group);
        descriptionText.setText(description);
        descriptionText.setVisibility(description == null || description.isEmpty() ? View.GONE : View.VISIBLE);

        if (isCustom) {
            customBadge.setVisibility(View.VISIBLE);
            item.setOnLongClickListener(v -> {
                confirmDeleteExercise(id, name);
                return true;
            });
        }
        return item;
    }

    private void showAddExerciseDialog() {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_exercise, null);
        EditText nameInput = dialogView.findViewById(R.id.edit_exercise_name);
        EditText descriptionInput = dialogView.findViewById(R.id.edit_exercise_description);
        Spinner groupSpinner = dialogView.findViewById(R.id.spinner_muscle_group);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), R.layout.spinner_item, muscleGroups);
        adapter.setDropDownViewResource(R.layout.spinner_item);
        groupSpinner.setAdapter(adapter);
        for (int i = 0; i < muscleGroups.length; i++) {
            if (muscleGroups[i].equals(selectedGroup)) {
                groupSpinner.setSelection(i);
            }
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.add_exercise_title)
                .setView(dialogView)
                .setPositiveButton(R.string.add, null)
                .setNegativeButton(R.string.cancel, null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = nameInput.getText().toString().trim();
            if (name.isEmpty()) {
                nameInput.setError(getString(R.string.enter_exercise_name));
                return;
            }
            String group = groupSpinner.getSelectedItem().toString();
            String description = descriptionInput.getText().toString().trim();
            db.addExercise(name, group, description);
            Toast.makeText(requireContext(), R.string.exercise_added, Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            refresh();
        }));
        dialog.show();
    }

    private void confirmDeleteExercise(long exerciseId, String name) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_exercise_title)
                .setMessage(getString(R.string.delete_exercise_message, name))
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    db.deleteExercise(exerciseId);
                    Toast.makeText(requireContext(), R.string.exercise_deleted, Toast.LENGTH_SHORT).show();
                    refresh();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
