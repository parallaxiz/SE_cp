package com.example.sleepagentapp.sleepguard;

import android.app.AppOpsManager;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.PowerManager;
import android.os.Process;
import com.example.sleepagentapp.WhiteNoiseFragment;
import java.util.Calendar;
import java.util.List;

public class DataCollector {
    private Context context;

    public DataCollector(Context context) {
        this.context = context;
    }

    public boolean hasUsageStatsPermission() {
        AppOpsManager appOps = (AppOpsManager) context.getSystemService(Context.APP_OPS_SERVICE);
        int mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, 
                Process.myUid(), context.getPackageName());
        return mode == AppOpsManager.MODE_ALLOWED;
    }

    public boolean hasAudioPermission() {
        return context.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    public boolean isScreenOn() {
        PowerManager powerManager = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        if (powerManager == null) return false;
        return powerManager.isInteractive();
    }

    public int getScreenTime() {
        if (!hasUsageStatsPermission()) return -1;
        UsageStatsManager usm = (UsageStatsManager) context.getSystemService(Context.USAGE_STATS_SERVICE);
        if (usm == null) return 0;

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        long startTime = calendar.getTimeInMillis();
        long endTime = System.currentTimeMillis();

        List<UsageStats> stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startTime, endTime);
        long totalTimeMs = 0;
        if (stats != null) {
            for (UsageStats usageStats : stats) {
                totalTimeMs += usageStats.getTotalTimeInForeground();
            }
        }
        return (int) (totalTimeMs / (1000 * 60));
    }

    public int getNoiseLevel() {
        if (!hasAudioPermission()) return -1;
        
        // --- NEW: Check if White Noise is already using the mic ---
        if (WhiteNoiseFragment.instance != null && WhiteNoiseFragment.instance.isSmartModeActive()) {
            return -2; // Indicator that mic is busy with smart masking
        }

        int bufferSize = AudioRecord.getMinBufferSize(8000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        if (bufferSize <= 0) return 30;

        try {
            AudioRecord audioRecord = new AudioRecord(MediaRecorder.AudioSource.MIC, 8000,
                    AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, bufferSize);

            short[] buffer = new short[bufferSize];
            audioRecord.startRecording();
            int read = audioRecord.read(buffer, 0, bufferSize);
            audioRecord.stop();
            audioRecord.release();

            double lastLevel = 0;
            if (read > 0) {
                long sum = 0;
                for (int i = 0; i < read; i++) {
                    sum += (long)buffer[i] * buffer[i];
                }
                double amplitude = Math.sqrt(sum / (double)read);
                if (amplitude > 0) {
                    lastLevel = 20 * Math.log10(amplitude / 32767.0) + 90;
                }
            }
            return (int) Math.max(0, lastLevel);
        } catch (Exception e) {
            return 30;
        }
    }
}
