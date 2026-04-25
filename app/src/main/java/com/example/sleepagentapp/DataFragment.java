package com.example.sleepagentapp;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class DataFragment extends Fragment {

    private TextView valCaffeine, valNoise;
    private static List<CaffeineEntry> caffeineHistory = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_data, container, false);

        valCaffeine = view.findViewById(R.id.txt_caffeine_val);
        valNoise = view.findViewById(R.id.txt_noise_val);

        view.findViewById(R.id.card_caffeine).setOnClickListener(v -> showCaffeineInputDialog());

        updateUI();
        return view;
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
                runAgentIntervention();
                updateUI();
            }
        });
        builder.show();
    }

    private void runAgentIntervention() {
        if (getContext() == null) return;

        float activeMg = CaffeineMath.calculateActiveCaffeine(caffeineHistory);

        // --- LOGIC FIX: Only shift if caffeine > 80mg ---
        boolean shouldShift = (activeMg > 80);

        SharedPreferences prefs = getContext().getSharedPreferences("SleepData", Context.MODE_PRIVATE);
        prefs.edit().putBoolean("is_shifted_needed", shouldShift).apply();

        if (ScheduleFragment.instance != null) {
            if (shouldShift) {
                ScheduleFragment.instance.triggerHighCaffeineShift();
            } else {
                ScheduleFragment.instance.triggerReset();
            }
        }
    }

    private void updateUI() {
        if (getContext() == null) return;
        float activeMg = CaffeineMath.calculateActiveCaffeine(caffeineHistory);
        valCaffeine.setText(String.format("%.1f mg active", activeMg));

        SharedPreferences prefs = getContext().getSharedPreferences("SleepData", Context.MODE_PRIVATE);
        valNoise.setText(prefs.getFloat("noise_level", 0) + "/10");
    }
}