package com.example.sleepagentapp;

import android.app.AlertDialog;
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
import android.widget.Spinner;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ScheduleFragment extends Fragment {

    private RecyclerView recyclerView;
    private TaskAdapter adapter;
    private static List<Task> myTasks = new ArrayList<>();

    private EditText etName, etTime;
    private Spinner spinnerCategory;
    private CardView alertCard;
    public static ScheduleFragment instance;
    private static boolean isShifted = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_schedule, container, false);
        instance = this;

        recyclerView = view.findViewById(R.id.recycler_tasks);
        alertCard = view.findViewById(R.id.card_alert);
        etName = view.findViewById(R.id.edit_task_name);
        etTime = view.findViewById(R.id.edit_task_time);
        spinnerCategory = view.findViewById(R.id.spinner_category);
        Button btnAdd = view.findViewById(R.id.btn_add_task);

        etTime.setFocusable(false);
        etTime.setOnClickListener(v -> showTimePicker());

        btnAdd.setOnClickListener(v -> addTask());

        adapter = new TaskAdapter(myTasks, position -> showDeleteDialog(position));
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        // Add some default tasks if list is empty
        if (myTasks.isEmpty()) {
            myTasks.add(new Task("Wake Up", "07:00", "Sleep"));
            myTasks.add(new Task("Gym", "08:00", "Health"));
            myTasks.add(new Task("Work", "09:00", "Work"));
            myTasks.add(new Task("Sleep", "23:00", "Sleep"));
        }

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        checkPersistentShift();
    }

    private void showTimePicker() {
        Calendar c = Calendar.getInstance();
        new TimePickerDialog(getContext(), (v, hour, min) -> {
            etTime.setText(String.format(Locale.getDefault(), "%02d:%02d", hour, min));
        }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show();
    }

    private void addTask() {
        String name = etName.getText().toString().trim();
        String time = etTime.getText().toString().trim();
        String category = spinnerCategory.getSelectedItem().toString();
        
        if(!name.isEmpty() && !time.isEmpty()) {
            Task t = new Task(name, time, category);

            if (isShifted && category.equals("Sleep")) {
                shiftTask(t);
            }

            myTasks.add(t);
            adapter.notifyItemInserted(myTasks.size() - 1);
            etName.setText(""); etTime.setText("");
        } else {
            Toast.makeText(getContext(), "Please enter both name and time", Toast.LENGTH_SHORT).show();
        }
    }

    private void showDeleteDialog(int position) {
        new AlertDialog.Builder(getContext())
                .setTitle("Delete Task")
                .setMessage("Are you sure you want to delete this task?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    myTasks.remove(position);
                    adapter.notifyItemRemoved(position);
                    adapter.notifyItemRangeChanged(position, myTasks.size());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    public void triggerReset() {
        isShifted = false;
        if (alertCard != null) alertCard.setVisibility(View.GONE);
        for (Task t : myTasks) {
            t.time = t.originalTime;
            t.isAffectedByCaffeine = false;
        }
        if (adapter != null) adapter.notifyDataSetChanged();
    }

    public void triggerHighCaffeineShift() {
        if (!isShifted) {
            for (Task t : myTasks) {
                if ("Sleep".equals(t.category) && !t.isAffectedByCaffeine) {
                    shiftTask(t);
                }
            }
            isShifted = true;
            if (alertCard != null) alertCard.setVisibility(View.VISIBLE);
            if (adapter != null) adapter.notifyDataSetChanged();
        }
    }

    private void shiftTask(Task t) {
        try {
            String[] parts = t.time.split(":");
            int h = Integer.parseInt(parts[0].trim());
            int m = Integer.parseInt(parts[1].trim()) + 30;
            if (m >= 60) {
                m -= 60;
                h = (h + 1) % 24;
            }
            t.time = String.format(Locale.getDefault(), "%02d:%02d", h, m);
            t.isAffectedByCaffeine = true;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void checkPersistentShift() {
        if (getContext() != null) {
            SharedPreferences prefs = getContext().getSharedPreferences("SleepData", Context.MODE_PRIVATE);
            boolean mustShift = prefs.getBoolean("is_shifted_needed", false);
            if (mustShift) {
                triggerHighCaffeineShift();
            } else {
                triggerReset();
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        instance = null;
    }
}