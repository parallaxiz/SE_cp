package com.example.sleepagentapp;

import android.graphics.Color;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.ViewHolder> {
    private List<Task> tasks;
    private OnTaskLongClickListener longClickListener;

    public interface OnTaskLongClickListener {
        void onTaskLongClick(int position);
    }

    public TaskAdapter(List<Task> tasks, OnTaskLongClickListener listener) {
        this.tasks = tasks;
        this.longClickListener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_2, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Task task = tasks.get(position);

        holder.text1.setText(task.time + " — " + task.name);
        holder.text1.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_high_emphasis));
        holder.text1.setTypeface(null, Typeface.BOLD);
        holder.text1.setTextSize(18f);

        String info = "Category: " + task.category + (task.isAffectedByCaffeine ? " (⚡ Adjusted by Agent)" : "");
        holder.text2.setText(info);
        if (task.isAffectedByCaffeine) {
            holder.text2.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.primary_purple));
        } else {
            holder.text2.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_medium_emphasis));
        }

        holder.itemView.setOnLongClickListener(v -> {
            if (longClickListener != null) {
                longClickListener.onTaskLongClick(position);
            }
            return true;
        });
    }

    @Override
    public int getItemCount() { return tasks.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView text1, text2;
        ViewHolder(View v) {
            super(v);
            text1 = v.findViewById(android.R.id.text1);
            text2 = v.findViewById(android.R.id.text2);
        }
    }
}