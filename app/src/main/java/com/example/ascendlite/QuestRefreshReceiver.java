package com.example.ascendlite;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Build;
import androidx.core.app.NotificationCompat;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class QuestRefreshReceiver extends BroadcastReceiver {
    private static final String CHANNEL_ID = "QUEST_REFRESH_CHANNEL";

    @Override
    public void onReceive(Context context, Intent intent) {
        updateStreakAndStatus(context);
        refreshQuests(context);
        
        DatabaseHelper dbHelper = new DatabaseHelper(context);
        PlayerProfile profile = dbHelper.getPlayerProfile();
        
        if (profile != null && profile.notificationsEnabled) {
            showNotification(context);
        }
        
        AlarmHelper.scheduleRefreshAlarm(context);
    }

    private void updateStreakAndStatus(Context context) {
        DatabaseHelper dbHelper = new DatabaseHelper(context);
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -1);
        String yesterday = sdf.format(cal.getTime());

        // Check daily quests from yesterday
        Cursor cursor = db.rawQuery("SELECT status FROM quests WHERE quest_date = ? AND status != 2", new String[]{yesterday});
        boolean allCompleted = true;
        boolean hadQuests = false;

        while (cursor.moveToNext()) {
            hadQuests = true;
            if (cursor.getInt(0) != 1) {
                allCompleted = false;
                break;
            }
        }
        cursor.close();

        if (hadQuests) {
            if (allCompleted) {
                // Streak +1
                db.execSQL("UPDATE player SET streak = streak + 1, max_streak = MAX(max_streak, streak + 1) WHERE id = 1");
                db.execSQL("INSERT OR REPLACE INTO daily_records (date, status) VALUES (?, 1)", new Object[]{yesterday});
            } else {
                // Streak reset
                db.execSQL("UPDATE player SET streak = 0 WHERE id = 1");
                db.execSQL("INSERT OR REPLACE INTO daily_records (date, status) VALUES (?, -1)", new Object[]{yesterday});
            }
        }
    }

    private void refreshQuests(Context context) {
        DatabaseHelper dbHelper = new DatabaseHelper(context);
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        
        // 1. Mark incomplete active quests (status 0) as failed or just leave them? 
        // For simplicity, let's just focus on generating new ones based on repeat patterns.
        
        // 2. Handle Repeat Patterns
        Calendar calendar = Calendar.getInstance();
        String todayDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.getTime());
        String dayOfWeek = new SimpleDateFormat("EEEE", Locale.US).format(calendar.getTime()).toUpperCase();

        // Find unique recurring quests by taking the latest instance of each
        Cursor cursor = db.rawQuery("SELECT * FROM quests WHERE repeat_pattern != 'NONE' GROUP BY activity_name", null);
        while (cursor.moveToNext()) {
            String name = cursor.getString(1);
            String type = cursor.getString(2);
            int assigned = cursor.getInt(3);
            String diff = cursor.getString(5);
            int reward = cursor.getInt(6);
            int duration = cursor.getInt(7);
            String pattern = cursor.getString(9);
            
            boolean shouldCreate = false;
            if ("DAILY".equals(pattern)) {
                shouldCreate = true;
            } else if (pattern != null && pattern.startsWith("WEEKLY")) {
                // If it contains the current day of week
                if (pattern.contains(dayOfWeek)) {
                    shouldCreate = true;
                }
            }

            if (shouldCreate) {
                // Check if already exists for today to avoid duplicates
                Cursor check = db.rawQuery("SELECT id FROM quests WHERE activity_name = ? AND quest_date = ?", new String[]{name, todayDate});
                if (check.getCount() == 0) {
                    ContentValues cv = new ContentValues();
                    cv.put("activity_name", name);
                    cv.put("type", type);
                    cv.put("reps_assigned", assigned);
                    cv.put("reps_completed", 0);
                    cv.put("difficulty", diff);
                    cv.put("score_reward", reward);
                    cv.put("duration_sec", duration);
                    cv.put("quest_date", todayDate);
                    cv.put("repeat_pattern", pattern);
                    cv.put("status", 0);
                    db.insert("quests", null, cv);
                }
                check.close();
            }
        }
        cursor.close();
    }

    private void showNotification(Context context) {
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Quest Refresh", NotificationManager.IMPORTANCE_DEFAULT);
            notificationManager.createNotificationChannel(channel);
        }

        Intent intent = new Intent(context, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ascendlite_icon2) // Use a proper icon
                .setContentTitle("New Quests Available!")
                .setContentText("Your daily quests have been refreshed. Complete them before midnight!")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        notificationManager.notify(1, builder.build());
    }
}