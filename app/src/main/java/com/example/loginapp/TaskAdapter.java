package com.example.loginapp;

import android.content.Context;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * آداپتور نمایش لیست کارهای شخصی در RecyclerView
 */
public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {

    public interface OnTaskActionListener {
        void onToggleComplete(Task task, boolean isCompleted);
        void onEditTask(Task task);
        void onDeleteTask(Task task);
    }

    private final List<Task> tasks = new ArrayList<>();
    private final OnTaskActionListener listener;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault());

    public TaskAdapter(OnTaskActionListener listener) {
        this.listener = listener;
    }

    public void setTasks(List<Task> newTasks) {
        tasks.clear();
        tasks.addAll(newTasks);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        Task task = tasks.get(position);
        Context context = holder.itemView.getContext();

        holder.tvTitle.setText(task.getTitle());

        if (task.getDescription() != null && !task.getDescription().trim().isEmpty()) {
            holder.tvDescription.setVisibility(View.VISIBLE);
            holder.tvDescription.setText(task.getDescription());
        } else {
            holder.tvDescription.setVisibility(View.GONE);
        }

        holder.tvDate.setText(dateFormat.format(new Date(task.getCreatedAt())));

        // تنظیم رنگ و متن اولویت
        int priorityColorRes;
        String priorityLabel;
        if (task.getPriority() == Task.PRIORITY_HIGH) {
            priorityColorRes = R.color.priority_high;
            priorityLabel = "اولویت: بالا";
        } else if (task.getPriority() == Task.PRIORITY_MEDIUM) {
            priorityColorRes = R.color.priority_medium;
            priorityLabel = "اولویت: متوسط";
        } else {
            priorityColorRes = R.color.priority_low;
            priorityLabel = "اولویت: عادی";
        }
        int priorityColor = ContextCompat.getColor(context, priorityColorRes);
        holder.viewPriorityBar.setBackgroundColor(priorityColor);
        holder.tvPriority.setBackgroundColor(priorityColor);
        holder.tvPriority.setText(priorityLabel);

        // اعمال خط‌خوردگی روی عنوان در صورت انجام شدن کار
        if (task.isCompleted()) {
            holder.tvTitle.setPaintFlags(holder.tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            holder.tvTitle.setAlpha(0.55f);
        } else {
            holder.tvTitle.setPaintFlags(holder.tvTitle.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            holder.tvTitle.setAlpha(1.0f);
        }

        // جلوگیری از فراخوانی ناخواسته لیسنر هنگام بازیافت ویو
        holder.cbCompleted.setOnCheckedChangeListener(null);
        holder.cbCompleted.setChecked(task.isCompleted());
        holder.cbCompleted.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (listener != null) {
                listener.onToggleComplete(task, isChecked);
            }
        });

        holder.btnEdit.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEditTask(task);
            }
        });

        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDeleteTask(task);
            }
        });
    }

    @Override
    public int getItemCount() {
        return tasks.size();
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder {
        View viewPriorityBar;
        CheckBox cbCompleted;
        TextView tvTitle;
        TextView tvDescription;
        TextView tvPriority;
        TextView tvDate;
        ImageButton btnEdit;
        ImageButton btnDelete;

        TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            viewPriorityBar = itemView.findViewById(R.id.viewPriorityBar);
            cbCompleted = itemView.findViewById(R.id.cbTaskCompleted);
            tvTitle = itemView.findViewById(R.id.tvTaskTitle);
            tvDescription = itemView.findViewById(R.id.tvTaskDescription);
            tvPriority = itemView.findViewById(R.id.tvTaskPriority);
            tvDate = itemView.findViewById(R.id.tvTaskDate);
            btnEdit = itemView.findViewById(R.id.btnEditTask);
            btnDelete = itemView.findViewById(R.id.btnDeleteTask);
        }
    }
}
