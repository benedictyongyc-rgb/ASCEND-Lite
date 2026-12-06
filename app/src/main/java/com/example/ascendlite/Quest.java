package com.example.ascendlite;

public class Quest {
    public int id, assignedReps, completedReps, scoreReward, durationSec;
    public String name, type, difficulty, questDate, repeatPattern;

    public Quest(int id, String name, String type, int assignedReps, int completedReps, String difficulty, int scoreReward, int durationSec) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.assignedReps = assignedReps;
        this.completedReps = completedReps;
        this.difficulty = difficulty;
        this.scoreReward = scoreReward;
        this.durationSec = durationSec;
    }

    public Quest(int id, String name, String type, int assignedReps, int completedReps, String difficulty, int scoreReward, int durationSec, String questDate, String repeatPattern) {
        this(id, name, type, assignedReps, completedReps, difficulty, scoreReward, durationSec);
        this.questDate = questDate;
        this.repeatPattern = repeatPattern;
    }
}