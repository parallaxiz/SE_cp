package com.example.sleepagentapp.sleepguard;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class SleepGuardOrchestrator {
    private static final String TAG = "SleepGuard_Orchestrator";
    private static final String PREFS_NAME = "SleepGuard_Telemetry";
    private static final String KEY_LOGS = "telemetry_logs";

    private DataCollector collector;
    private RiskPredictor predictor;
    private InterventionManager intervention;
    private Context context;
    private Gson gson;

    public SleepGuardOrchestrator(Context context) {
        this.context = context;
        this.collector = new DataCollector(context);
        this.predictor = new RiskPredictor();
        this.intervention = new InterventionManager();
        this.gson = new Gson();
    }

    public void evaluateRisk() {
        int st = collector.getScreenTime();
        int nl = collector.getNoiseLevel();
        
        // If permission not granted, collector returns -1
        double score = 0;
        if (st != -1 && nl != -1) {
            score = predictor.calculateRiskScore(st, nl);
        }
        
        Log.i(TAG, "Evaluating risk: ScreenTime=" + st + "m, Noise=" + nl + "dB, Score=" + score);

        // 1. Store in SleepGuard system logs
        saveTelemetry(st, nl, score);

        // 2. BRIDGE: Sync with existing SleepData store so DataFragment UI updates automatically
        syncWithExistingUI(st, nl);

        // 3. Evaluate and intervene
        if (score > 60) {
            initiatePrevention();
        }

        // 4. Specifically adjust white noise if surrounding noise is high
        if (nl > 50) {
            Log.i(TAG, "High surrounding noise detected (" + nl + "dB). Requesting adaptive white noise.");
            intervention.adjustEnvironmentalNoise();
        }

        // 5. Extreme Screen Time Check (Every 1 minute check)
        // If screen time > 4 hours (240 mins) and screen is currently being used
        if (st >= 240 && collector.isScreenOn()) {
            Log.w(TAG, "EXTREME SCREEN TIME DETECTED: " + st + " mins. Sending alert.");
            intervention.showScreenTimeWarning(context, st);
        }
    }

    private void syncWithExistingUI(int screenTime, int noiseDb) {
        SharedPreferences appPrefs = context.getSharedPreferences("SleepData", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = appPrefs.edit();

        if (screenTime != -1) {
            editor.putInt("real_screen_time", screenTime);
            // Map screen time to a 1-10 intensity level for the existing UI
            float lightLevel = Math.min(10f, screenTime / 20f); 
            editor.putFloat("light_level", lightLevel);
        }

        if (noiseDb != -1) {
            editor.putInt("real_noise_db", noiseDb);
            // Map noise dB to a 1-10 level (assuming 30dB baseline to 80dB loud)
            float noiseLevel = Math.min(10f, Math.max(1f, (noiseDb - 30) / 5f));
            editor.putFloat("noise_level", noiseLevel);
        }

        editor.apply();
    }

    public void initiatePrevention() {
        intervention.restrictApps();
        intervention.rescheduleTasks();
    }

    public void runMockTest() {
        Log.d(TAG, "Running requested Mock Test Case (st=120, nl=45)...");
        double testScore = predictor.calculateRiskScore(120, 45);
        if (testScore > 50) {
            initiatePrevention();
        }
    }

    private void saveTelemetry(int st, int nl, double score) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String json = prefs.getString(KEY_LOGS, "[]");
        Type type = new TypeToken<ArrayList<SleepDataLogs>>() {}.getType();
        List<SleepDataLogs> logs = gson.fromJson(json, type);
        if (logs == null) logs = new ArrayList<>();
        logs.add(new SleepDataLogs(System.currentTimeMillis(), st, nl, score));
        if (logs.size() > 50) logs = logs.subList(logs.size() - 50, logs.size());
        prefs.edit().putString(KEY_LOGS, gson.toJson(logs)).apply();
    }
}
