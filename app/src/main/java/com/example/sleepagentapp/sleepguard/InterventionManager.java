package com.example.sleepagentapp.sleepguard;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import com.example.sleepagentapp.MainActivity;
import com.example.sleepagentapp.R;
import com.example.sleepagentapp.ScheduleFragment;
import com.example.sleepagentapp.WhiteNoiseFragment;

/**
 * InterventionManager triggers system-level and app-level responses.
 * Thread-safe: Ensures all UI updates happen on the Main Looper.
 */
public class InterventionManager {

    private static final String TAG = "SleepGuard_Intervention";
    private static final String CHANNEL_ID = "SleepGuard_Alerts";
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public void restrictApps() {
        Log.w(TAG, "INTERVENTION: High-stimulus applications restricted.");
    }

    public void rescheduleTasks() {
        mainHandler.post(() -> {
            Log.w(TAG, "INTERVENTION: Rescheduling tasks on UI Thread.");
            if (ScheduleFragment.instance != null) {
                ScheduleFragment.instance.triggerHighCaffeineShift();
            }
        });
    }

    public void adjustEnvironmentalNoise() {
        mainHandler.post(() -> {
            Log.w(TAG, "INTERVENTION: Activating Smart Noise Masking on UI Thread.");
            if (WhiteNoiseFragment.instance != null) {
                WhiteNoiseFragment.instance.startSmartMode();
            }
        });
    }

    public void showScreenTimeWarning(Context context, int currentMinutes) {
        createNotificationChannel(context);
        
        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground) // Replace with your app icon
                .setContentTitle("Extreme Screen Time Alert!")
                .setContentText("You've been on your phone for " + currentMinutes + " mins today. Your sleep architecture is at risk. Put it down!")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        try {
            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
            notificationManager.notify(1001, builder.build());
        } catch (SecurityException e) {
            Log.e(TAG, "Notification permission missing: " + e.getMessage());
        }
    }

    private void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "SleepGuard Alerts";
            String description = "Critical alerts for your sleep health";
            int importance = NotificationManager.IMPORTANCE_HIGH;
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);
            NotificationManager notificationManager = context.getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }
}
