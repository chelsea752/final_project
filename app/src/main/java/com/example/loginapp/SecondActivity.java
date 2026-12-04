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

    // تعریف المان‌های رابط کاربری صفحه مدیریت کارها
    private TextView tvDisplayUsername;
    private TextView tvTaskStats;
    private TextView tvEmptyState;
    private RecyclerView rvTasks;
    private Button btnFilterAll;
    private Button btnFilterPending;
    private Button btnFilterCompleted;
    private ImageButton btnClearCompleted;
    private FloatingActionButton fabAddTask;

    // تعریف دیتابیس دائمی SQLite، آداپتور لیست و وضعیت فیلتر فعلی
    private TaskDatabaseHelper dbHelper;
    private TaskAdapter taskAdapter;
    private int currentFilter = 0; // 0 = همه، 1 = در حال انجام، 2 = انجام‌شده

    // متد شروع و راه‌اندازی اولیه اکتیویتی دوم
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_second);

        initViews();
        setupUsernameHeader();

        // آماده‌سازی دیتابیس و آداپتور نمایش لیست کارها
        dbHelper = new TaskDatabaseHelper(this);
        taskAdapter = new TaskAdapter(this);

        // تنظیم چیدمان عمودی برای لیست کارها
        rvTasks.setLayoutManager(new LinearLayoutManager(this));
        rvTasks.setAdapter(taskAdapter);

        setupListeners();
        updateFilterButtonsUI();
        refreshTaskList();
    }

    // متصل کردن المان‌های طراحی XML به متغیرهای جاوا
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

    // دریافت نام کاربری از صفحه ورود و نمایش آن در بالای صفحه
    private void setupUsernameHeader() {
        String username = getIntent().getStringExtra("EXTRA_USERNAME");
        if (username != null && !username.isEmpty()) {
            tvDisplayUsername.setText("نام کاربری: " + username);
        } else {
            tvDisplayUsername.setText("نام کاربری: mikibnsd");
        }
    }

    // تنظیم رویداد کلیک برای دکمه افزودن، دکمه‌های فیلتر و دکمه پاکسازی
    private void setupListeners() {
        // باز کردن پنجره افزودن کار جدید با زدن دکمه +
        fabAddTask.setOnClickListener(v -> showTaskDialog(null));

        // فیلتر نمایش همه کارها
        btnFilterAll.setOnClickListener(v -> {
            currentFilter = 0;
            updateFilterButtonsUI();
            refreshTaskList();
        });

        // فیلتر نمایش کارهای در حال انجام
        btnFilterPending.setOnClickListener(v -> {
            currentFilter = 1;
            updateFilterButtonsUI();
            refreshTaskList();
        });

        // فیلتر نمایش کارهای انجام‌شده
        btnFilterCompleted.setOnClickListener(v -> {
            currentFilter = 2;
            updateFilterButtonsUI();
            refreshTaskList();
        });

        // حذف تمام کارهای انجام‌شده با تایید کاربر
        btnClearCompleted.setOnClickListener(v -> confirmClearCompleted());
    }

    // تغییر رنگ دکمه فیلتر انتخاب‌شده برای مشخص شدن حالت فعال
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

    // خواندن مجدد لیست کارها از دیتابیس و بروزرسانی آمار بالای صفحه
    private void refreshTaskList() {
        List<Task> tasks = dbHelper.getTasks(currentFilter);
        taskAdapter.setTasks(tasks);

        // اگر لیستی وجود نداشت پیام «هیچ کاری ثبت نشده» را نمایش بده
        if (tasks.isEmpty()) {
            tvEmptyState.setVisibility(View.VISIBLE);
            rvTasks.setVisibility(View.GONE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
            rvTasks.setVisibility(View.VISIBLE);
        }

        // بروزرسانی تعداد کل کارها و کارهای انجام‌شده
        int[] stats = dbHelper.getTaskStats();
        tvTaskStats.setText("مدیریت کارهای شخصی • کل: " + stats[0] + " | انجام‌شده: " + stats[1]);
    }

    // نمایش پنجره دیالوگ برای افزودن کار جدید یا ویرایش کار موجود
    private void showTaskDialog(Task existingTask) {
        boolean isEdit = (existingTask != null);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_task, null);

        EditText etTitle = dialogView.findViewById(R.id.etTaskTitle);
        EditText etDescription = dialogView.findViewById(R.id.etTaskDescription);
        RadioGroup rgPriority = dialogView.findViewById(R.id.rgPriority);

        // اگر در حالت ویرایش هستیم، اطلاعات قبلی کار را در فیلدها قرار بده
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

        // اعتبارسنجی عنوان و ذخیره کار در دیتابیس هنگام کلیک روی دکمه تایید
        dialog.setOnShowListener(d -> {
            Button positiveBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positiveBtn.setOnClickListener(v -> {
                String title = etTitle.getText().toString().trim();
                String description = etDescription.getText().toString().trim();

                // جلوگیری از ثبت کار بدون عنوان
                if (title.isEmpty()) {
                    etTitle.setError("لطفاً عنوان کار را وارد کنید");
                    return;
                }

                // تشخیص اولویت انتخاب‌شده توسط کاربر
                int priority = Task.PRIORITY_LOW;
                int checkedId = rgPriority.getCheckedRadioButtonId();
                if (checkedId == R.id.rbHigh) {
                    priority = Task.PRIORITY_HIGH;
                } else if (checkedId == R.id.rbMedium) {
                    priority = Task.PRIORITY_MEDIUM;
                }

                if (isEdit) {
                    // بروزرسانی کار موجود در دیتابیس
                    existingTask.setTitle(title);
                    existingTask.setDescription(description);
                    existingTask.setPriority(priority);
                    dbHelper.updateTask(existingTask);
                    Toast.makeText(this, "کار با موفقیت ویرایش شد", Toast.LENGTH_SHORT).show();
                } else {
                    // ثبت کار جدید در دیتابیس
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

    // نمایش پنجره تایید برای حذف یک‌جای تمام کارهای انجام‌شده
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

    // این بخش برای تغییر وضعیت انجام شدن یا نشدن کار (تیک چک‌باکس) است
    @Override
    public void onToggleComplete(Task task, boolean isCompleted) {
        task.setCompleted(isCompleted);
        dbHelper.setTaskCompleted(task.getId(), isCompleted);
        refreshTaskList();
    }

    // این بخش برای ویرایش کردن کار انتخاب‌شده است
    @Override
    public void onEditTask(Task task) {
        showTaskDialog(task);
    }

    // این بخش برای حذف یک کار مشخص پس از تایید کاربر است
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

    // بستن ایمن دیتابیس هنگام بسته شدن صفحه برای جلوگیری از مصرف اضافه حافظه
    @Override
    protected void onDestroy() {
        if (dbHelper != null) {
            dbHelper.close();
        }
        super.onDestroy();
    }
}
