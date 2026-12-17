package com.smartgamingsaver.beta

import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import rikka.shizuku.Shizuku
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var output: TextView
    private lateinit var selectedGameRow: LinearLayout
    private lateinit var selectedGameIcon: ImageView
    private lateinit var selectedGameName: TextView
    private val prefs by lazy { getSharedPreferences("gaming_saver", MODE_PRIVATE) }
    private val requestCode = 4102
    @Volatile private var commandService: ICommandService? = null
    @Volatile private var serviceReady = CountDownLatch(1)
    @Volatile private var serviceBound = false

    private data class AppEntry(val packageName: String, val label: String, val icon: Drawable)

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(ComponentName(packageName, ShellUserService::class.java.name))
            .daemon(false).processNameSuffix("command").debuggable(false).version(1)
    }

    private val userServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            commandService = ICommandService.Stub.asInterface(binder)
            serviceReady.countDown()
            runOnUiThread { log("سرویس Shizuku متصل شد.") }
        }
        override fun onServiceDisconnected(name: ComponentName?) {
            commandService = null; serviceBound = false; serviceReady = CountDownLatch(1)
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
        renderSelectedGame()
        updateStatus()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        if (serviceBound) try { Shizuku.unbindUserService(userServiceArgs, userServiceConnection, true) } catch (_: Exception) {}
        serviceBound = false
        super.onDestroy()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(22, 26, 22, 22); setBackgroundColor(Color.rgb(9, 9, 15)) }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(TextView(this).apply { text = "SMART GAMING SAVER"; textSize = 23f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD })
        content.addView(TextView(this).apply { text = "نسخه 0.3 آزمایشی • HyperOS / Android"; textSize = 13f; setTextColor(Color.LTGRAY) })
        status = TextView(this).apply { textSize = 14f; setTextColor(Color.rgb(190, 170, 255)); setPadding(0, 20, 0, 14) }
        content.addView(status)
        content.addView(actionButton("۱. اتصال و مجوز Shizuku") { requestShizuku() })

        content.addView(sectionTitle("انتخاب بازی"))
        selectedGameRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 12, 12, 12); setBackgroundColor(Color.rgb(31, 31, 43))
        }
        selectedGameIcon = ImageView(this).apply { layoutParams = LinearLayout.LayoutParams(54, 54) }
        selectedGameName = TextView(this).apply { textSize = 16f; setTextColor(Color.WHITE); setPadding(14, 0, 0, 0) }
        selectedGameRow.addView(selectedGameIcon)
        selectedGameRow.addView(selectedGameName, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        selectedGameRow.setOnClickListener { showGamePicker() }
        content.addView(selectedGameRow)
        content.addView(actionButton("انتخاب بازی از برنامه‌های نصب‌شده") { showGamePicker() })

        content.addView(sectionTitle("سبک‌سازی پس‌زمینه"))
        content.addView(TextView(this).apply {
            text = "برنامه‌هایی را که هنگام بازی لازم نداری انتخاب کن. فقط برنامه‌های عادیِ قابل اجرا نمایش داده می‌شوند؛ اجزای اصلی اندروید، لانچر و سرویس‌های گوگل عمداً دست‌کاری نمی‌شوند. توقف اجباری ممکن است اعلان و همگام‌سازی برنامه انتخابی را موقتاً متوقف کند."
            textSize = 12f; setTextColor(Color.LTGRAY); setPadding(0, 2, 0, 10)
        })
        content.addView(actionButton("انتخاب برنامه‌های پس‌زمینه") { showBackgroundPicker() })
        content.addView(actionButton("مدیریت برنامه‌های سیستمی غیرحیاتی") { showOptionalSystemPicker() })
        content.addView(TextView(this).apply {
            text = "مدیریت سیستمی فقط چند بسته شناخته‌شده و اختیاری شیائومی را نشان می‌دهد. لانچر، Google Play Services، System UI و سرویس‌های اصلی قابل انتخاب نیستند. توقف بسته‌های سیستمی ممکن است روی قابلیت‌های جانبی اثر بگذارد؛ با مسئولیت خودت انتخاب کن."
            textSize = 12f; setTextColor(Color.rgb(255, 205, 130)); setPadding(0, 4, 0, 8)
        })
        content.addView(TextView(this).apply { text = "حالت بازی"; textSize = 18f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE); setPadding(0, 22, 0, 6) })
        content.addView(actionButton("فعال‌سازی حالت گیمینگ و اجرای بازی") { startGamingMode() })
        content.addView(actionButton("خاموش‌کردن حالت گیمینگ و بازیابی تنظیمات") { deactivateGamingMode() })
        output = TextView(this).apply { text = "گزارش عملیات اینجا نمایش داده می‌شود."; textSize = 12f; setTextColor(Color.LTGRAY); setPadding(0, 20, 0, 20) }
        content.addView(output)
        scroll.addView(content); root.addView(scroll); setContentView(root)
    }

    private fun sectionTitle(value: String) = TextView(this).apply {
        text = value; textSize = 18f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE); setPadding(0, 22, 0, 8)
    }

    private fun actionButton(label: String, action: () -> Unit): Button = Button(this).apply {
        text = label; setTextColor(Color.WHITE); setBackgroundColor(Color.rgb(92, 55, 160)); isAllCaps = false
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 6, 0, 6) }
    }

    private fun launchableApps(): List<AppEntry> {
        val pm = packageManager
        return pm.getInstalledApplications(0).mapNotNull { info ->
            val launch = pm.getLaunchIntentForPackage(info.packageName) ?: return@mapNotNull null
            if (info.packageName == packageName || isProtectedPackage(info.packageName)) return@mapNotNull null
            val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            // Keep the picker focused on ordinary user-installed apps.
            if (isSystem) return@mapNotNull null
            try { AppEntry(info.packageName, pm.getApplicationLabel(info).toString(), pm.getApplicationIcon(info)) }
            catch (_: Exception) { null }
        }.sortedBy { it.label.lowercase() }
    }

    private fun showGamePicker() {
        val apps = launchableApps()
        if (apps.isEmpty()) { toast("برنامه قابل اجرایی پیدا نشد."); return }
        val labels = apps.map { it.label }.toTypedArray()
        val current = prefs.getString("game_package", null)
        val checked = apps.indexOfFirst { it.packageName == current }
        AlertDialog.Builder(this).setTitle("بازی موردنظر را انتخاب کن")
            .setSingleChoiceItems(labels, checked) { dialog, which ->
                prefs.edit().putString("game_package", apps[which].packageName).apply()
                renderSelectedGame(); dialog.dismiss()
            }.setNegativeButton("انصراف", null).show()
    }

    private fun showBackgroundPicker() {
        val apps = launchableApps()
        if (apps.isEmpty()) { toast("برنامه قابل انتخابی پیدا نشد."); return }
        val selected = prefs.getStringSet("background_packages", emptySet())?.toMutableSet() ?: mutableSetOf()
        val labels = apps.map { it.label }.toTypedArray()
        val checks = BooleanArray(apps.size) { apps[it].packageName in selected }
        AlertDialog.Builder(this).setTitle("برنامه‌های قابل توقف هنگام بازی")
            .setMultiChoiceItems(labels, checks) { _, which, isChecked ->
                if (isChecked) selected.add(apps[which].packageName) else selected.remove(apps[which].packageName)
            }.setPositiveButton("ذخیره") { _, _ ->
                prefs.edit().putStringSet("background_packages", selected).apply()
                log("${selected.size} برنامه برای توقف هنگام شروع بازی انتخاب شد.")
            }.setNegativeButton("انصراف", null).show()
    }

    /** A deliberately small allowlist: optional Xiaomi analytics/ads/feedback components only. */
    private val optionalSystemPackages = setOf(
        "com.miui.analytics",
        "com.miui.msa.global",
        "com.miui.systemAdSolution",
        "com.miui.bugreport",
        // Explicit opt-in: Google Play services. Force-stop may interrupt push notifications,
        // location, account sync, Play Integrity and sign-in until Android restarts it.
        "com.google.android.gms"
    )

    private fun showOptionalSystemPicker() {
        val pm = packageManager
        val installed = optionalSystemPackages.mapNotNull { pkg ->
            try {
                val info = pm.getApplicationInfo(pkg, 0)
                AppEntry(pkg, pm.getApplicationLabel(info).toString(), pm.getApplicationIcon(info))
            } catch (_: Exception) { null }
        }.sortedBy { it.label.lowercase() }
        if (installed.isEmpty()) {
            toast("هیچ‌کدام از بسته‌های اختیاریِ پشتیبانی‌شده روی این گوشی پیدا نشدند.")
            return
        }
        val selected = prefs.getStringSet("background_packages", emptySet())?.toMutableSet() ?: mutableSetOf()
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(20, 8, 20, 8) }
        installed.forEach { app ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(4, 8, 4, 8) }
            row.addView(ImageView(this).apply { setImageDrawable(app.icon); layoutParams = LinearLayout.LayoutParams(42, 42) })
            val check = CheckBox(this).apply {
                text = "${app.label}\n${app.packageName}"
                setTextColor(Color.WHITE); textSize = 13f; isChecked = app.packageName in selected
                setOnCheckedChangeListener { _, checked ->
                    if (checked) selected.add(app.packageName) else selected.remove(app.packageName)
                }
            }
            row.addView(check, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            list.addView(row)
        }
        val scroll = ScrollView(this).apply { addView(list) }
        val dialog = AlertDialog.Builder(this)
            .setTitle("بسته‌های سیستمی اختیاری")
            .setMessage("لانچر و اجزای حیاتی اندروید در این فهرست نیستند. Google Play Services با انتخاب جداگانه قابل توقف است؛ توقف آن ممکن است اعلان‌های پوش، مکان‌یابی، همگام‌سازی حساب، ورود به برنامه‌ها و Play Integrity را موقتاً مختل کند. پس از خاموش‌کردن حالت گیمینگ، این سرویس لزوماً خودکار راه‌اندازی نمی‌شود؛ ممکن است راه‌اندازی مجدد گوشی لازم باشد.")
            .setView(scroll)
            .setPositiveButton("ذخیره انتخاب‌ها", null)
            .setNegativeButton("انصراف", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                prefs.edit().putStringSet("background_packages", selected).apply()
                log("انتخاب‌ها ذخیره شد؛ ${selected.size} برنامه/بسته برای توقف هنگام شروع بازی انتخاب شده است.")
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun renderSelectedGame() {
        val pkg = prefs.getString("game_package", null)
        if (pkg.isNullOrBlank()) {
            selectedGameIcon.setImageDrawable(null); selectedGameName.text = "هنوز بازی انتخاب نشده است"; return
        }
        try {
            val info = packageManager.getApplicationInfo(pkg, 0)
            selectedGameIcon.setImageDrawable(packageManager.getApplicationIcon(info))
            selectedGameName.text = "${packageManager.getApplicationLabel(info)}\nبرای تغییر لمس کن"
        } catch (_: Exception) {
            selectedGameIcon.setImageDrawable(null); selectedGameName.text = "بازی قبلی پیدا نشد؛ دوباره انتخاب کن"
        }
    }

    private fun requestShizuku() {
        try {
            if (Shizuku.isPreV11()) { toast("نسخه Shizuku قدیمی است؛ آن را به‌روز کن"); return }
            if (Shizuku.checkSelfPermission() != android.content.pm.PackageManager.PERMISSION_GRANTED) Shizuku.requestPermission(requestCode)
            else toast("مجوز Shizuku از قبل فعال است")
        } catch (e: Exception) { log("خطا در درخواست مجوز: ${e.message}") }
        updateStatus()
    }

    private fun updateStatus() {
        val running = try { Shizuku.pingBinder() } catch (_: Exception) { false }
        val granted = try { Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED } catch (_: Exception) { false }
        status.text = "Shizuku: ${if (running) "متصل" else "قطع"}  |  مجوز: ${if (granted) "فعال" else "غیرفعال"}"
    }

    private fun hasPermission(): Boolean {
        val running = try { Shizuku.pingBinder() } catch (_: Exception) { false }
        val granted = try { Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED } catch (_: Exception) { false }
        if (!running || !granted) { toast("ابتدا Shizuku را اجرا و مجوز آن را فعال کن"); updateStatus(); return false }
        if (!serviceBound && commandService == null) {
            try { serviceReady = CountDownLatch(1); Shizuku.bindUserService(userServiceArgs, userServiceConnection); serviceBound = true }
            catch (e: Exception) { toast("اتصال Shizuku ناموفق بود: ${e.message}"); return false }
        }
        return true
    }

    private fun shell(command: String): String {
        var service = commandService
        if (service == null) {
            if (!serviceReady.await(12, TimeUnit.SECONDS)) throw IllegalStateException("سرویس Shizuku متصل نشد؛ دوباره تلاش کن.")
            service = commandService
        }
        return service?.exec(command) ?: throw IllegalStateException("سرویس Shizuku در دسترس نیست.")
    }

    private fun startGamingMode() {
        val gamePkg = prefs.getString("game_package", null)
        if (gamePkg.isNullOrBlank()) { toast("اول بازی را انتخاب کن"); showGamePicker(); return }
        val launchIntent = packageManager.getLaunchIntentForPackage(gamePkg)
        if (launchIntent == null) { toast("امکان اجرای این بازی پیدا نشد؛ دوباره انتخابش کن"); return }
        if (!hasPermission()) return
        Thread {
            try {
                saveOriginalRefreshIfNeeded()
                val refreshResult = shell("settings put system peak_refresh_rate 120.0; settings put system min_refresh_rate 120.0; settings put system user_refresh_rate 120")
                val chosen = prefs.getStringSet("background_packages", emptySet())?.toList().orEmpty()
                val safe = chosen.filter { it != packageName && it != gamePkg && it.matches(Regex("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+")) && isAllowedToStop(it) }
                val stopped = safe.map { pkg ->
                    try { shell("am force-stop --user 0 '${pkg.replace("'", "")}'"); pkg }
                    catch (_: Exception) { "$pkg (ناموفق)" }
                }
                prefs.edit().putBoolean("gaming_mode_active", true).apply()
                runOnUiThread {
                    log("حالت گیمینگ اعمال شد.\nدرخواست نرخ نوسازی ۱۲۰ هرتز ارسال شد.\nبرنامه‌های متوقف‌شده: ${stopped.size}\n$refreshResult\n\nتوجه: HyperOS ممکن است نرخ واقعی را محدود کند؛ ۱۲۰ هرتز/فریم تضمین‌شده نیست.")
                    try { startActivity(launchIntent) } catch (e: Exception) { log("حالت اعمال شد اما اجرای بازی ناموفق بود: ${e.message}") }
                }
            } catch (e: Exception) { runOnUiThread { log("فعال‌سازی ناموفق: ${e.message}") } }
        }.start()
    }

    private fun saveOriginalRefreshIfNeeded() {
        if (prefs.getBoolean("refresh_saved", false)) return
        val peak = shell("settings get system peak_refresh_rate").trim()
        val min = shell("settings get system min_refresh_rate").trim()
        val user = shell("settings get system user_refresh_rate").trim()
        prefs.edit().putString("peak", peak).putString("min", min).putString("user", user).putBoolean("refresh_saved", true).apply()
    }

    private fun deactivateGamingMode() {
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
                val result = if (commands.isBlank()) "تنظیم قبلی ذخیره نشده بود؛ بازیابی نرخ نوسازی انجام نشد." else shell(commands)
                prefs.edit().putBoolean("gaming_mode_active", false).putBoolean("refresh_saved", false).apply()
                runOnUiThread { log("حالت گیمینگ خاموش شد و تنظیمات نرخ نوسازی قبلی بازیابی شد.\n$result\n\nبرنامه‌های متوقف‌شده به‌صورت خودکار باز نمی‌شوند؛ در صورت نیاز دستی اجراشان کن.") }
            } catch (e: Exception) { runOnUiThread { log("بازیابی ناموفق: ${e.message}") } }
        }.start()
    }

    private fun isAllowedToStop(pkg: String): Boolean {
        // Only explicitly allowlisted optional system packages may bypass the broad system guard.
        return pkg in optionalSystemPackages || !isProtectedPackage(pkg)
    }

    private fun isProtectedPackage(pkg: String): Boolean {
        val p = pkg.lowercase()
        return p == "android" || p == packageName || p.startsWith("com.android.") ||
            (p.startsWith("com.google.") && p != "com.google.android.gms") ||
            p.startsWith("com.miui.") || p.startsWith("com.xiaomi.") || p.startsWith("com.qualcomm.") ||
            p.startsWith("com.mediatek.") || p == "com.google.android.gms" || p.contains("systemui") || p.contains("launcher")
    }

    private fun safeValue(value: String) = value.filter { it.isDigit() || it == '.' || it == '-' }
    private fun log(message: String) { if (::output.isInitialized) output.text = message }
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}
