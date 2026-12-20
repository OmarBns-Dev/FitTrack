package com.fittrack.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.Calendar;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "fittrack.db";
    private static final int DATABASE_VERSION = 1;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE profile (id INTEGER PRIMARY KEY, name TEXT, age INTEGER, height REAL, weight REAL, goal TEXT)");
        db.execSQL("CREATE TABLE exercises (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, muscle_group TEXT NOT NULL, description TEXT, is_custom INTEGER DEFAULT 0)");
        db.execSQL("CREATE TABLE workouts (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, start_time INTEGER, duration INTEGER DEFAULT 0, finished INTEGER DEFAULT 0)");
        db.execSQL("CREATE TABLE workout_sets (id INTEGER PRIMARY KEY AUTOINCREMENT, workout_id INTEGER, exercise_id INTEGER, exercise_name TEXT, reps INTEGER, weight REAL)");
        db.execSQL("CREATE TABLE weight_log (id INTEGER PRIMARY KEY AUTOINCREMENT, weight REAL, date INTEGER)");
        insertDefaultProfile(db);
        insertDefaultExercises(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS profile");
        db.execSQL("DROP TABLE IF EXISTS exercises");
        db.execSQL("DROP TABLE IF EXISTS workouts");
        db.execSQL("DROP TABLE IF EXISTS workout_sets");
        db.execSQL("DROP TABLE IF EXISTS weight_log");
        onCreate(db);
    }

    private void insertDefaultProfile(SQLiteDatabase db) {
        ContentValues values = new ContentValues();
        values.put("id", 1);
        values.put("name", "");
        values.put("age", 0);
        values.put("height", 0);
        values.put("weight", 0);
        values.put("goal", "Stay Fit");
        db.insert("profile", null, values);
    }

    private void insertDefaultExercises(SQLiteDatabase db) {
        String[][] exercises = {
                {"Bench Press", "Chest", "Lie on a flat bench and press the barbell up from your chest until your arms are straight."},
                {"Incline Dumbbell Press", "Chest", "Press dumbbells up on an inclined bench to target the upper chest."},
                {"Push-Up", "Chest", "Keep your body straight and lower your chest to the floor, then push back up."},
                {"Chest Fly", "Chest", "Open your arms wide with dumbbells and bring them together over your chest."},
                {"Cable Crossover", "Chest", "Pull the cable handles down and across your body while squeezing the chest."},
                {"Pull-Up", "Back", "Hang from a bar and pull your chin above it, then lower slowly."},
                {"Bent-Over Row", "Back", "Hinge at the hips and row the barbell towards your lower chest."},
                {"Lat Pulldown", "Back", "Pull the bar down to your upper chest while keeping your back straight."},
                {"Seated Cable Row", "Back", "Sit tall and pull the handle to your stomach, squeezing your shoulder blades."},
                {"Deadlift", "Back", "Lift the barbell from the floor by driving through your legs with a flat back."},
                {"Squat", "Legs", "With the bar on your back, bend your knees and hips until your thighs are parallel to the floor."},
                {"Lunges", "Legs", "Step forward and lower your back knee towards the floor, then push back up."},
                {"Leg Press", "Legs", "Push the platform away with your feet, then lower it with control."},
                {"Romanian Deadlift", "Legs", "Lower the bar along your legs with slightly bent knees to stretch the hamstrings."},
                {"Calf Raise", "Legs", "Rise onto your toes as high as possible, then lower your heels slowly."},
                {"Overhead Press", "Shoulders", "Press the barbell from your shoulders to above your head while standing tall."},
                {"Lateral Raise", "Shoulders", "Raise dumbbells out to the sides until your arms are level with your shoulders."},
                {"Front Raise", "Shoulders", "Lift dumbbells in front of you to shoulder height with straight arms."},
                {"Rear Delt Fly", "Shoulders", "Bend forward and raise dumbbells out to the sides to work the back of the shoulders."},
                {"Arnold Press", "Shoulders", "Rotate your palms outward as you press the dumbbells overhead."},
                {"Barbell Curl", "Arms", "Curl the barbell up towards your shoulders while keeping your elbows still."},
                {"Hammer Curl", "Arms", "Curl dumbbells with your palms facing each other to work biceps and forearms."},
                {"Triceps Pushdown", "Arms", "Push the cable bar down until your arms are straight, keeping elbows at your sides."},
                {"Skull Crusher", "Arms", "Lying on a bench, lower the bar to your forehead by bending the elbows, then extend."},
                {"Dips", "Arms", "Lower your body between parallel bars and push back up using your triceps."},
                {"Crunches", "Abs", "Lie on your back and curl your shoulders towards your hips."},
                {"Plank", "Abs", "Hold your body in a straight line on your forearms and toes. Count each second as a rep."},
                {"Leg Raise", "Abs", "Lie flat and raise your straight legs to 90 degrees, then lower slowly."},
                {"Russian Twist", "Abs", "Sit with your feet raised and rotate your torso from side to side."},
                {"Mountain Climbers", "Abs", "From a push-up position, drive your knees towards your chest one at a time."}
        };
        for (String[] exercise : exercises) {
            ContentValues values = new ContentValues();
            values.put("name", exercise[0]);
            values.put("muscle_group", exercise[1]);
            values.put("description", exercise[2]);
            values.put("is_custom", 0);
            db.insert("exercises", null, values);
        }
    }

    private double querySingleNumber(String sql, String[] args) {
        Cursor cursor = getReadableDatabase().rawQuery(sql, args);
        double result = 0;
        if (cursor.moveToFirst() && !cursor.isNull(0)) {
            result = cursor.getDouble(0);
        }
        cursor.close();
        return result;
    }

    public Cursor getProfile() {
        return getReadableDatabase().rawQuery("SELECT * FROM profile WHERE id = 1", null);
    }

    public String getUserName() {
        Cursor cursor = getProfile();
        String name = "";
        if (cursor.moveToFirst()) {
            name = cursor.getString(cursor.getColumnIndexOrThrow("name"));
        }
        cursor.close();
        return name == null ? "" : name;
    }

    public String getGoal() {
        Cursor cursor = getProfile();
        String goal = "";
        if (cursor.moveToFirst()) {
            goal = cursor.getString(cursor.getColumnIndexOrThrow("goal"));
        }
        cursor.close();
        return goal == null ? "" : goal;
    }

    public double getCurrentWeight() {
        return querySingleNumber("SELECT weight FROM profile WHERE id = 1", null);
    }

    public void saveProfile(String name, int age, double height, double weight, String goal) {
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("age", age);
        values.put("height", height);
        values.put("weight", weight);
        values.put("goal", goal);
        getWritableDatabase().update("profile", values, "id = 1", null);
    }

    public Cursor getExercisesByGroup(String muscleGroup) {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM exercises WHERE muscle_group = ? ORDER BY is_custom, name",
                new String[]{muscleGroup});
    }

    public Cursor getAllExercises() {
        return getReadableDatabase().rawQuery("SELECT * FROM exercises ORDER BY name", null);
    }

    public int getExerciseCount() {
        return (int) querySingleNumber("SELECT COUNT(*) FROM exercises", null);
    }

    public void addExercise(String name, String muscleGroup, String description) {
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("muscle_group", muscleGroup);
        values.put("description", description);
        values.put("is_custom", 1);
        getWritableDatabase().insert("exercises", null, values);
    }

    public void deleteExercise(long exerciseId) {
        getWritableDatabase().delete("exercises", "id = ?", new String[]{String.valueOf(exerciseId)});
    }

    public long startWorkout(String name, long startTime) {
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("start_time", startTime);
        values.put("duration", 0);
        values.put("finished", 0);
        return getWritableDatabase().insert("workouts", null, values);
    }

    public Cursor getActiveWorkout() {
        return getReadableDatabase().rawQuery("SELECT * FROM workouts WHERE finished = 0 ORDER BY id DESC LIMIT 1", null);
    }

    public void finishWorkout(long workoutId, long durationSeconds) {
        ContentValues values = new ContentValues();
        values.put("duration", durationSeconds);
        values.put("finished", 1);
        getWritableDatabase().update("workouts", values, "id = ?", new String[]{String.valueOf(workoutId)});
    }

    public void deleteWorkout(long workoutId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("workout_sets", "workout_id = ?", new String[]{String.valueOf(workoutId)});
        db.delete("workouts", "id = ?", new String[]{String.valueOf(workoutId)});
    }

    public void addSet(long workoutId, long exerciseId, String exerciseName, int reps, double weight) {
        ContentValues values = new ContentValues();
        values.put("workout_id", workoutId);
        values.put("exercise_id", exerciseId);
        values.put("exercise_name", exerciseName);
        values.put("reps", reps);
        values.put("weight", weight);
        getWritableDatabase().insert("workout_sets", null, values);
    }

    public void deleteSet(long setId) {
        getWritableDatabase().delete("workout_sets", "id = ?", new String[]{String.valueOf(setId)});
    }

    public void deleteExerciseSets(long workoutId, long exerciseId) {
        getWritableDatabase().delete("workout_sets", "workout_id = ? AND exercise_id = ?",
                new String[]{String.valueOf(workoutId), String.valueOf(exerciseId)});
    }

    public Cursor getExerciseSets(long workoutId, long exerciseId) {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM workout_sets WHERE workout_id = ? AND exercise_id = ? ORDER BY id",
                new String[]{String.valueOf(workoutId), String.valueOf(exerciseId)});
    }

    public Cursor getWorkoutSets(long workoutId) {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM workout_sets WHERE workout_id = ? ORDER BY id",
                new String[]{String.valueOf(workoutId)});
    }

    public Cursor getWorkoutExercises(long workoutId) {
        return getReadableDatabase().rawQuery(
                "SELECT exercise_id, exercise_name, MIN(id) AS first_id FROM workout_sets WHERE workout_id = ? GROUP BY exercise_id ORDER BY first_id",
                new String[]{String.valueOf(workoutId)});
    }

    public int getWorkoutSetCount(long workoutId) {
        return (int) querySingleNumber("SELECT COUNT(*) FROM workout_sets WHERE workout_id = ?",
                new String[]{String.valueOf(workoutId)});
    }

    public double getWorkoutVolume(long workoutId) {
        return querySingleNumber("SELECT SUM(reps * weight) FROM workout_sets WHERE workout_id = ?",
                new String[]{String.valueOf(workoutId)});
    }

    public Cursor getWorkoutHistory(int limit) {
        return getReadableDatabase().rawQuery(
                "SELECT w.id, w.name, w.start_time, w.duration, "
                        + "COUNT(s.id) AS set_count, "
                        + "COUNT(DISTINCT s.exercise_id) AS exercise_count, "
                        + "IFNULL(SUM(s.reps * s.weight), 0) AS volume "
                        + "FROM workouts w LEFT JOIN workout_sets s ON s.workout_id = w.id "
                        + "WHERE w.finished = 1 GROUP BY w.id ORDER BY w.start_time DESC LIMIT " + limit, null);
    }

    public int getWorkoutCount() {
        return (int) querySingleNumber("SELECT COUNT(*) FROM workouts WHERE finished = 1", null);
    }

    public int getWorkoutCountSince(long startTime) {
        return (int) querySingleNumber("SELECT COUNT(*) FROM workouts WHERE finished = 1 AND start_time >= ?",
                new String[]{String.valueOf(startTime)});
    }

    public long getTotalDuration() {
        return (long) querySingleNumber("SELECT SUM(duration) FROM workouts WHERE finished = 1", null);
    }

    public double getTotalVolume() {
        return querySingleNumber(
                "SELECT SUM(s.reps * s.weight) FROM workout_sets s JOIN workouts w ON s.workout_id = w.id WHERE w.finished = 1", null);
    }

    public int[] getWeeklyMinutes(long weekStart) {
        int[] minutes = new int[7];
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT start_time, duration FROM workouts WHERE finished = 1 AND start_time >= ?",
                new String[]{String.valueOf(weekStart)});
        Calendar calendar = Calendar.getInstance();
        while (cursor.moveToNext()) {
            calendar.setTimeInMillis(cursor.getLong(0));
            int dayIndex = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7;
            minutes[dayIndex] += (int) ((cursor.getLong(1) + 59) / 60);
        }
        cursor.close();
        return minutes;
    }

    public void addWeight(double weight) {
        ContentValues values = new ContentValues();
        values.put("weight", weight);
        values.put("date", System.currentTimeMillis());
        getWritableDatabase().insert("weight_log", null, values);
        updateProfileWeight(weight);
    }

    public void deleteWeight(long weightId) {
        getWritableDatabase().delete("weight_log", "id = ?", new String[]{String.valueOf(weightId)});
        double latest = querySingleNumber("SELECT weight FROM weight_log ORDER BY date DESC LIMIT 1", null);
        if (latest > 0) {
            updateProfileWeight(latest);
        }
    }

    private void updateProfileWeight(double weight) {
        ContentValues values = new ContentValues();
        values.put("weight", weight);
        getWritableDatabase().update("profile", values, "id = 1", null);
    }

    public Cursor getWeightHistory() {
        return getReadableDatabase().rawQuery("SELECT * FROM weight_log ORDER BY date DESC", null);
    }

    public double getFirstWeight() {
        return querySingleNumber("SELECT weight FROM weight_log ORDER BY date ASC LIMIT 1", null);
    }

    public double getLatestWeight() {
        return querySingleNumber("SELECT weight FROM weight_log ORDER BY date DESC LIMIT 1", null);
    }

    public void clearWorkoutHistory() {
        SQLiteDatabase db = getWritableDatabase();
        db.execSQL("DELETE FROM workout_sets WHERE workout_id IN (SELECT id FROM workouts WHERE finished = 1)");
        db.execSQL("DELETE FROM workouts WHERE finished = 1");
    }

    public void resetAllData() {
        SQLiteDatabase db = getWritableDatabase();
        db.execSQL("DELETE FROM workout_sets");
        db.execSQL("DELETE FROM workouts");
        db.execSQL("DELETE FROM weight_log");
        db.execSQL("DELETE FROM exercises WHERE is_custom = 1");
        db.execSQL("DELETE FROM profile");
        insertDefaultProfile(db);
    }
}
