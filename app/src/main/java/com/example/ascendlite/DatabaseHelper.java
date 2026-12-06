package com.example.ascendlite;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "ascend_lite.db";
    private static final int DATABASE_VERSION = 4; // Added activity_name to performance_logs

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE player (id INTEGER PRIMARY KEY, name TEXT, xp INTEGER, level INTEGER, rank TEXT, streak INTEGER, max_streak INTEGER, music_vol INTEGER, notifications INTEGER, profile_image TEXT);");

        // Added status column: 0 = Active, 1 = Achieved/Completed, 2 = Soft-Deleted (Trash)
        db.execSQL("CREATE TABLE quests (id INTEGER PRIMARY KEY AUTOINCREMENT, activity_name TEXT, type TEXT, reps_assigned INTEGER, reps_completed INTEGER, difficulty TEXT, score_reward INTEGER, duration_sec INTEGER, quest_date TEXT, repeat_pattern TEXT, status INTEGER DEFAULT 0);");

        db.execSQL("CREATE TABLE performance_logs (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, xp_gained INTEGER, reps_done INTEGER, activity_name TEXT);");
        
        // Status: 1 = Success, -1 = Failure
        db.execSQL("CREATE TABLE daily_records (date TEXT PRIMARY KEY, status INTEGER);");

        db.execSQL("INSERT INTO player (id, name, xp, level, rank, streak, max_streak, music_vol, notifications, profile_image) VALUES (1, 'Hunter', 0, 1, 'F', 0, 0, 70, 1, NULL);");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE quests ADD COLUMN status INTEGER DEFAULT 0;");
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE player ADD COLUMN profile_image TEXT;");
            db.execSQL("CREATE TABLE daily_records (date TEXT PRIMARY KEY, status INTEGER);");
        }
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE performance_logs ADD COLUMN activity_name TEXT;");
        }
    }

    public PlayerProfile getPlayerProfile() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM player WHERE id = 1", null);
        if (cursor.moveToFirst()) {
            PlayerProfile profile = new PlayerProfile(
                    cursor.getString(1),
                    cursor.getInt(2),
                    cursor.getInt(3),
                    cursor.getString(4),
                    cursor.getInt(5),
                    cursor.getInt(6),
                    cursor.getInt(7),
                    cursor.getInt(8),
                    cursor.getString(9)
            );
            cursor.close();
            return profile;
        }
        return null;
    }
}