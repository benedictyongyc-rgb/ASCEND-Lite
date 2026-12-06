package com.example.ascendlite;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.content.Context;
import android.os.CountDownTimer;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.app.Dialog;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;

import java.util.Objects;
import java.text.SimpleDateFormat;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Calendar;
import java.util.Locale;
import java.util.ArrayList;
import java.util.List;

public class QuestFragment extends Fragment {
    private DatabaseHelper dbHelper;
    private QuestAdapter questAdapter;
    private final List<Quest> questList = new ArrayList<>();
    private TextView tvQuestViewTitle;
    private TextView tvRefreshTimer;
    private TextView tvCurrentDate;
    private TextView btnUpcoming;
    private MaterialButton btnAll, btnDaily, btnWeekly;
    private CountDownTimer refreshTimer;

    // Filter states: 0 = Active, 1 = Completed, 2 = Trashed
    private int currentStatusFilter = 0;
    // Date filter: "DAILY", "WEEKLY", "ALL", "UPCOMING"
    private String currentDateFilter = "DAILY";

    @SuppressLint("MissingInflatedId")
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_quest, container, false);
        dbHelper = new DatabaseHelper(getContext());

        RecyclerView recyclerView = view.findViewById(R.id.quests_recycler_view);
        tvQuestViewTitle = view.findViewById(R.id.tv_quest_view_title);
        tvRefreshTimer = view.findViewById(R.id.tv_refresh_timer);
        tvCurrentDate = view.findViewById(R.id.tv_current_date);
        btnUpcoming = view.findViewById(R.id.btn_upcoming_quests);

        btnAll = view.findViewById(R.id.btn_all_quests);
        btnDaily = view.findViewById(R.id.btn_daily_quests);
        btnWeekly = view.findViewById(R.id.btn_weekly_quests);

        ImageButton btnStar = view.findViewById(R.id.btn_archive_star);
        ImageButton btnTrash = view.findViewById(R.id.btn_trash_bin);
        ImageButton btnAdd = view.findViewById(R.id.btnAddQuestLayout);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        questAdapter = new QuestAdapter(questList, this::showEditQuestDialog, this::handleItemLongPressAction, this::showQuestOptionsMenu);
        recyclerView.setAdapter(questAdapter);

        // Date Filter Listeners
        btnAll.setOnClickListener(v -> setDateFilter("ALL"));
        btnDaily.setOnClickListener(v -> setDateFilter("DAILY"));
        btnWeekly.setOnClickListener(v -> setDateFilter("WEEKLY"));
        btnUpcoming.setOnClickListener(v -> setDateFilter("UPCOMING"));

        // Status Filter Links
        btnStar.setOnClickListener(v -> toggleStatusFilter(1));
        btnTrash.setOnClickListener(v -> toggleStatusFilter(2));
        btnAdd.setOnClickListener(v -> initQuestCreationOverlay());

        loadFilteredQuests();
        startMidnightTimer();
        return view;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (refreshTimer != null) refreshTimer.cancel();
    }

    private void startMidnightTimer() {
        if (refreshTimer != null) refreshTimer.cancel();

        updateCurrentDateDisplay();

        Calendar now = Calendar.getInstance();
        Calendar midnight = Calendar.getInstance();
        midnight.add(Calendar.DAY_OF_YEAR, 1);
        midnight.set(Calendar.HOUR_OF_DAY, 0);
        midnight.set(Calendar.MINUTE, 0);
        midnight.set(Calendar.SECOND, 0);
        midnight.set(Calendar.MILLISECOND, 0);

        long millisUntilMidnight = midnight.getTimeInMillis() - now.getTimeInMillis();

        refreshTimer = new CountDownTimer(millisUntilMidnight, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                int h = (int) (millisUntilFinished / 3600000);
                int m = (int) (millisUntilFinished / 60000) % 60;
                int s = (int) (millisUntilFinished / 1000) % 60;
                tvRefreshTimer.setText(String.format(Locale.getDefault(), "%02d:%02d:%02d", h, m, s));
            }

            @Override
            public void onFinish() {
                updateCurrentDateDisplay();
                loadFilteredQuests();
                startMidnightTimer();
            }
        }.start();
    }

    private void updateCurrentDateDisplay() {
        if (tvCurrentDate != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy.MM.dd", Locale.getDefault());
            SimpleDateFormat daySdf = new SimpleDateFormat("EEE", Locale.getDefault());
            Calendar cal = Calendar.getInstance();
            String formattedDate = String.format("%s (%s)", sdf.format(cal.getTime()), daySdf.format(cal.getTime()).toUpperCase());
            tvCurrentDate.setText(formattedDate);
        }
    }

    private void setDateFilter(String filter) {
        currentDateFilter = filter;
        currentStatusFilter = 0; // Reset to active when changing date filters
        updateNavUI();
        loadFilteredQuests();
    }

    @SuppressLint("SetTextI18n")
    private void updateNavUI() {
        // Reset all colors
        int inactiveStroke = android.graphics.Color.parseColor("#1F2C42");
        int activeColor = android.graphics.Color.parseColor("#00D2FF");
        int white = android.graphics.Color.WHITE;

        btnAll.setStrokeColor(android.content.res.ColorStateList.valueOf(currentDateFilter.equals("ALL") ? activeColor : inactiveStroke));
        btnAll.setTextColor(currentDateFilter.equals("ALL") ? activeColor : white);

        btnDaily.setStrokeColor(android.content.res.ColorStateList.valueOf(currentDateFilter.equals("DAILY") ? activeColor : inactiveStroke));
        btnDaily.setTextColor(currentDateFilter.equals("DAILY") ? activeColor : white);

        btnWeekly.setStrokeColor(android.content.res.ColorStateList.valueOf(currentDateFilter.equals("WEEKLY") ? activeColor : inactiveStroke));
        btnWeekly.setTextColor(currentDateFilter.equals("WEEKLY") ? activeColor : white);

        btnUpcoming.setTextColor(activeColor); // Keep it themed
        
        if (currentStatusFilter == 0) {
            tvQuestViewTitle.setText(currentDateFilter + " QUESTS");
        }
    }

    @SuppressLint("SetTextI18n")
    private void toggleStatusFilter(int targetStatus) {
        if (currentStatusFilter == targetStatus) {
            currentStatusFilter = 0;
            updateNavUI();
        } else {
            currentStatusFilter = targetStatus;
            currentDateFilter = "ALL"; // Show all dates when viewing archived/trash
            if (targetStatus == 1) tvQuestViewTitle.setText("ACHIEVED QUESTS");
            else if (targetStatus == 2) {
                tvQuestViewTitle.setText("TRASHED RECORDS");
                promptClearTrashOption();
            }
        }
        loadFilteredQuests();
    }

    @SuppressLint("NotifyDataSetChanged")
    private void loadFilteredQuests() {
        questList.clear();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        
        String query = "SELECT * FROM quests WHERE status = ?";
        List<String> args = new ArrayList<>();
        args.add(String.valueOf(currentStatusFilter));

        if (currentStatusFilter == 0) { // Only apply date filters to active quests
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Calendar cal = Calendar.getInstance();
            String today = sdf.format(cal.getTime());

            switch (currentDateFilter) {
                case "DAILY":
                    query += " AND quest_date = ?";
                    args.add(today);
                    break;
                case "WEEKLY":
                    // Adjust to the start of the current week based on Locale
                    cal.set(Calendar.DAY_OF_WEEK, cal.getFirstDayOfWeek());
                    String wStart = sdf.format(cal.getTime());
                    cal.add(Calendar.DAY_OF_WEEK, 6);
                    String wEnd = sdf.format(cal.getTime());

                    query += " AND (" +
                            "((quest_date BETWEEN ? AND ?) AND repeat_pattern = 'NONE') OR " +
                            "(repeat_pattern = 'WEEKLY (SPECIFIC DAY)' AND quest_date BETWEEN ? AND ?) OR " +
                            "repeat_pattern = 'DAILY'" +
                            ")";
                    args.add(wStart);
                    args.add(wEnd);
                    args.add(wStart);
                    args.add(wEnd);
                    break;
                case "UPCOMING":
                    // Show quests for tomorrow
                    cal.add(Calendar.DAY_OF_YEAR, 1);
                    String tomorrow = sdf.format(cal.getTime());
                    query += " AND (quest_date = ? AND repeat_pattern = 'NONE')";
                    args.add(tomorrow);
                    break;
            }
        }

        Cursor cursor = db.rawQuery(query, args.toArray(new String[0]));
        while (cursor.moveToNext()) {
            questList.add(new Quest(
                    cursor.getInt(0), cursor.getString(1), cursor.getString(2),
                    cursor.getInt(3), cursor.getInt(4), cursor.getString(5),
                    cursor.getInt(6), cursor.getInt(7), cursor.getString(8),
                    cursor.getString(9)
            ));
        }
        cursor.close();
        questAdapter.notifyDataSetChanged();
    }

    private void handleItemLongPressAction(Quest q) {
        if (currentStatusFilter == 0) {
            // Soft-delete: Move active task parameters directly out to trash storage fields
            new AlertDialog.Builder(getContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("Discard System Target")
                    .setMessage("Send this quest instance down to the system trash parameters?")
                    .setPositiveButton("Discard", (dialog, which) -> {
                        updateQuestStatusInDatabase(q.id, 2);
                        loadFilteredQuests();
                    })
                    .setNegativeButton("Cancel", null).show();

        } else if (currentStatusFilter == 2) {
            // If inside Trash, options change: permanently erase or restore
            new AlertDialog.Builder(getContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("Manage Trashed Quest")
                    .setMessage("Would you like to restore this item or permanently purge it?")
                    .setPositiveButton("Restore Quest", (dialog, which) -> {
                        updateQuestStatusInDatabase(q.id, 0);
                        loadFilteredQuests();
                    })
                    .setNegativeButton("Purge Permanently", (dialog, which) -> {
                        SQLiteDatabase db = dbHelper.getWritableDatabase();
                        db.delete("quests", "id=?", new String[]{String.valueOf(q.id)});
                        loadFilteredQuests();
                    }).show();
        }
    }

    private void promptClearTrashOption() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM quests WHERE status = 2", null);
        cursor.moveToFirst();
        int trashedCount = cursor.getInt(0);
        cursor.close();

        if (trashedCount > 0) {
            new AlertDialog.Builder(getContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("System Cleanup Diagnostic")
                    .setMessage("You have " + trashedCount + " discarded tasks sitting inside your recycling system. Flush the trash log permanently?")
                    .setPositiveButton("Purge All Trash", (dialog, which) -> {
                        SQLiteDatabase writeDb = dbHelper.getWritableDatabase();
                        writeDb.delete("quests", "status=2", null);
                        loadFilteredQuests();
                    })
                    .setNegativeButton("Keep Records", null).show();
        }
    }

    private void updateQuestStatusInDatabase(int questId, int nextState) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("status", nextState);
        db.update("quests", cv, "id=?", new String[]{String.valueOf(questId)});
    }

    @SuppressLint({"ClickableViewAccessibility", "SetTextI18n"})
    private void initQuestCreationOverlay() {
        Dialog dialog = new Dialog(requireContext());
        dialog.setContentView(R.layout.dialog_create_quest);
        Objects.requireNonNull(dialog.getWindow()).setBackgroundDrawableResource(android.R.color.transparent);

        EditText etName = dialog.findViewById(R.id.et_quest_name);
        EditText etReps = dialog.findViewById(R.id.et_quest_reps);
        EditText etSets = dialog.findViewById(R.id.et_quest_sets);
        EditText etDuration = dialog.findViewById(R.id.et_quest_duration);
        RadioGroup rgDiff = dialog.findViewById(R.id.rg_difficulty);
        Button btnSchedule = dialog.findViewById(R.id.btn_schedule_quest);
        Button btnUnderstood = dialog.findViewById(R.id.btn_create_understood);
        TextView tvHoldTimer = dialog.findViewById(R.id.tv_hold_timer);

        final String[] selectedDate = {new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Calendar.getInstance().getTime())};
        final String[] repeatPattern = {"NONE"};

        btnSchedule.setOnClickListener(v -> {
            com.google.android.material.datepicker.MaterialDatePicker<Long> datePicker = 
                com.google.android.material.datepicker.MaterialDatePicker.Builder.datePicker()
                    .setTitleText("Select Quest Date")
                    .setSelection(com.google.android.material.datepicker.MaterialDatePicker.todayInUtcMilliseconds())
                    .build();
            
            datePicker.addOnPositiveButtonClickListener(selection -> {
                Calendar calendar = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
                calendar.setTimeInMillis(selection);
                selectedDate[0] = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.getTime());
                
                // Simplified Repeat Selection Dialog
                String[] items = {"None", "Daily", "Weekly (Specific Day)"};
                new AlertDialog.Builder(getContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
                        .setTitle("Repeat Pattern")
                        .setItems(items, (dialog1, which) -> {
                            repeatPattern[0] = items[which].toUpperCase();
                            btnSchedule.setText(selectedDate[0] + " | " + repeatPattern[0]);
                        }).show();
            });
            datePicker.show(getParentFragmentManager(), "DATE_PICKER");
        });

        final CountDownTimer[] longPressTimer = {null};
        final Vibrator vibrator = (Vibrator) requireContext().getSystemService(Context.VIBRATOR_SERVICE);

        btnUnderstood.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                btnUnderstood.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#00D2FF")));
                btnUnderstood.setTextColor(android.graphics.Color.BLACK);

                longPressTimer[0] = new CountDownTimer(3000, 100) {
                    @SuppressLint("SetTextI18n")
                    @Override
                    public void onTick(long millisUntilFinished) {
                        tvHoldTimer.setText("Hold for " + (millisUntilFinished / 1000 + 1) + "s");
                        if (vibrator != null) {
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                                vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE));
                            } else {
                                vibrator.vibrate(50);
                            }
                        }
                    }

                    @SuppressLint("SetTextI18n")
                    @Override
                    public void onFinish() {
                        if (getActivity() instanceof MainActivity) {
                            ((MainActivity) getActivity()).applyStandardFeedback();
                        }
                        String name = etName.getText().toString().trim();
                        String repsStr = etReps.getText().toString().trim();
                        String setsStr = etSets.getText().toString().trim();
                        String durStr = etDuration.getText().toString().trim();

                        if (name.isEmpty() || repsStr.isEmpty()) {
                            tvHoldTimer.setText("Fill all fields!");
                            resetButton(btnUnderstood, tvHoldTimer);
                            return;
                        }

                        int reps = Integer.parseInt(repsStr);
                        int sets = setsStr.isEmpty() ? 1 : Integer.parseInt(setsStr);
                        int totalReps = reps * sets;
                        int durationMin = durStr.isEmpty() ? 0 : Integer.parseInt(durStr);
                        int durationSec = durationMin * 60;

                        int checkedId = rgDiff.getCheckedRadioButtonId();
                        String diff = "D";
                        if (checkedId == R.id.rb_easy) diff = "E";
                        if (checkedId == R.id.rb_hard) diff = "C";

                        saveQuestToDb(name, totalReps, diff, selectedDate[0], repeatPattern[0], durationSec);
                        dialog.dismiss();
                        loadFilteredQuests();
                    }
                }.start();
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                if (longPressTimer[0] != null) {
                    longPressTimer[0].cancel();
                }
                resetButton(btnUnderstood, tvHoldTimer);
            }
            return true;
        });

        dialog.show();
    }

    @SuppressLint("SetTextI18n")
    private void resetButton(Button btn, TextView tv) {
        btn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#1F2C42")));
        btn.setTextColor(android.graphics.Color.parseColor("#00D2FF"));
        tv.setText("Hold for 3 seconds");
    }

    private void saveQuestToDb(String name, int reps, String difficulty, String date, String repeat, int durationSec) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("activity_name", name);
        cv.put("type", "STRENGTH"); // Default type
        cv.put("reps_assigned", reps);
        cv.put("reps_completed", 0);
        cv.put("difficulty", difficulty);
        cv.put("quest_date", date);
        cv.put("repeat_pattern", repeat);
        cv.put("duration_sec", durationSec);
        cv.put("status", 0);
        db.insert("quests", null, cv);
    }

    private void showQuestOptionsMenu(Quest q, View view) {
        androidx.appcompat.widget.PopupMenu popup = new androidx.appcompat.widget.PopupMenu(requireContext(), view);
        popup.getMenu().add("Edit");
        popup.getMenu().add(currentStatusFilter == 2 ? "Restore" : "Move to Trash");
        if (currentStatusFilter == 2) {
            popup.getMenu().add("Delete Permanently");
        }

        popup.setOnMenuItemClickListener(item -> {
            switch (Objects.requireNonNull(item.getTitle()).toString()) {
                case "Edit":
                    showEditQuestDialog(q);
                    return true;
                case "Move to Trash":
                    updateQuestStatusInDatabase(q.id, 2);
                    loadFilteredQuests();
                    return true;
                case "Restore":
                    updateQuestStatusInDatabase(q.id, 0);
                    loadFilteredQuests();
                    return true;
                case "Delete Permanently":
                    SQLiteDatabase db = dbHelper.getWritableDatabase();
                    db.delete("quests", "id=?", new String[]{String.valueOf(q.id)});
                    loadFilteredQuests();
                    return true;
            }
            return false;
        });
        popup.show();
    }

    @SuppressLint({"SetTextI18n", "ClickableViewAccessibility"})
    private void showEditQuestDialog(Quest q) {
        Dialog dialog = new Dialog(requireContext());
        dialog.setContentView(R.layout.dialog_create_quest);
        Objects.requireNonNull(dialog.getWindow()).setBackgroundDrawableResource(android.R.color.transparent);

        TextView tvTitle = dialog.findViewById(R.id.txt_create_title);
        tvTitle.setText("EDIT QUEST");

        EditText etName = dialog.findViewById(R.id.et_quest_name);
        EditText etReps = dialog.findViewById(R.id.et_quest_reps);
        EditText etSets = dialog.findViewById(R.id.et_quest_sets);
        EditText etDuration = dialog.findViewById(R.id.et_quest_duration);
        RadioGroup rgDiff = dialog.findViewById(R.id.rg_difficulty);
        Button btnSchedule = dialog.findViewById(R.id.btn_schedule_quest);
        Button btnUnderstood = dialog.findViewById(R.id.btn_create_understood);
        TextView tvHoldTimer = dialog.findViewById(R.id.tv_hold_timer);

        etName.setText(q.name);
        etReps.setText(String.valueOf(q.assignedReps));
        etSets.setText("1");
        etDuration.setText(String.valueOf(q.durationSec / 60));
        
        if (q.difficulty.equals("E")) rgDiff.check(R.id.rb_easy);
        else if (q.difficulty.equals("C")) rgDiff.check(R.id.rb_hard);
        else rgDiff.check(R.id.rb_medium);

        btnSchedule.setText(q.questDate + " | " + q.repeatPattern);

        btnUnderstood.setOnTouchListener(new View.OnTouchListener() {
            private CountDownTimer timer;
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    timer = new CountDownTimer(3000, 100) {
                        @Override
                        public void onTick(long millisUntilFinished) {
                            tvHoldTimer.setText("Hold for " + (millisUntilFinished / 1000 + 1) + "s");
                        }
                        @Override
                        public void onFinish() {
                            String name = etName.getText().toString().trim();
                            int reps = Integer.parseInt(etReps.getText().toString());
                            int sets = etSets.getText().toString().isEmpty() ? 1 : Integer.parseInt(etSets.getText().toString());
                            int durationMin = etDuration.getText().toString().isEmpty() ? 0 : Integer.parseInt(etDuration.getText().toString());
                            
                            SQLiteDatabase db = dbHelper.getWritableDatabase();
                            ContentValues cv = new ContentValues();
                            cv.put("activity_name", name);
                            cv.put("reps_assigned", reps * sets);
                            cv.put("duration_sec", durationMin * 60);
                            
                            int checkedId = rgDiff.getCheckedRadioButtonId();
                            String diff = "D";
                            if (checkedId == R.id.rb_easy) diff = "E";
                            if (checkedId == R.id.rb_hard) diff = "C";
                            cv.put("difficulty", diff);

                            db.update("quests", cv, "id=?", new String[]{String.valueOf(q.id)});
                            dialog.dismiss();
                            loadFilteredQuests();
                        }
                    }.start();
                } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                    if (timer != null) timer.cancel();
                    tvHoldTimer.setText("Hold for 3 seconds");
                }
                return true;
            }
        });

        dialog.show();
    }
}
