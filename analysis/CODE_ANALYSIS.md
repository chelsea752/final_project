# تحلیل و آنالیز کامل کدهای پروژه (Full Code Analysis)

این سند شامل تحلیل جامع، خط‌به‌خط و ساختاری تمامی فایل‌های سورس کد پروژه اندروید (صفحه ورود + اپلیکیشن مدیریت کارهای شخصی با ذخیره‌سازی دائم SQLite) است.

---

## ۱. معماری کلی و جریان اجرای برنامه

```mermaid
flowchart TD
    A["MainActivity: ورود نام کاربری و رمز"] --> B{"اعتبارسنجی:<br/>mikibnsd / 2191752"}
    B -- "اشتباه" --> C["نمایش Toast:<br/>نام یا رمز عبور اشتباه است"]
    B -- "درست" --> D["ایجاد Intent و ارسال EXTRA_USERNAME"]
    D --> E["SecondActivity: نمایش نام کاربری: mikibnsd در بالا"]
    E --> F["TaskDatabaseHelper: خواندن کارها از دیتابیس SQLite"]
    F --> G["TaskAdapter + RecyclerView: نمایش کارت‌های کارها"]
    G --> H["عملیات کاربر: افزودن / ویرایش / تیک زدن / حذف / فیلتر"]
    H --> F
```

---

## ۲. آنالیز صفحه ورود — `MainActivity.java`

این کلاس مسئول دریافت اطلاعات کاربر، اعتبارسنجی و انتقال به اکتیویتی دوم است:

* **تعریف ویجت‌ها و اطلاعات معتبر ثابت:**
  - `etUsername`، `etPassword` و `btnLogin` به المان‌های XML متصل می‌شوند.
  - `VALID_USERNAME = "mikibnsd"` و `VALID_PASSWORD = "2191752"` با کلیدواژه `final` ثابت نگه داشته می‌شوند.
* **دریافت و تمیزسازی ورودی (`onClick`):**
  - با `.getText().toString().trim()` متن کاربر خوانده شده و فاصله‌های اضافی ابتدا و انتهای آن حذف می‌شوند.
* **بررسی شرط ورود و انتقال:**
  - با متد `.equals()` محتوای رشته‌ها مقایسه می‌شود (در جاوا برای مقایسه متن نباید از `==` استفاده کرد).
  - در صورت صحت، یک `Intent` به مقصد `SecondActivity` ساخته شده و نام کاربری با کلید `"EXTRA_USERNAME"` به آن ضمیمه می‌شود (`intent.putExtra(...)`).
  - در صورت خطا، پیام `Toast` با متن **«نام یا رمز عبور اشتباه است»** نمایش داده می‌شود.

---

## ۳. آنالیز مدل داده — `Task.java`

این کلاس ساختار یک «کار شخصی» را در برنامه مدل‌سازی می‌کند:

* **ثابت‌های اولویت:**
  - `PRIORITY_LOW = 0` (عادی)
  - `PRIORITY_MEDIUM = 1` (متوسط)
  - `PRIORITY_HIGH = 2` (بالا)
* **فیلدهای اصلی:**
  - `id` (`long`): شناسه یکتا در دیتابیس
  - `title` (`String`): عنوان کار
  - `description` (`String`): توضیحات اختیاری
  - `priority` (`int`): سطح اولویت
  - `isCompleted` (`boolean`): وضعیت انجام شدن یا نشدن
  - `createdAt` (`long`): زمان ساخت کار بر حسب میلی‌ثانیه (`System.currentTimeMillis()`)
* **سازنده‌ها (Constructors) و Getter/Setterها:**
  - سازنده اول برای ساخت شیء هنگام خواندن از دیتابیس (همراه با `id` و `createdAt`).
  - سازنده دوم برای ساخت کار جدید توسط کاربر (با مقدار اولیه `isCompleted = false` و ثبت زمان لحظه‌ای).

---

## ۴. آنالیز ذخیره‌سازی دائم (SQLite) — `TaskDatabaseHelper.java`

این کلاس از `SQLiteOpenHelper` ارث‌بری کرده و مسئول **ذخیره و بازیابی دائمی اطلاعات** در فایل `tasks_db` روی حافظه داخلی گوشی است:

* **`onCreate(SQLiteDatabase db)`:**
  - هنگام اولین اجرای برنامه، جدول `tasks` را با ستون‌های زیر می‌سازد:
    - `id INTEGER PRIMARY KEY AUTOINCREMENT` (تولید خودکار شناسه یکتا)
    - `title TEXT NOT NULL`
    - `description TEXT`
    - `priority INTEGER DEFAULT 0`
    - `is_completed INTEGER DEFAULT 0` (در SQLite بولین با `0` و `1` ذخیره می‌شود)
    - `created_at INTEGER NOT NULL`
* **`addTask(Task task)`:**
  - مقادیر کار را داخل `ContentValues` قرار داده و با `db.insert(...)` در دیتابیس ذخیره می‌کند و `id` تولیدشده را روی شیء `task` ست می‌کند.
* **`getTasks(int filter)`:**
  - بر اساس فیلتر انتخاب‌شده (`0`: همه، `1`: فقط انجام‌نشده با `is_completed = 0`، `2`: فقط انجام‌شده با `is_completed = 1`) کوئری می‌زند.
  - نتایج را به ترتیب **انجام‌نشده‌ها در بالا (`is_completed ASC`)، اولویت بالاتر (`priority DESC`) و جدیدترین زمان (`created_at DESC`)** مرتب می‌کند.
  - از `try (Cursor cursor = ...)` استفاده شده تا منابع `Cursor` همیشه به صورت ایمن بسته شوند و نشت حافظه (Memory Leak) رخ ندهد.
* **`updateTask(Task task)` و `setTaskCompleted(long taskId, boolean isCompleted)`:**
  - با دستور `db.update(...)` و شرط `id = ?` تغییرات ویرایش یا تیک خوردن کار را در دیتابیس ثبت می‌کنند.
* **`deleteTask(long taskId)` و `deleteCompletedTasks()`:**
  - حذف یک کار خاص بر اساس `id` یا حذف یک‌جای تمام رکوردهایی که `is_completed = 1` دارند.
* **`getTaskStats()`:**
  - با یک کوئری تجمیعی `SELECT COUNT(*), SUM(CASE WHEN is_completed = 1 THEN 1 ELSE 0 END) FROM tasks` تعداد کل کارها و تعداد کارهای انجام‌شده را در یک رفت‌وبرگشت به دیتابیس محاسبه می‌کند.

---

## ۵. آنالیز آداپتور لیست — `TaskAdapter.java`

مسئول نمایش هر کار در `RecyclerView` است:

* **رابط `OnTaskActionListener`:**
  - ارتباط تمیز بین کارت‌های لیست و `SecondActivity` را با سه متد `onToggleComplete`، `onEditTask` و `onDeleteTask` برقرار می‌کند.
* **`onBindViewHolder`:**
  - اگر توضیحات خالی باشد، `tvTaskDescription` را `View.GONE` می‌کند تا فضای اضافی اشغال نشود.
  - تاریخ `createdAt` را با `SimpleDateFormat("yyyy/MM/dd HH:mm", ...)` فرمت‌دهی می‌کند.
  - رنگ نوار کناری (`viewPriorityBar`) و برچسب اولویت (`tvTaskPriority`) را بر اساس سطح اولویت (قرمز برای بالا، نارنجی برای متوسط، سبز برای عادی) تنظیم می‌کند.
  - در صورت انجام شدن کار، با `Paint.STRIKE_THRU_TEXT_FLAG` روی عنوان خط می‌کشد و شفافیت آن را `0.55f` می‌کند.
  - **نکته کلیدی RecyclerView:** قبل از تغییر وضعیت چک‌باکس، `cbCompleted.setOnCheckedChangeListener(null)` قرار داده شده تا هنگام بازیافت کارت‌ها در اسکرول، رویداد تغییر اشتباه اجرا نشود.

---

## ۶. آنالیز صفحه مدیریت کارها — `SecondActivity.java`

* **`setupUsernameHeader()`:**
  - نام کاربری را از `Intent` گرفته و در `tvDisplayUsername` بالای صفحه به شکل **`نام کاربری: mikibnsd`** نمایش می‌دهد.
* **`refreshTaskList()`:**
  - لیست کارها را متناسب با `currentFilter` از `dbHelper` می‌گیرد، به `taskAdapter` می‌دهد، در صورت خالی بودن لیست پیام `tvEmptyState` را نشان می‌دهد و نوار آمار (`tvTaskStats`) را بروزرسانی می‌کند.
* **`showTaskDialog(Task existingTask)`:**
  - یک پنجره `AlertDialog` مشترک برای **افزودن** (`existingTask == null`) و **ویرایش** (`existingTask != null`) می‌سازد.
  - روی دکمه مثبت در `setOnShowListener` کنترل دستی گذاشته شده تا اگر کاربر عنوان را خالی گذاشت، `etTitle.setError(...)` نمایش داده شود و دیالوگ بسته نشود.
* **مدیریت حذف و پاکسازی:**
  - برای حذف تکی (`onDeleteTask`) و حذف گروهی انجام‌شده‌ها (`confirmClearCompleted`) ابتدا پنجره تایید `AlertDialog` نمایش داده می‌شود تا از حذف تصادفی جلوگیری شود.
* **`onDestroy()`:**
  - اتصال `dbHelper.close()` را هنگام بسته شدن اکتیویتی آزاد می‌کند.

---

## ۷. آنالیز فایل‌های چیدمان (XML Layouts) و مانیفست

* **`activity_main.xml`**: فرم ورود وسط‌چین با `LinearLayout` و فیلد رمز با `inputType="textPassword"`.
* **`activity_second.xml`**: ریشه `CoordinatorLayout` شامل هدر سفید در بالا (`tvDisplayUsername` + آمار)، نوار ۳ دکمه فیلتر + آیکون پاکسازی، لیست `RecyclerView` و دکمه شناور `FloatingActionButton` در پایین.
* **`item_task.xml`**: کارت هر کار با `MaterialCardView` شامل نوار رنگی اولویت، چک‌باکس، عنوان، توضیحات، برچسب اولویت، تاریخ و دکمه‌های ویرایش/حذف.
* **`dialog_add_task.xml`**: فرم داخل دیالوگ با دو `EditText` (عنوان و توضیحات) و `RadioGroup` سه‌تایی برای انتخاب اولویت.
* **`AndroidManifest.xml`**: تعریف `MainActivity` به عنوان صفحه شروع (`MAIN` / `LAUNCHER`) و `SecondActivity` با `exported="false"` برای امنیت بیشتر.
