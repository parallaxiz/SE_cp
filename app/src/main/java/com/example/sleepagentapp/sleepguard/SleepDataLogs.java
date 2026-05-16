package com.example.sleepagentapp.sleepguard;

/**
 * Data linkage class to store telemetry without interfering with existing schema.
 * This class acts as a data transfer object for the SleepGuard system.
 */
public class SleepDataLogs {
    public long timestamp;
    public int screenTimeMinutes;
    public int noiseLevelDb;
    public double riskScore;

    public SleepDataLogs(long timestamp, int screenTimeMinutes, int noiseLevelDb, double riskScore) {
        this.timestamp = timestamp;
        this.screenTimeMinutes = screenTimeMinutes;
        this.noiseLevelDb = noiseLevelDb;
        this.riskScore = riskScore;
    }
}
