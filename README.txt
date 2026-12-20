FitTrack - Fitness & Workout Tracker
====================================

DESCRIPTION
FitTrack is a simple Android app for tracking workouts, body weight and fitness
progress. All data is stored locally on the phone. No account or internet needed.

TECHNOLOGIES
- Android Studio
- Java (7 classes)
- XML layouts, Material Components (bottom navigation, buttons, dialogs)
- SQLite (local database)
- Min SDK 26 (Android 8.0), compile SDK 35

MAIN FEATURES
1. Home      - welcome message, current weight, workout count, weekly chart, recent workouts
2. Library   - 30 built-in exercises in 6 muscle groups, filters, add custom exercises
               (long-press a custom exercise to delete it)
3. Workout   - start a session, choose exercises, log sets/reps/kg, 30/60/90s rest timer,
               finish and save
4. Progress  - log body weight, weight trend chart, weight history, statistics,
               workout history (tap for details, long-press to delete)
5. Profile   - name, age, height, weight, fitness goal, BMI, clear/reset data

HOW TO OPEN
1. Unzip FitTrack_Delivery.zip.
2. Android Studio > File > Open > select the "FitTrack_Omar_Ben_Said" folder.
3. Wait for Gradle sync to finish (internet needed the first time to download
   Gradle and the libraries). Accept any suggested Gradle/AGP upgrade if prompted.

HOW TO RUN
1. Tools > Device Manager > create an emulator (e.g. Pixel, API 34).
2. Press the green Run button (Shift+F10).
3. To make an APK: Build > Build App Bundle(s) / APK(s) > Build APK(s).
   The file appears in app/build/outputs/apk/debug/.

DATABASE
File: fittrack.db, managed by DatabaseHelper.java (SQLiteOpenHelper).
Tables:
- profile       one row: name, age, height, weight, goal
- exercises     name, muscle_group, description, is_custom
- workouts      name, start_time, duration, finished
- workout_sets  workout_id, exercise_id, exercise_name, reps, weight
- weight_log    weight, date
Data is kept after closing the app. An unfinished workout is resumed on reopen.

PROJECT CLASSES
MainActivity, DatabaseHelper, HomeFragment, LibraryFragment,
WorkoutFragment, ProgressFragment, ProfileFragment
