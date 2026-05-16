package com.example.sleepagentapp.sleepguard;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

/**
 * Entry point for the SleepGuard system.
 * This class allows for easy integration into existing activities or application classes
 * without modifying core logic.
 */
public class SleepGuardInitializer {

    private static SleepGuardOrchestrator orchestrator;

    /**
     * Starts the SleepGuard agentic loop.
     * @param context Application or Activity context.
     */
    public static void start(Context context) {
        if (orchestrator == null) {
            orchestrator = new SleepGuardOrchestrator(context.getApplicationContext());
        }

        // Run evaluation immediately on start
        new Thread(() -> {
            orchestrator.evaluateRisk();
            
            // Run the requested Mock Test Case to verify high risk state
            orchestrator.runMockTest();
        }).start();

        // Schedule periodic evaluation every 1 minute
        schedulePeriodicCheck();
    }

    private static void schedulePeriodicCheck() {
        Handler handler = new Handler(Looper.getMainLooper());
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (orchestrator != null) {
                    new Thread(() -> orchestrator.evaluateRisk()).start();
                }
                // Check every 1 minute as requested
                handler.postDelayed(this, 60 * 1000); 
            }
        }, 60 * 1000);
    }
}
