package com.example.loginapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * مدیریت پایگاه داده SQLite برای ذخیره‌سازی دائم کارهای شخصی
 */
public class TaskDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "tasks_db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_TASKS = "tasks";
    private static final String COL_ID = "id";
    private static final String COL_TITLE = "title";
    private static final String COL_DESCRIPTION = "description";
    private static final String COL_PRIORITY = "priority";
    private static final String COL_IS_COMPLETED = "is_completed";
    private static final String COL_CREATED_AT = "created_at";

    public TaskDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTableQuery = "CREATE TABLE " + TABLE_TASKS + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TITLE + " TEXT NOT NULL, "
                + COL_DESCRIPTION + " TEXT, "
                + COL_PRIORITY + " INTEGER DEFAULT 0, "
                + COL_IS_COMPLETED + " INTEGER DEFAULT 0, "
                + COL_CREATED_AT + " INTEGER NOT NULL"
                + ")";
        db.execSQL(createTableQuery);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_TASKS);
        onCreate(db);
    }

    /**
     * افزودن یک کار جدید به دیتابیس
     */
    public long addTask(Task task) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_TITLE, task.getTitle());
        values.put(COL_DESCRIPTION, task.getDescription());
        values.put(COL_PRIORITY, task.getPriority());
        values.put(COL_IS_COMPLETED, task.isCompleted() ? 1 : 0);
        values.put(COL_CREATED_AT, task.getCreatedAt());

        long id = db.insert(TABLE_TASKS, null, values);
        task.setId(id);
        return id;
    }

    /**
     * دریافت لیست کارها با امکان فیلتر وضعیت
     * filter: 0 = همه، 1 = انجام‌نشده، 2 = انجام‌شده
     */
    public List<Task> getTasks(int filter) {
        List<Task> taskList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String selection = null;
        String[] selectionArgs = null;
        if (filter == 1) {
            selection = COL_IS_COMPLETED + " = ?";
            selectionArgs = new String[]{"0"};
        } else if (filter == 2) {
            selection = COL_IS_COMPLETED + " = ?";
            selectionArgs = new String[]{"1"};
        }

        String orderBy = COL_IS_COMPLETED + " ASC, " + COL_PRIORITY + " DESC, " + COL_CREATED_AT + " DESC";

        try (Cursor cursor = db.query(TABLE_TASKS, null, selection, selectionArgs, null, null, orderBy)) {
            if (cursor.moveToFirst()) {
                int idIdx = cursor.getColumnIndexOrThrow(COL_ID);
                int titleIdx = cursor.getColumnIndexOrThrow(COL_TITLE);
                int descIdx = cursor.getColumnIndexOrThrow(COL_DESCRIPTION);
                int priorityIdx = cursor.getColumnIndexOrThrow(COL_PRIORITY);
                int completedIdx = cursor.getColumnIndexOrThrow(COL_IS_COMPLETED);
                int createdIdx = cursor.getColumnIndexOrThrow(COL_CREATED_AT);

                do {
                    Task task = new Task(
                            cursor.getLong(idIdx),
                            cursor.getString(titleIdx),
                            cursor.getString(descIdx),
                            cursor.getInt(priorityIdx),
                            cursor.getInt(completedIdx) == 1,
                            cursor.getLong(createdIdx)
                    );
                    taskList.add(task);
                } while (cursor.moveToNext());
            }
        }
        return taskList;
    }

    /**
     * ویرایش اطلاعات یک کار موجود
     */
    public int updateTask(Task task) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_TITLE, task.getTitle());
        values.put(COL_DESCRIPTION, task.getDescription());
        values.put(COL_PRIORITY, task.getPriority());
        values.put(COL_IS_COMPLETED, task.isCompleted() ? 1 : 0);

        return db.update(TABLE_TASKS, values, COL_ID + " = ?", new String[]{String.valueOf(task.getId())});
    }

    /**
     * تغییر وضعیت انجام شدن / نشدن کار
     */
    public void setTaskCompleted(long taskId, boolean isCompleted) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_IS_COMPLETED, isCompleted ? 1 : 0);
        db.update(TABLE_TASKS, values, COL_ID + " = ?", new String[]{String.valueOf(taskId)});
    }

    /**
     * حذف یک کار از دیتابیس
     */
    public void deleteTask(long taskId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_TASKS, COL_ID + " = ?", new String[]{String.valueOf(taskId)});
    }

    /**
     * حذف همه کارهای انجام‌شده
     */
    public int deleteCompletedTasks() {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLE_TASKS, COL_IS_COMPLETED + " = ?", new String[]{"1"});
    }

    /**
     * دریافت آمار کلی کارها: [کل کارها، کارهای انجام‌شده]
     */
    public int[] getTaskStats() {
        SQLiteDatabase db = this.getReadableDatabase();
        int total = 0;
        int completed = 0;

        try (Cursor c = db.rawQuery("SELECT COUNT(*), SUM(CASE WHEN " + COL_IS_COMPLETED + " = 1 THEN 1 ELSE 0 END) FROM " + TABLE_TASKS, null)) {
            if (c.moveToFirst()) {
                total = c.getInt(0);
                completed = c.isNull(1) ? 0 : c.getInt(1);
            }
        }
        return new int[]{total, completed};
    }
}
