package com.example.ascendlite;

public class PlayerProfile {
    public String name;
    public int xp, level, streak, maxStreak;
    public String rank;
    public int musicVolume;
    public boolean notificationsEnabled;
    public String profileImage;

    public PlayerProfile(String name, int xp, int level, String rank, int streak, int maxStreak, int musicVolume, int notificationsEnabled, String profileImage) {
        this.name = name;
        this.xp = xp;
        this.level = level;
        this.rank = rank;
        this.streak = streak;
        this.maxStreak = maxStreak;
        this.musicVolume = musicVolume;
        this.notificationsEnabled = notificationsEnabled == 1;
        this.profileImage = profileImage;
    }
}