package com.example.sleepagentapp;

public class Task {
    public String name;
    public String time;
    public String originalTime; // Store original time to allow resetting
    public String category;
    public boolean isNotified = false;
    public boolean isAffectedByCaffeine = false;

    public Task(String name, String time, String category) {
        this.name = name;
        this.time = time;
        this.originalTime = time;
        this.category = category;
    }
}