package com.example.sleepagentapp;

import android.app.TimePickerDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ScheduleFragment extends Fragment {

    private ListView listView;
    private ArrayAdapter<String> adapter;
    private static List<Task> myTasks = new ArrayList<>();
    private List<String> displayList = new ArrayList<>();

    private EditText etName, etTime;
    private CardView alertCard;
    public static ScheduleFragment instance;
    private static boolean isShifted = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_schedule, container, false);
        instance = this;

        listView = view.findViewById(R.id.list_tasks);
        alertCard = view.findViewById(R.id.card_alert);
        etName = view.findViewById(R.id.edit_task_name);
        etTime = view.findViewById(R.id.edit_task_time);
        Button btnAdd = view.findViewById(R.id.btn_add_task);

        etTime.setFocusable(false);
        etTime.setOnClickListener(v -> showTimePicker());

        btnAdd.setOnClickListener(v -> addTask());

        listView.setOnItemLongClickListener((parent, v, position, id) -> {
            myTasks.remove(position);
            refreshList();
            Toast.makeText(getContext(), "Task Removed", Toast.LENGTH_SHORT).show();
            return true;
        });

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // --- LOGIC FIX: Check SharedPreferences to see if Agent actually wants a shift ---
        if (getContext() != null) {
            SharedPreferences prefs = getContext().getSharedPreferences("SleepData", Context.MODE_PRIVATE);
            boolean mustShift = prefs.getBoolean("is_shifted_needed", false);

            if (mustShift) {
                triggerHighCaffeineShift();
            } else {
                triggerReset(); // Ensure we are NOT shifted if caffeine is 0 or low
            }
        }
        refreshList();
    }

    private void showTimePicker() {
        Calendar c = Calendar.getInstance();
        new TimePickerDialog(getContext(), (view, hour, min) -> {
            etTime.setText(String.format(Locale.getDefault(), "%02d:%02d", hour, min));
        }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show();
    }

    private void addTask() {
        String name = etName.getText().toString();
        String time = etTime.getText().toString();
        if(!name.isEmpty() && !time.isEmpty()) {
            // Intelligent categorization
            String category = (name.toLowerCase().contains("wake") || name.toLowerCase().contains("sleep")) ? "Sleep" : "General";
            Task t = new Task(name, time, category);

            // If the agent has shifted the schedule, apply it to new "Sleep" tasks instantly
            if (isShifted && category.equals("Sleep")) {
                shiftTask(t);
            }

            myTasks.add(t);
            refreshList();
            etName.setText(""); etTime.setText("");
        }
    }

    private void refreshList() {
        if (getContext() == null) return;
        displayList.clear();
        for (Task t : myTasks) {
            String status = t.isAffectedByCaffeine ? " [⚡ Agent Adjusted]" : "";
            displayList.add(t.time + " - " + t.name + status);
        }

        // --- UI FIX: Use simple_list_item_1 for high-contrast BOLD BLACK text ---
        if (adapter == null) {
            adapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_list_item_1, displayList);
            listView.setAdapter(adapter);
        } else {
            adapter.notifyDataSetChanged();
        }
    }

    public void triggerReset() {
        isShifted = false;
        if (alertCard != null) alertCard.setVisibility(View.GONE);
        // Note: Reverting existing tasks requires storing original times.
        // For the demo, this ensures new tasks and future shifts stay accurate.
        refreshList();
    }

    public void triggerHighCaffeineShift() {
        if (!isShifted) {
            for (Task t : myTasks) {
                // Targeted logic: Only shift Sleep/Wake tasks
                if ("Sleep".equals(t.category) && !t.isAffectedByCaffeine) {
                    shiftTask(t);
                }
            }
            isShifted = true;
            if (alertCard != null) alertCard.setVisibility(View.VISIBLE);
            refreshList();
        }
    }

    private void shiftTask(Task t) {
        try {
            String[] parts = t.time.split(":");
            int h = Integer.parseInt(parts[0].trim());
            int m = Integer.parseInt(parts[1].trim()) + 30;
            if (m >= 60) { m -= 60; h++; }
            t.time = String.format(Locale.getDefault(), "%02d:%02d", h, m);
            t.isAffectedByCaffeine = true;
        } catch (Exception e) {}
    }

    private void checkPersistentShift() {
        if (getContext() != null) {
            SharedPreferences prefs = getContext().getSharedPreferences("SleepData", Context.MODE_PRIVATE);
            if (prefs.getBoolean("is_shifted_needed", false)) {
                triggerHighCaffeineShift();
            }
        }
    }
}