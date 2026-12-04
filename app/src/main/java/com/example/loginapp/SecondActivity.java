package com.example.loginapp;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

public class SecondActivity extends AppCompatActivity implements TaskAdapter.OnTaskActionListener {

    private TextView tvDisplayUsername;
    private TextView tvTaskStats;
    private TextView tvEmptyState;
    private RecyclerView rvTasks;
    private Button btnFilterAll;
    private Button btnFilterPending;
    private Button btnFilterCompleted;
    private ImageButton btnClearCompleted;
    private FloatingActionButton fabAddTask;

    private TaskDatabaseHelper dbHelper;
    private TaskAdapter taskAdapter;
    private int currentFilter = 0; // 0 = همه، 1 = در حال انجام، 2 = انجام‌شده

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_second);

        initViews();
        setupUsernameHeader();

        dbHelper = new TaskDatabaseHelper(this);
        taskAdapter = new TaskAdapter(this);

        rvTasks.setLayoutManager(new LinearLayoutManager(this));
        rvTasks.setAdapter(taskAdapter);

        setupListeners();
        updateFilterButtonsUI();
        refreshTaskList();
    }

    private void initViews() {
        tvDisplayUsername = findViewById(R.id.tvDisplayUsername);
        tvTaskStats = findViewById(R.id.tvTaskStats);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        rvTasks = findViewById(R.id.rvTasks);
        btnFilterAll = findViewById(R.id.btnFilterAll);
        btnFilterPending = findViewById(R.id.btnFilterPending);
        btnFilterCompleted = findViewById(R.id.btnFilterCompleted);
        btnClearCompleted = findViewById(R.id.btnClearCompleted);
        fabAddTask = findViewById(R.id.fabAddTask);
    }

    private void setupUsernameHeader() {
        String username = getIntent().getStringExtra("EXTRA_USERNAME");
        if (username != null && !username.isEmpty()) {
            tvDisplayUsername.setText("نام کاربری: " + username);
        } else {
            tvDisplayUsername.setText("نام کاربری: mikibnsd");
        }
    }

    private void setupListeners() {
        fabAddTask.setOnClickListener(v -> showTaskDialog(null));

        btnFilterAll.setOnClickListener(v -> {
            currentFilter = 0;
            updateFilterButtonsUI();
            refreshTaskList();
        });

        btnFilterPending.setOnClickListener(v -> {
            currentFilter = 1;
            updateFilterButtonsUI();
            refreshTaskList();
        });

        btnFilterCompleted.setOnClickListener(v -> {
            currentFilter = 2;
            updateFilterButtonsUI();
            refreshTaskList();
        });

        btnClearCompleted.setOnClickListener(v -> confirmClearCompleted());
    }

    private void updateFilterButtonsUI() {
        int activeBg = ContextCompat.getColor(this, R.color.purple_500);
        int activeText = ContextCompat.getColor(this, R.color.white);
        int inactiveBg = ContextCompat.getColor(this, android.R.color.transparent);
        int inactiveText = ContextCompat.getColor(this, R.color.purple_500);

        Button[] buttons = {btnFilterAll, btnFilterPending, btnFilterCompleted};
        for (int i = 0; i < buttons.length; i++) {
            boolean isSelected = (i == currentFilter);
            buttons[i].setBackgroundColor(isSelected ? activeBg : inactiveBg);
            buttons[i].setTextColor(isSelected ? activeText : inactiveText);
        }
    }

    private void refreshTaskList() {
        List<Task> tasks = dbHelper.getTasks(currentFilter);
        taskAdapter.setTasks(tasks);

        if (tasks.isEmpty()) {
            tvEmptyState.setVisibility(View.VISIBLE);
            rvTasks.setVisibility(View.GONE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
            rvTasks.setVisibility(View.VISIBLE);
        }

        int[] stats = dbHelper.getTaskStats();
        tvTaskStats.setText("مدیریت کارهای شخصی • کل: " + stats[0] + " | انجام‌شده: " + stats[1]);
    }

    private void showTaskDialog(Task existingTask) {
        boolean isEdit = (existingTask != null);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_task, null);

        EditText etTitle = dialogView.findViewById(R.id.etTaskTitle);
        EditText etDescription = dialogView.findViewById(R.id.etTaskDescription);
        RadioGroup rgPriority = dialogView.findViewById(R.id.rgPriority);

        if (isEdit) {
            etTitle.setText(existingTask.getTitle());
            etDescription.setText(existingTask.getDescription());
            if (existingTask.getPriority() == Task.PRIORITY_HIGH) {
                rgPriority.check(R.id.rbHigh);
            } else if (existingTask.getPriority() == Task.PRIORITY_MEDIUM) {
                rgPriority.check(R.id.rbMedium);
            } else {
                rgPriority.check(R.id.rbLow);
            }
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(isEdit ? "ویرایش کار" : "افزودن کار جدید")
                .setView(dialogView)
                .setPositiveButton(isEdit ? "ذخیره تغییرات" : "افزودن", null)
                .setNegativeButton("انصراف", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button positiveBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positiveBtn.setOnClickListener(v -> {
                String title = etTitle.getText().toString().trim();
                String description = etDescription.getText().toString().trim();

                if (title.isEmpty()) {
                    etTitle.setError("لطفاً عنوان کار را وارد کنید");
                    return;
                }

                int priority = Task.PRIORITY_LOW;
                int checkedId = rgPriority.getCheckedRadioButtonId();
                if (checkedId == R.id.rbHigh) {
                    priority = Task.PRIORITY_HIGH;
                } else if (checkedId == R.id.rbMedium) {
                    priority = Task.PRIORITY_MEDIUM;
                }

                if (isEdit) {
                    existingTask.setTitle(title);
                    existingTask.setDescription(description);
                    existingTask.setPriority(priority);
                    dbHelper.updateTask(existingTask);
                    Toast.makeText(this, "کار با موفقیت ویرایش شد", Toast.LENGTH_SHORT).show();
                } else {
                    Task newTask = new Task(title, description, priority);
                    dbHelper.addTask(newTask);
                    Toast.makeText(this, "کار جدید ذخیره شد", Toast.LENGTH_SHORT).show();
                }

                refreshTaskList();
                dialog.dismiss();
            });
        });

        dialog.show();
    }

    private void confirmClearCompleted() {
        new AlertDialog.Builder(this)
                .setTitle("حذف کارهای انجام‌شده")
                .setMessage("آیا مطمئن هستید که می‌خواهید تمام کارهای انجام‌شده را برای همیشه حذف کنید؟")
                .setPositiveButton("بله، حذف شود", (dialog, which) -> {
                    int deletedCount = dbHelper.deleteCompletedTasks();
                    if (deletedCount > 0) {
                        Toast.makeText(this, deletedCount + " کار انجام‌شده حذف شد", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "کار انجام‌شده‌ای برای حذف وجود ندارد", Toast.LENGTH_SHORT).show();
                    }
                    refreshTaskList();
                })
                .setNegativeButton("خیر", null)
                .show();
    }

    @Override
    public void onToggleComplete(Task task, boolean isCompleted) {
        task.setCompleted(isCompleted);
        dbHelper.setTaskCompleted(task.getId(), isCompleted);
        refreshTaskList();
    }

    @Override
    public void onEditTask(Task task) {
        showTaskDialog(task);
    }

    @Override
    public void onDeleteTask(Task task) {
        new AlertDialog.Builder(this)
                .setTitle("حذف کار")
                .setMessage("آیا از حذف «" + task.getTitle() + "» مطمئن هستید؟")
                .setPositiveButton("حذف", (dialog, which) -> {
                    dbHelper.deleteTask(task.getId());
                    Toast.makeText(this, "کار حذف شد", Toast.LENGTH_SHORT).show();
                    refreshTaskList();
                })
                .setNegativeButton("انصراف", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        if (dbHelper != null) {
            dbHelper.close();
        }
        super.onDestroy();
    }
}
