package com.smartgamingsaver.beta

import android.app.Activity
import android.content.ComponentName
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.graphics.Color
import android.graphics.Typeface
import android.widget.Toast
import rikka.shizuku.Shizuku
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var output: TextView
    private lateinit var packagesInput: EditText
    private val prefs by lazy { getSharedPreferences("gaming_saver", MODE_PRIVATE) }
    private val requestCode = 4102
    @Volatile private var commandService: ICommandService? = null
    @Volatile private var serviceReady = CountDownLatch(1)
    @Volatile private var serviceBound = false

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(ComponentName(packageName, ShellUserService::class.java.name))
            .daemon(false)
            .processNameSuffix("command")
            .debuggable(false)
            .version(1)
    }

    private val userServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            commandService = ICommandService.Stub.asInterface(binder)
            serviceReady.countDown()
            runOnUiThread { log("سرویس دستوری Shizuku متصل شد.") }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            commandService = null
            serviceBound = false
            serviceReady = CountDownLatch(1)
            runOnUiThread { updateStatus() }
        }
    }

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { code, grantResult ->
        if (code == requestCode) {
            updateStatus()
            toast(if (grantResult == android.content.pm.PackageManager.PERMISSION_GRANTED) "مجوز Shizuku فعال شد" else "مجوز داده نشد")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        buildUi()
        updateStatus()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        if (serviceBound) {
            try { Shizuku.unbindUserService(userServiceArgs, userServiceConnection, true) } catch (_: Exception) {}
            serviceBound = false
        }
        super.onDestroy()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 22)
            setBackgroundColor(Color.rgb(9, 9, 15))
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val title = TextView(this).apply {
            text = "SMART GAMING SAVER"
            textSize = 23f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
        }
        val subtitle = TextView(this).apply {
            text = "نسخه آزمایشی 0.1 • HyperOS / Android"
            textSize = 13f; setTextColor(Color.LTGRAY)
        }
        status = TextView(this).apply {
            textSize = 15f; setTextColor(Color.rgb(190, 170, 255)); setPadding(0, 24, 0, 18)
        }
        content.addView(title)
        content.addView(subtitle)
        content.addView(status)
        content.addView(actionButton("درخواست مجوز Shizuku") { requestShizuku() })
        content.addView(actionButton("اعمال ۱۲۰ هرتز") { setRefresh120() })
        content.addView(actionButton("بازگردانی نرخ نوسازی قبلی") { restoreRefresh() })

        val warning = TextView(this).apply {
            text = "مدیریت برنامه‌های پس‌زمینه (آزمایشی)\nفقط نام بسته برنامه‌های ثالثی را وارد کن که خودت انتخاب کرده‌ای؛ هر نام را در یک خط بنویس. سرویس‌های گوگل، لانچر، System UI و برنامه‌های سیستمی در این نسخه مسدود هستند. توقف اجباری ممکن است اعلان‌ها و همگام‌سازی آن برنامه را تا اجرای دوباره متوقف کند."
            textSize = 13f; setTextColor(Color.LTGRAY); setPadding(0, 24, 0, 10)
        }
        content.addView(warning)
        packagesInput = EditText(this).apply {
            hint = "مثال: com.example.app"
            setHintTextColor(Color.GRAY); setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(35, 35, 48)); minLines = 3; gravity = Gravity.TOP
            setPadding(12, 12, 12, 12)
        }
        content.addView(packagesInput, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        content.addView(actionButton("توقف برنامه‌های انتخاب‌شده") { stopSelectedApps() })
        output = TextView(this).apply {
            text = "گزارش عملیات اینجا نمایش داده می‌شود."
            textSize = 12f; setTextColor(Color.LTGRAY); setPadding(0, 20, 0, 20)
        }
        content.addView(output)
        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)
    }

    private fun actionButton(label: String, action: () -> Unit): Button = Button(this).apply {
        text = label
        setTextColor(Color.WHITE)
        setBackgroundColor(Color.rgb(92, 55, 160))
        isAllCaps = false
        setOnClickListener { action() }
        val p = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        p.setMargins(0, 7, 0, 7)
        layoutParams = p
    }

    private fun requestShizuku() {
        try {
            if (Shizuku.isPreV11()) { toast("نسخه Shizuku قدیمی است؛ آن را به‌روز کن"); return }
            when {
                Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED -> toast("مجوز از قبل فعال است")
                Shizuku.shouldShowRequestPermissionRationale() -> Shizuku.requestPermission(requestCode)
                else -> Shizuku.requestPermission(requestCode)
            }
        } catch (e: Exception) { log("خطا در درخواست مجوز: ${e.message}") }
        updateStatus()
    }

    private fun updateStatus() {
        val running = try { Shizuku.pingBinder() } catch (_: Exception) { false }
        val granted = try { Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED } catch (_: Exception) { false }
        status.text = "Shizuku: ${if (running) "متصل" else "قطع"}  |  مجوز: ${if (granted) "داده شده" else "نداده شده"}"
    }

    private fun hasPermission(): Boolean {
        val running = try { Shizuku.pingBinder() } catch (_: Exception) { false }
        val granted = try { Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED } catch (_: Exception) { false }
        if (!running || !granted) { toast("ابتدا Shizuku را اجرا و مجوز آن را فعال کن"); updateStatus(); return false }
        if (!serviceBound && commandService == null) {
            try {
                serviceReady = CountDownLatch(1)
                Shizuku.bindUserService(userServiceArgs, userServiceConnection)
                serviceBound = true
            } catch (e: Exception) {
                toast("اتصال سرویس Shizuku ناموفق بود: ${e.message}")
                return false
            }
        }
        return true
    }

    private fun shell(command: String): String {
        var service = commandService
        if (service == null) {
            if (!serviceReady.await(10, TimeUnit.SECONDS)) {
                throw IllegalStateException("سرویس Shizuku در زمان مقرر متصل نشد؛ دوباره تلاش کن.")
            }
            service = commandService
        }
        return service?.exec(command) ?: throw IllegalStateException("سرویس Shizuku در دسترس نیست.")
    }

    private fun setRefresh120() {
        if (!hasPermission()) return
        Thread {
            try {
                val peak = shell("settings get system peak_refresh_rate").substringAfter("\n", "").trim()
                val min = shell("settings get system min_refresh_rate").substringAfter("\n", "").trim()
                val user = shell("settings get system user_refresh_rate").substringAfter("\n", "").trim()
                prefs.edit().putString("peak", peak).putString("min", min).putString("user", user).apply()
                val result = shell("settings put system peak_refresh_rate 120.0; settings put system min_refresh_rate 120.0; settings put system user_refresh_rate 120")
                runOnUiThread { log("درخواست ۱۲۰ هرتز ارسال شد.\n$result\n\nاگر HyperOS حالت ذخیره فوق‌العاده انرژی را تحمیل کند، ممکن است این تنظیم را نادیده بگیرد. نرخ واقعی را از تنظیمات نمایشگر و شمارنده FPS بازی بررسی کن.") }
            } catch (e: Exception) { runOnUiThread { log("خطا: ${e.message}") } }
        }.start()
    }

    private fun restoreRefresh() {
        if (!hasPermission()) return
        Thread {
            try {
                val peak = prefs.getString("peak", null)
                val min = prefs.getString("min", null)
                val user = prefs.getString("user", null)
                val commands = listOf(
                    peak?.takeIf { it.isNotBlank() && it != "null" }?.let { "settings put system peak_refresh_rate '${safeValue(it)}'" },
                    min?.takeIf { it.isNotBlank() && it != "null" }?.let { "settings put system min_refresh_rate '${safeValue(it)}'" },
                    user?.takeIf { it.isNotBlank() && it != "null" }?.let { "settings put system user_refresh_rate '${safeValue(it)}'" }
                ).filterNotNull().joinToString("; ")
                val result = if (commands.isBlank()) "مقدار قبلی ذخیره نشده است؛ بازیابی خودکار ممکن نیست." else shell(commands)
                runOnUiThread { log("بازیابی تنظیمات قبلی:\n$result") }
            } catch (e: Exception) { runOnUiThread { log("خطا: ${e.message}") } }
        }.start()
    }

    private fun safeValue(value: String): String = value.filter { it.isDigit() || it == '.' || it == '-' }

    private fun stopSelectedApps() {
        if (!hasPermission()) return
        val packages = packagesInput.text.toString().lines().map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (packages.isEmpty()) { toast("ابتدا نام بسته برنامه را وارد کن"); return }
        val blocked = packages.filter { pkg ->
            !pkg.matches(Regex("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+")) ||
                pkg == "android" || pkg.startsWith("com.android.") || pkg.startsWith("com.google.") ||
                pkg.startsWith("com.miui.") || pkg.startsWith("com.xiaomi.") || pkg == "com.google.android.gms"
        }
        val allowed = packages - blocked.toSet()
        if (allowed.isEmpty()) { log("هیچ بسته مجازی برای توقف باقی نماند. موارد سیستمی/گوگل مسدود هستند."); return }
        Thread {
            val results = allowed.map { pkg -> "$pkg\n${shell("am force-stop --user 0 '$pkg'")}" }
            runOnUiThread { log("نتیجه توقف برنامه‌های انتخاب‌شده:\n" + results.joinToString("\n\n") + if (blocked.isNotEmpty()) "\n\nردشده‌ها: ${blocked.joinToString()}" else "") }
        }.start()
    }

    private fun log(message: String) { output.text = message }
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}
