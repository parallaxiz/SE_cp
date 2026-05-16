package com.example.sleepagentapp;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.sleepagentapp.sleepguard.DataCollector;
import com.example.sleepagentapp.sleepguard.SleepGuardOrchestrator;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class DataFragment extends Fragment {

    private TextView valCaffeine, valNoise, valDebt, valLight;
    private TextView statConsistency, statDeepSleep, statNightsTracked, statOptimalWake;
    private LinearLayout sleepGraphContainer;
    private static List<CaffeineEntry> caffeineHistory = new ArrayList<>();
    private SharedPreferences prefs;
    private Gson gson = new Gson();
    private SleepGuardOrchestrator orchestrator;
    private DataCollector collector;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_data, container, false);

        prefs = getActivity().getSharedPreferences("SleepData", Context.MODE_PRIVATE);
        orchestrator = new SleepGuardOrchestrator(getContext());
        collector = new DataCollector(getContext());
        
        loadCaffeineHistory();

        // Daily Check-in views
        valCaffeine = view.findViewById(R.id.txt_caffeine_val);
        valNoise = view.findViewById(R.id.txt_noise_val);
        valDebt = view.findViewById(R.id.txt_debt_val);
        valLight = view.findViewById(R.id.txt_light_val);

        // Analytics views
        statConsistency = view.findViewById(R.id.stat_consistency);
        statDeepSleep = view.findViewById(R.id.stat_deep_sleep);
        statNightsTracked = view.findViewById(R.id.stat_nights_tracked);
        statOptimalWake = view.findViewById(R.id.stat_optimal_wake);
        sleepGraphContainer = view.findViewById(R.id.sleep_graph_container);

        view.findViewById(R.id.card_caffeine).setOnClickListener(v -> showCaffeineInputDialog());
        view.findViewById(R.id.card_debt).setOnClickListener(v -> showSleepDebtInputDialog());
        
        view.findViewById(R.id.card_noise).setOnClickListener(v -> refreshMobileData());
        view.findViewById(R.id.card_light).setOnClickListener(v -> {
            if (!collector.hasUsageStatsPermission()) {
                showUsageAccessDialog();
            } else {
                refreshMobileData();
            }
        });

        updateUI();
        generateAnalytics();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshMobileData();
    }

    private void refreshMobileData() {
        if (orchestrator != null) {
            orchestrator.evaluateRisk();
            updateUI();
        }
    }

    private void generateAnalytics() {
        Random r = new Random();
        
        // Random stats for visual polish
        int consistency = 80 + r.nextInt(15);
        statConsistency.setText(consistency + "%");
        
        double deepSleep = 1.8 + (r.nextDouble() * 1.2);
        statDeepSleep.setText(String.format(Locale.getDefault(), "%.1fh", deepSleep));
        
        int nights = 14 + r.nextInt(30);
        statNightsTracked.setText(String.valueOf(nights));
        
        int wakeHour = 6 + r.nextInt(2);
        int wakeMin = r.nextInt(60);
        statOptimalWake.setText(String.format(Locale.getDefault(), "%d:%02d AM", wakeHour, wakeMin));

        // Randomize the sleep quality graph bars
        float density = getResources().getDisplayMetrics().density;
        for (int i = 0; i < sleepGraphContainer.getChildCount(); i++) {
            View bar = sleepGraphContainer.getChildAt(i);
            int randomHeight = 40 + r.nextInt(61); // 40dp to 100dp
            ViewGroup.LayoutParams params = bar.getLayoutParams();
            if (params != null) {
                params.height = (int) (randomHeight * density);
                bar.setLayoutParams(params);
            }
        }
    }

    private void showUsageAccessDialog() {
        new AlertDialog.Builder(getContext())
                .setTitle("Permission Required")
                .setMessage("To track screen time automatically, please enable Usage Access for SleepAgent in Settings.")
                .setPositiveButton("Open Settings", (dialog, which) -> {
                    startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
                })
                .setNegativeButton("Manual Input", (dialog, which) -> showScreenTimeInputDialog())
                .show();
    }

    private void showCaffeineInputDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("Log Coffee (mg)");
        final EditText input = new EditText(getContext());
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        builder.setView(input);

        builder.setPositiveButton("Add", (dialog, which) -> {
            String text = input.getText().toString();
            if (!text.isEmpty()) {
                float mg = Float.parseFloat(text);
                caffeineHistory.add(new CaffeineEntry(mg, System.currentTimeMillis()));
                saveCaffeineHistory();
                updateCalculatedValues();
                updateUI();
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showSleepDebtInputDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("Sleep Debt (Hours)");
        final EditText input = new EditText(getContext());
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setHint("e.g. 1.5");
        builder.setView(input);

        builder.setPositiveButton("Save", (dialog, which) -> {
            String text = input.getText().toString();
            if (!text.isEmpty()) {
                float debt = Float.parseFloat(text);
                prefs.edit().putFloat("sleep_debt", debt).apply();
                updateUI();
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showScreenTimeInputDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("Manual Screen Time (1-10)");
        final EditText input = new EditText(getContext());
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        builder.setView(input);

        builder.setPositiveButton("Save", (dialog, which) -> {
            String text = input.getText().toString();
            if (!text.isEmpty()) {
                int level = Integer.parseInt(text);
                prefs.edit().putFloat("light_level", (float) level).apply();
                updateUI();
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void updateCalculatedValues() {
        float activeMg = CaffeineMath.calculateActiveCaffeine(caffeineHistory);
        boolean shouldShift = (activeMg > 80);

        prefs.edit()
            .putFloat("caffeine_mg", activeMg)
            .putBoolean("is_shifted_needed", shouldShift)
            .apply();

        if (ScheduleFragment.instance != null) {
            if (shouldShift) {
                ScheduleFragment.instance.triggerHighCaffeineShift();
            } else {
                ScheduleFragment.instance.triggerReset();
            }
        }
    }

    private void updateUI() {
        if (getContext() == null || prefs == null) return;
        
        float activeMg = CaffeineMath.calculateActiveCaffeine(caffeineHistory);
        valCaffeine.setText(String.format(Locale.getDefault(), "%.1f mg active", activeMg));

        float debt = prefs.getFloat("sleep_debt", 0);
        valDebt.setText(String.format(Locale.getDefault(), "%.1f hours", debt));

        if (collector.hasAudioPermission()) {
            int noiseDb = prefs.getInt("real_noise_db", 0);
            valNoise.setText(String.format(Locale.getDefault(), "%d dB (Auto)", noiseDb));
        } else {
            float noise = prefs.getFloat("noise_level", 0);
            valNoise.setText(String.format(Locale.getDefault(), "%.0f/10 (Manual)", noise));
        }

        if (collector.hasUsageStatsPermission()) {
            int screenTime = prefs.getInt("real_screen_time", 0);
            valLight.setText(String.format(Locale.getDefault(), "%d min (Auto)", screenTime));
        } else {
            float light = prefs.getFloat("light_level", 0);
            valLight.setText(String.format(Locale.getDefault(), "%.0f/10 (Manual)", light));
        }
    }

    private void saveCaffeineHistory() {
        String json = gson.toJson(caffeineHistory);
        prefs.edit().putString("caffeine_history", json).apply();
    }

    private void loadCaffeineHistory() {
        String json = prefs.getString("caffeine_history", null);
        if (json != null) {
            try {
                Type type = new TypeToken<ArrayList<CaffeineEntry>>() {}.getType();
                caffeineHistory = gson.fromJson(json, type);
            } catch (Exception e) {
                caffeineHistory = new ArrayList<>();
            }
        }
    }
}
