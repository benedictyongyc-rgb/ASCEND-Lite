package com.example.ascendlite;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.content.ContentValues;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.net.Uri;
import android.provider.MediaStore;
import android.content.Intent;
import android.app.Activity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.bumptech.glide.Glide;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class HomeFragment extends Fragment {
    private DatabaseHelper dbHelper;
    private LinearLayout dailyTasksContainer, availableQuestsContainer;
    private TextView tvHomeName, tvHomeLevelRank, tvHomeStreak, tvTimer, tvNoQuests;
    private ImageView ivProfile;
    private CountDownTimer globalTimer;
    private MediaPlayer workoutMusic;

    private final ActivityResultLauncher<Intent> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri selectedImageUri = result.getData().getData();
                    if (selectedImageUri != null) {
                        try {
                            // Persist permission if needed, but for simplicity here we just store the path
                            String imagePath = selectedImageUri.toString();
                            SQLiteDatabase db = dbHelper.getWritableDatabase();
                            ContentValues cv = new ContentValues();
                            cv.put("profile_image", imagePath);
                            db.update("player", cv, "id=1", null);
                            
                            Glide.with(this).load(selectedImageUri).circleCrop().into(ivProfile);
                            if (getActivity() instanceof MainActivity) {
                                ((MainActivity) getActivity()).refreshTopBarData();
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }
            }
    );

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);
        dbHelper = new DatabaseHelper(getContext());

        tvHomeName = view.findViewById(R.id.tv_home_name);
        tvHomeLevelRank = view.findViewById(R.id.tv_home_level_rank);
        tvHomeStreak = view.findViewById(R.id.tv_home_streak);
        dailyTasksContainer = view.findViewById(R.id.daily_tasks_container);
        availableQuestsContainer = view.findViewById(R.id.available_quests_container);
        tvNoQuests = view.findViewById(R.id.tv_no_quests);
        tvTimer = view.findViewById(R.id.tv_system_countdown);
        ivProfile = view.findViewById(R.id.iv_home_profile);
        View btnSettings = view.findViewById(R.id.btn_settings);

        ivProfile.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            pickImageLauncher.launch(intent);
        });

        tvHomeStreak.setOnClickListener(v -> showStreakCalendarDialog());
        btnSettings.setOnClickListener(v -> showSettingsDialog());

        renderProfileData();
        renderDailyQuestsBox();
        startGlobalSystemTimer();

        return view;
    }

    @SuppressLint("SetTextI18n")
    private void renderProfileData() {
        PlayerProfile profile = dbHelper.getPlayerProfile();
        if (profile != null) {
            tvHomeName.setText(profile.name);
            tvHomeLevelRank.setText("Rank " + profile.rank + " | Level " + profile.level);
            tvHomeStreak.setText("🔥 " + profile.streak + " Days");
            
            if (profile.profileImage != null) {
                Glide.with(this).load(Uri.parse(profile.profileImage)).circleCrop().into(ivProfile);
            } else {
                ivProfile.setImageResource(R.drawable.rounded_account_circle_default_profile);
            }
        }
    }

    @SuppressLint("SetTextI18n")
    private void renderDailyQuestsBox() {
        dailyTasksContainer.removeAllViews();
        availableQuestsContainer.removeAllViews();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String today = sdf.format(Calendar.getInstance().getTime());

        // Quests with status 0 (Active) for today go to daily container
        Cursor cursor = db.rawQuery("SELECT * FROM quests WHERE status = 0 AND quest_date = ?", new String[]{today});
        if (cursor.getCount() == 0) {
            tvNoQuests.setVisibility(View.VISIBLE);
        } else {
            tvNoQuests.setVisibility(View.GONE);
            while (cursor.moveToNext()) {
                addQuestRow(cursor, dailyTasksContainer);
            }
        }
        cursor.close();

        // Unlimited quests (status 1)
        Cursor availCursor = db.rawQuery("SELECT * FROM quests WHERE status = 1", null);
        while (availCursor.moveToNext()) {
            addQuestRow(availCursor, availableQuestsContainer);
        }
        availCursor.close();
    }

    @SuppressLint("SetTextI18n")
    private void addQuestRow(Cursor cursor, LinearLayout container) {
        View taskRow = LayoutInflater.from(getContext()).inflate(R.layout.item_home_quest_row, container, false);
        TextView tvTaskName = taskRow.findViewById(R.id.tv_home_task_name);
        TextView tvTaskReps = taskRow.findViewById(R.id.tv_home_task_reps);
        Button btnStart = taskRow.findViewById(R.id.btn_task_start);

        int id = cursor.getInt(0);
        String name = cursor.getString(1);
        int assigned = cursor.getInt(3);
        int completed = cursor.getInt(4);

        tvTaskName.setText(name);
        tvTaskReps.setText("[" + completed + "/" + assigned + "]");

        btnStart.setOnClickListener(v -> openWorkoutExecutionScreen(id, name, assigned));
        container.addView(taskRow);
    }

    @SuppressLint("SetTextI18n")
    private void openWorkoutExecutionScreen(int questId, String name, int assigned) {
        Dialog exerciseDialog = new Dialog(requireContext(), android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        exerciseDialog.setContentView(R.layout.layout_active_workout_timer);

        TextView tvExerciseTitle = exerciseDialog.findViewById(R.id.tv_exercise_title);
        TextView tvActiveTimer = exerciseDialog.findViewById(R.id.tv_countdown_timer);
        Button btnReturn = exerciseDialog.findViewById(R.id.btn_return);
        Button btnComplete = exerciseDialog.findViewById(R.id.btn_complete_task);
        Button btnPause = exerciseDialog.findViewById(R.id.btn_pause);

        tvExerciseTitle.setText(name);

        final long[] remainingMillis = {10000}; // Default fallback
        final String[] difficulty = {"D"};
        SQLiteDatabase dbRead = dbHelper.getReadableDatabase();
        Cursor dCursor = dbRead.rawQuery("SELECT duration_sec, difficulty FROM quests WHERE id = ?", new String[]{String.valueOf(questId)});
        if (dCursor.moveToFirst()) {
            int dbDuration = dCursor.getInt(0);
            if (dbDuration > 0) remainingMillis[0] = dbDuration * 1000L;
            difficulty[0] = dCursor.getString(1);
        }
        dCursor.close();

        final CountDownTimer[] taskTimer = {null};
        final boolean[] isPaused = {false};
        final android.os.Vibrator vibrator = (android.os.Vibrator) requireContext().getSystemService(android.content.Context.VIBRATOR_SERVICE);

        // Pause lobby music
        if (getActivity() instanceof MainActivity) {
            MainActivity main = (MainActivity) getActivity();
            if (main.lobbyMusic != null && main.lobbyMusic.isPlaying()) {
                main.lobbyMusic.pause();
            }
        }

        // Start workout music based on difficulty
        int trackResId;
        switch (difficulty[0]) {
            case "E": trackResId = R.raw.gym_coffee; break;
            case "C": trackResId = R.raw.gym_energetic; break;
            case "D":
            default: trackResId = R.raw.gym_hiphop; break;
        }

        workoutMusic = MediaPlayer.create(getContext(), trackResId);
        if (workoutMusic != null) {
            workoutMusic.setLooping(true);
            workoutMusic.start();
        }

        btnComplete.setEnabled(false);
        btnComplete.setAlpha(0.5f);

        Runnable startTimer = () -> taskTimer[0] = new CountDownTimer(remainingMillis[0] + 1000, 1000) {
            MediaPlayer countdownPlayer;

            @Override
            public void onTick(long millisUntilFinished) {
                remainingMillis[0] = millisUntilFinished;
                long seconds = millisUntilFinished / 1000;
                tvActiveTimer.setText(String.valueOf(seconds));

                if (millisUntilFinished < 1000) {
                    remainingMillis[0] = 0;
                    tvActiveTimer.setText("0");
                    onFinish();
                    cancel();
                    return;
                }

                // Vibration logic: Last 10 seconds (10 to 1)
                if (seconds <= 10 && seconds >= 1) {
                    if (vibrator != null) {
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                            vibrator.vibrate(android.os.VibrationEffect.createOneShot(100, android.os.VibrationEffect.DEFAULT_AMPLITUDE));
                        } else {
                            vibrator.vibrate(100);
                        }
                    }
                }

                if (seconds == 10) {
                    countdownPlayer = MediaPlayer.create(getContext(), R.raw.ten_seconds_countdown);
                    if (countdownPlayer != null) countdownPlayer.start();
                }
            }

            @SuppressLint("SetTextI18n")
            @Override
            public void onFinish() {
                if (countdownPlayer != null) {
                    countdownPlayer.release();
                    countdownPlayer = null;
                }

                tvActiveTimer.setText("DONE!");
                btnComplete.setEnabled(true);
                btnComplete.setAlpha(1.0f);
                btnPause.setEnabled(false);

                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).applyStandardFeedback();
                }

                AlphaAnimation blink = new AlphaAnimation(0.0f, 1.0f);
                blink.setDuration(500);
                blink.setRepeatMode(Animation.REVERSE);
                blink.setRepeatCount(Animation.INFINITE);
                btnComplete.startAnimation(blink);
            }
        }.start();

        startTimer.run();

        btnPause.setOnClickListener(v -> {
            if (isPaused[0]) {
                // Resume
                isPaused[0] = false;
                btnPause.setText("PAUSE");
                if (workoutMusic != null) {
                    workoutMusic.start();
                    fadeVolumeIn(workoutMusic);
                }
                startTimer.run();
            } else {
                // Pause
                isPaused[0] = true;
                btnPause.setText("CONTINUE");
                if (taskTimer[0] != null) {
                    taskTimer[0].cancel();
                }
                if (workoutMusic != null && workoutMusic.isPlaying()) {
                    workoutMusic.pause();
                }
            }
        });

        btnComplete.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).applyStandardFeedback();
            }
            btnComplete.clearAnimation();
            if (taskTimer[0] != null) taskTimer[0].cancel();
            stopWorkoutMusic();

            if (getActivity() instanceof MainActivity) {
                MainActivity main = (MainActivity) getActivity();
                if (main.lobbyMusic != null) main.lobbyMusic.start();
            }

            MediaPlayer completePlayer = MediaPlayer.create(getContext(), R.raw.quest_completed);
            completePlayer.setOnCompletionListener(MediaPlayer::release);
            completePlayer.start();

            updateQuestProgress(questId, assigned, assigned);
            checkAndUpdateDailyStreakStatus();
            exerciseDialog.dismiss();
            renderDailyQuestsBox();
        });

        btnReturn.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                MainActivity main = (MainActivity) getActivity();
                main.applyStandardFeedback();
                if (main.lobbyMusic != null) main.lobbyMusic.start();
            }
            if (taskTimer[0] != null) taskTimer[0].cancel();
            stopWorkoutMusic();
            exerciseDialog.dismiss();
        });

        exerciseDialog.show();
    }

    private void fadeVolumeIn(MediaPlayer mp) {
        final float maxVolume = 1.0f; // Adjust based on settings if needed
        final int duration = 2000; // 2 seconds fade in
        final int interval = 100;
        final float volumeStep = maxVolume / ((float) duration / interval);

        final float[] currentVolume = {0.0f};
        mp.setVolume(0, 0);

        new CountDownTimer(duration, interval) {
            @Override
            public void onTick(long millisUntilFinished) {
                currentVolume[0] += volumeStep;
                if (currentVolume[0] > maxVolume) currentVolume[0] = maxVolume;
                mp.setVolume(currentVolume[0], currentVolume[0]);
            }

            @Override
            public void onFinish() {
                mp.setVolume(maxVolume, maxVolume);
            }
        }.start();
    }

    private void stopWorkoutMusic() {
        if (workoutMusic != null) {
            workoutMusic.stop();
            workoutMusic.release();
            workoutMusic = null;
        }
    }

    private void updateQuestProgress(int id, int newCompleted, int assigned) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        // Get quest info for reward calculation
        Cursor cursor = db.rawQuery("SELECT difficulty, score_reward, activity_name FROM quests WHERE id = ?", new String[]{String.valueOf(id)});
        String diff = "D";
        int reward = 0;
        String activityName = "Quest";
        if (cursor.moveToFirst()) {
            diff = cursor.getString(0);
            reward = cursor.getInt(1);
            activityName = cursor.getString(2);
        }
        cursor.close();

        // If reward wasn't set during creation, calculate it
        if (reward == 0) {
            switch (diff) {
                case "E": reward = 50; break;
                case "C": reward = 250; break;
                default: reward = 100;
            }
        }

        ContentValues cv = new ContentValues();
        cv.put("reps_completed", newCompleted);

        boolean isNewlyCompleted = false;
        if (newCompleted >= assigned) {
            cv.put("status", 1); // Move to achieved
            isNewlyCompleted = true;
        }
        db.update("quests", cv, "id=?", new String[]{String.valueOf(id)});

        if (isNewlyCompleted) {
            // Log performance
            ContentValues logCv = new ContentValues();
            logCv.put("date", new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Calendar.getInstance().getTime()));
            logCv.put("xp_gained", reward);
            logCv.put("reps_done", assigned);
            logCv.put("activity_name", activityName); // Corrected to use activityName
            db.insert("performance_logs", null, logCv);

            // Get profile before level update
            PlayerProfile currentProfile = dbHelper.getPlayerProfile();
            int oldLevel = currentProfile != null ? currentProfile.level : 1;

            // Update player XP
            db.execSQL("UPDATE player SET xp = xp + ? WHERE id = 1", new Object[]{reward});

            // Check for level up (simplified: 1000 XP per level)
            db.execSQL("UPDATE player SET level = (xp / 1000) + 1 WHERE id = 1");

            PlayerProfile updatedProfile = dbHelper.getPlayerProfile();
            if (updatedProfile != null && updatedProfile.level > oldLevel) {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).playLevelUpSound();
                }
            }

            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).refreshTopBarData();
            }
            renderProfileData();
        }
    }

    private void checkAndUpdateDailyStreakStatus() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String today = sdf.format(Calendar.getInstance().getTime());

        // Check if there are any active quests for today
        // A user succeeds if they complete all quests set for today.
        // If there were no quests, and they just completed one (the one that triggered this), they should succeed.
        
        Cursor cursor = db.rawQuery("SELECT status FROM quests WHERE quest_date = ? AND status != 2", new String[]{today});
        boolean allCompleted = true;
        boolean hadQuests = false;

        while (cursor.moveToNext()) {
            hadQuests = true;
            if (cursor.getInt(0) != 1) { // 1 is Achieved
                allCompleted = false;
                break;
            }
        }
        cursor.close();

        if (hadQuests && allCompleted) {
            // Check if we already marked success today to avoid redundant streak increments
            Cursor recordCursor = db.rawQuery("SELECT status FROM daily_records WHERE date = ?", new String[]{today});
            boolean alreadySuccess = false;
            if (recordCursor.moveToFirst()) {
                if (recordCursor.getInt(0) == 1) alreadySuccess = true;
            }
            recordCursor.close();

            if (!alreadySuccess) {
                db.execSQL("INSERT OR REPLACE INTO daily_records (date, status) VALUES (?, 1)", new Object[]{today});
                db.execSQL("UPDATE player SET streak = streak + 1, max_streak = MAX(max_streak, streak + 1) WHERE id = 1");
                
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).refreshTopBarData();
                }
                renderProfileData();
            }
        }
    }

    @SuppressLint("SetTextI18n")
    private void showStreakCalendarDialog() {
        Dialog calendarDialog = new Dialog(requireContext());
        calendarDialog.setContentView(R.layout.dialog_streak_details);
        Objects.requireNonNull(calendarDialog.getWindow()).setBackgroundDrawableResource(android.R.color.transparent);

        TextView tvMonth = calendarDialog.findViewById(R.id.tv_calendar_month);
        androidx.recyclerview.widget.RecyclerView rvCalendar = calendarDialog.findViewById(R.id.rv_calendar);
        View btnPrev = calendarDialog.findViewById(R.id.btn_prev_month);
        View btnNext = calendarDialog.findViewById(R.id.btn_next_month);

        Calendar displayCal = Calendar.getInstance();
        
        Runnable updateCalendar = () -> {
            SimpleDateFormat monthYearSdf = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
            tvMonth.setText(monthYearSdf.format(displayCal.getTime()).toUpperCase());

            // Prepare calendar data
            Calendar tempCal = (Calendar) displayCal.clone();
            tempCal.set(Calendar.DAY_OF_MONTH, 1);
            int firstDayOfWeek = tempCal.get(Calendar.DAY_OF_WEEK) - 1; // 0-indexed (Sun=0)
            int daysInMonth = tempCal.getActualMaximum(Calendar.DAY_OF_MONTH);

            List<CalendarDay> days = new ArrayList<>();
            // Add empty slots for days before the 1st
            for (int i = 0; i < firstDayOfWeek; i++) {
                days.add(null);
            }
            // Add actual days
            for (int i = 1; i <= daysInMonth; i++) {
                days.add(new CalendarDay(i, tempCal.get(Calendar.MONTH) + 1, tempCal.get(Calendar.YEAR)));
            }

            // Pre-calculate statuses to avoid DB queries during scroll
            java.util.Map<String, Integer> statusMap = new java.util.HashMap<>();
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            String start = String.format(Locale.getDefault(), "%04d-%02d-01", tempCal.get(Calendar.YEAR), tempCal.get(Calendar.MONTH) + 1);
            String end = String.format(Locale.getDefault(), "%04d-%02d-%02d", tempCal.get(Calendar.YEAR), tempCal.get(Calendar.MONTH) + 1, daysInMonth);
            Cursor cursor = db.rawQuery("SELECT date, status FROM daily_records WHERE date BETWEEN ? AND ?", new String[]{start, end});
            while (cursor.moveToNext()) {
                statusMap.put(cursor.getString(0), cursor.getInt(1));
            }
            cursor.close();

            rvCalendar.setAdapter(new CalendarAdapter(days, statusMap));
        };

        rvCalendar.setLayoutManager(new androidx.recyclerview.widget.GridLayoutManager(requireContext(), 7));
        updateCalendar.run();

        btnPrev.setOnClickListener(v -> {
            displayCal.add(Calendar.MONTH, -1);
            updateCalendar.run();
        });

        btnNext.setOnClickListener(v -> {
            displayCal.add(Calendar.MONTH, 1);
            updateCalendar.run();
        });

        calendarDialog.show();
    }

    private static class CalendarDay {
        int day;
        int month;
        int year;

        CalendarDay(int day, int month, int year) {
            this.day = day;
            this.month = month;
            this.year = year;
        }

        String toIsoDate() {
            return String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month, day);
        }
    }

    private static class CalendarAdapter extends androidx.recyclerview.widget.RecyclerView.Adapter<CalendarAdapter.ViewHolder> {
        private final List<CalendarDay> days;
        private final java.util.Map<String, Integer> statusMap;

        CalendarAdapter(List<CalendarDay> days, java.util.Map<String, Integer> statusMap) {
            this.days = days;
            this.statusMap = statusMap;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_calendar_day, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            CalendarDay day = days.get(position);
            if (day == null) {
                holder.tvDay.setText("");
                holder.tvDay.setBackground(null);
            } else {
                holder.tvDay.setText(String.valueOf(day.day));
                
                Integer status = statusMap.get(day.toIsoDate());
                if (status != null) {
                    if (status == 1) { // Success
                        holder.tvDay.setBackgroundResource(R.drawable.bg_calendar_success);
                        holder.tvDay.setTextColor(android.graphics.Color.BLACK);
                    } else if (status == -1) { // Failed
                        holder.tvDay.setBackgroundResource(R.drawable.bg_calendar_failed);
                        holder.tvDay.setTextColor(android.graphics.Color.WHITE);
                    } else {
                        holder.tvDay.setBackground(null);
                        holder.tvDay.setTextColor(android.graphics.Color.WHITE);
                    }
                } else {
                    holder.tvDay.setBackground(null);
                    holder.tvDay.setTextColor(android.graphics.Color.WHITE);
                }
            }
        }

        @Override
        public int getItemCount() {
            return days.size();
        }

        static class ViewHolder extends androidx.recyclerview.widget.RecyclerView.ViewHolder {
            TextView tvDay;

            ViewHolder(View itemView) {
                super(itemView);
                tvDay = itemView.findViewById(R.id.tv_day);
            }
        }
    }

    private void showSettingsDialog() {
        Dialog settingsDialog = new Dialog(requireContext());
        settingsDialog.setContentView(R.layout.dialog_settings);
        Objects.requireNonNull(settingsDialog.getWindow()).setBackgroundDrawableResource(android.R.color.transparent);

        android.widget.SeekBar seekVolume = settingsDialog.findViewById(R.id.seek_music_volume);
        androidx.appcompat.widget.SwitchCompat switchNotif = settingsDialog.findViewById(R.id.switch_notifications);
        Button btnSave = settingsDialog.findViewById(R.id.btn_save_settings);

        PlayerProfile profile = dbHelper.getPlayerProfile();
        if (profile != null) {
            seekVolume.setProgress(profile.musicVolume);
            switchNotif.setChecked(profile.notificationsEnabled);
        }

        btnSave.setOnClickListener(v -> {
            int volume = seekVolume.getProgress();
            boolean notifEnabled = switchNotif.isChecked();

            SQLiteDatabase db = dbHelper.getWritableDatabase();
            ContentValues cv = new ContentValues();
            cv.put("music_vol", volume);
            cv.put("notifications", notifEnabled ? 1 : 0);
            db.update("player", cv, "id=1", null);

            if (getActivity() instanceof MainActivity) {
                MainActivity main = (MainActivity) getActivity();
                main.applyStandardFeedback();
                main.updateLobbyVolume();
            }
            settingsDialog.dismiss();
        });

        settingsDialog.show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (globalTimer != null) globalTimer.cancel();
    }

    private void startGlobalSystemTimer() {
        if (globalTimer != null) globalTimer.cancel();

        Calendar now = Calendar.getInstance();
        Calendar midnight = Calendar.getInstance();
        midnight.add(Calendar.DAY_OF_YEAR, 1);
        midnight.set(Calendar.HOUR_OF_DAY, 0);
        midnight.set(Calendar.MINUTE, 0);
        midnight.set(Calendar.SECOND, 0);
        midnight.set(Calendar.MILLISECOND, 0);

        long millisUntilMidnight = midnight.getTimeInMillis() - now.getTimeInMillis();

        globalTimer = new CountDownTimer(millisUntilMidnight, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                int h = (int) (millisUntilFinished / 3600000);
                int m = (int) (millisUntilFinished / 60000) % 60;
                int s = (int) (millisUntilFinished / 1000) % 60;
                tvTimer.setText(String.format(Locale.getDefault(), "%02d:%02d:%02d", h, m, s));
            }

            @Override
            public void onFinish() {
                renderDailyQuestsBox();
                startGlobalSystemTimer();
            }
        }.start();
    }

}