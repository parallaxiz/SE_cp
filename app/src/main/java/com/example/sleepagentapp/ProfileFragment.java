package com.example.sleepagentapp;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import java.util.Locale;
import java.util.Random;

public class ProfileFragment extends Fragment {

    private EditText editUserName;
    private TextView txtBedtime, txtDuration, statAvgDebt, statCaffeineLimit;
    private TextView statConsistency, statDeepSleep, statNightsTracked, statOptimalWake;
    private LinearLayout sleepGraphContainer, caffeineGraphContainer;
    private SharedPreferences prefs;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        prefs = getActivity().getSharedPreferences("SleepData", Context.MODE_PRIVATE);

        editUserName = view.findViewById(R.id.edit_user_name);
        txtBedtime = view.findViewById(R.id.txt_target_bedtime);
        txtDuration = view.findViewById(R.id.txt_target_duration);
        statAvgDebt = view.findViewById(R.id.stat_avg_debt);
        statCaffeineLimit = view.findViewById(R.id.stat_caffeine_limit);
        
        // New Analytics views
        statConsistency = view.findViewById(R.id.stat_consistency);
        statDeepSleep = view.findViewById(R.id.stat_deep_sleep);
        statNightsTracked = view.findViewById(R.id.stat_nights_tracked);
        statOptimalWake = view.findViewById(R.id.stat_optimal_wake);
        
        sleepGraphContainer = view.findViewById(R.id.sleep_graph_container);
        caffeineGraphContainer = view.findViewById(R.id.caffeine_graph_container);

        view.findViewById(R.id.row_bedtime).setOnClickListener(v -> showBedtimePicker());
        view.findViewById(R.id.row_duration).setOnClickListener(v -> showDurationInputDialog());
        view.findViewById(R.id.btn_save_profile).setOnClickListener(v -> saveProfile());

        loadProfileData();
        generateFakeAnalytics();
        return view;
    }

    private void loadProfileData() {
        String name = prefs.getString("user_name", "Sleep Voyager");
        String bedtime = prefs.getString("target_bedtime", "11:00 PM");
        float duration = prefs.getFloat("target_duration", 8.0f);
        float avgDebt = prefs.getFloat("sleep_debt", 0.0f);

        editUserName.setText(name);
        txtBedtime.setText(bedtime);
        txtDuration.setText(String.format(Locale.getDefault(), "%.1f hours", duration));
        statAvgDebt.setText(String.format(Locale.getDefault(), "%.1f h", avgDebt));
        statCaffeineLimit.setText("200 mg");
    }

    private void generateFakeAnalytics() {
        Random r = new Random();
        
        int consistency = 75 + r.nextInt(20); // 75-95%
        statConsistency.setText(consistency + "%");
        
        double deepSleep = 1.5 + (r.nextDouble() * 1.5); // 1.5-3.0h
        statDeepSleep.setText(String.format(Locale.getDefault(), "%.1fh", deepSleep));
        
        int nights = 10 + r.nextInt(20);
        statNightsTracked.setText(String.valueOf(nights));
        
        int wakeHour = 6 + r.nextInt(2); // 6-7 AM
        int wakeMin = r.nextInt(60);
        statOptimalWake.setText(String.format(Locale.getDefault(), "%d:%02d AM", wakeHour, wakeMin));

        // Generate fake graph data for Sleep Quality
        randomizeGraphBars(sleepGraphContainer, 40, 100);
        // Generate fake graph data for Caffeine Intake
        randomizeGraphBars(caffeineGraphContainer, 10, 60);
    }

    private void randomizeGraphBars(LinearLayout container, int minHeightDp, int maxHeightDp) {
        if (container == null) return;
        Random r = new Random();
        float density = getResources().getDisplayMetrics().density;
        for (int i = 0; i < container.getChildCount(); i++) {
            View bar = container.getChildAt(i);
            int randomHeight = minHeightDp + r.nextInt(maxHeightDp - minHeightDp + 1);
            ViewGroup.LayoutParams params = bar.getLayoutParams();
            if (params != null) {
                params.height = (int) (randomHeight * density);
                bar.setLayoutParams(params);
            }
        }
    }

    private void showBedtimePicker() {
        TimePickerDialog timePickerDialog = new TimePickerDialog(getContext(), (view, hourOfDay, minute) -> {
            String amPm = (hourOfDay >= 12) ? "PM" : "AM";
            int hour12 = (hourOfDay > 12) ? hourOfDay - 12 : (hourOfDay == 0 ? 12 : hourOfDay);
            String time = String.format(Locale.getDefault(), "%02d:%02d %s", hour12, minute, amPm);
            txtBedtime.setText(time);
        }, 23, 0, false);
        timePickerDialog.show();
    }

    private void showDurationInputDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("Target Sleep Duration (Hours)");
        final EditText input = new EditText(getContext());
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setHint("e.g. 7.5");
        builder.setView(input);

        builder.setPositiveButton("Set", (dialog, which) -> {
            String val = input.getText().toString();
            if (!val.isEmpty()) {
                txtDuration.setText(val + " hours");
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void saveProfile() {
        String name = editUserName.getText().toString();
        String bedtime = txtBedtime.getText().toString();
        String durationStr = txtDuration.getText().toString().replace(" hours", "");
        float duration = 8.0f;
        try {
            duration = Float.parseFloat(durationStr);
        } catch (Exception ignored) {}

        prefs.edit()
                .putString("user_name", name)
                .putString("target_bedtime", bedtime)
                .putFloat("target_duration", duration)
                .apply();

        Toast.makeText(getContext(), "Profile Saved!", Toast.LENGTH_SHORT).show();
    }
}
