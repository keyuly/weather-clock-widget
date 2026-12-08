package com.workbuddy.weatherclock

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import com.workbuddy.weatherclock.data.LocationNameResolver
import com.workbuddy.weatherclock.data.Prefs
import com.workbuddy.weatherclock.data.WeatherRepository
import com.workbuddy.weatherclock.receiver.TickReceiver
import com.workbuddy.weatherclock.service.MediaControlListener
import com.workbuddy.weatherclock.service.StepCounterService
import com.workbuddy.weatherclock.util.WidgetAddHelper
import com.workbuddy.weatherclock.widget.RefreshManager

class MainActivity : Activity() {

    private lateinit var tvStatus: TextView
    private lateinit var etCity: EditText
    private lateinit var etGoal: EditText
    private lateinit var btnStepService: Button

    private val setupPrefs by lazy { getSharedPreferences("first_run_setup", Context.MODE_PRIVATE) }
    private var setupActive = false
    private var awaitingSettingsReturn = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tv_status)
        etCity = findViewById(R.id.et_city)
        etGoal = findViewById(R.id.et_goal)
        btnStepService = findViewById(R.id.btn_step_service)

        etCity.setText(LocationNameResolver.displayCity(this))
        etGoal.setText(Prefs.getGoal(this).toString())
        migrateLocationCityName()

        findViewById<Button>(R.id.btn_notification_access).setOnClickListener {
            launchIntent(notificationAccessIntent())
        }
        findViewById<Button>(R.id.btn_permissions).setOnClickListener { startSetup(force = true) }
        btnStepService.setOnClickListener { toggleStepService() }
        findViewById<Button>(R.id.btn_search_city).setOnClickListener { searchCity() }
        findViewById<Button>(R.id.btn_my_location).setOnClickListener { useMyLocation() }
        findViewById<Button>(R.id.btn_save).setOnClickListener { saveSettings() }
        findViewById<Button>(R.id.btn_refresh).setOnClickListener {
            RefreshManager.refresh(this, forceWeather = true)
            Toast.makeText(this, "已请求刷新", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btn_add_widget).setOnClickListener { WidgetAddHelper.add(this) }
        findViewById<Button>(R.id.btn_add_widget_manual).setOnClickListener {
            WidgetAddHelper.showGuide(this, R.string.add_widget_guide_intro)
        }

        TickReceiver.schedule(this)
        updateStatus()
    }

    override fun onResume() {
        super.onResume()
        TickReceiver.schedule(this)
        syncMediaState()
        RefreshManager.refresh(this)
        updateStatus()

        if (awaitingSettingsReturn) {
            awaitingSettingsReturn = false
            if (setupActive) continueSetup()
        } else if (!setupPrefs.getBoolean(KEY_FIRST_RUN_DONE, false) && !setupActive) {
            startSetup(force = false)
        }
    }

    /** Re-reads the live playback state so the widget icon is never stale. */
    private fun syncMediaState() {
        val controller = MediaControlListener.resolveController(this) ?: return
        val playing = MediaControlListener.isControllerPlaying(controller)
        Prefs.setPlaying(this, playing)
    }

    // ---------------------------------------------------------------------
    // First-run permission wizard
    // ---------------------------------------------------------------------

    private fun attemptedSteps(): MutableSet<String> =
        (setupPrefs.getStringSet(KEY_ATTEMPTED, emptySet()) ?: emptySet()).toMutableSet()

    private fun markAttempted(step: String) {
        val set = attemptedSteps()
        set.add(step)
        setupPrefs.edit().putStringSet(KEY_ATTEMPTED, set).apply()
    }

    /**
     * First launch asks for every dangerous permission in one dialog, then walks
     * the user through the special accesses that cannot be granted by a runtime
     * dialog (notification listener, battery optimisation, autostart). Each
     * settings page is opened directly, so nobody has to hunt through Settings.
     */
    private fun startSetup(force: Boolean) {
        if (force) {
            setupPrefs.edit()
                .putStringSet(KEY_ATTEMPTED, emptySet())
                .putBoolean(KEY_FIRST_RUN_DONE, false)
                .apply()
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.setup_title)
            .setMessage(R.string.setup_intro)
            .setCancelable(false)
            .setPositiveButton(R.string.setup_start) { _, _ ->
                setupActive = true
                requestRequiredPermissions()
            }
            .setNegativeButton(R.string.setup_later) { _, _ ->
                setupPrefs.edit().putBoolean(KEY_FIRST_RUN_DONE, true).apply()
            }
            .show()
    }

    private fun requiredPermissions(): List<String> {
        val perms = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            perms.add(Manifest.permission.ACTIVITY_RECOGNITION)
        }
        perms.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        perms.add(Manifest.permission.ACCESS_FINE_LOCATION)
        return perms
    }

    private fun requestRequiredPermissions() {
        val missing = requiredPermissions().filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            continueSetup()
        } else {
            requestPermissions(missing.toTypedArray(), REQUEST_PERMISSIONS)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_PERMISSIONS) {
            updateStatus()
            if (Prefs.isStepServiceEnabled(this)) StepCounterService.start(this)
            if (setupActive) continueSetup()
        }
    }

    /** Opens the next missing special-access page, one at a time. */
    private fun continueSetup() {
        if (!setupActive) return
        val attempted = attemptedSteps()

        data class Step(val name: String, val needed: () -> Boolean, val intent: () -> Intent?)

        val steps = listOf(
            Step("notification_listener", { !isNotificationAccessEnabled() }, { notificationAccessIntent() }),
            Step("battery", { !isIgnoringBatteryOptimizations() }, { batteryOptimizationIntent() }),
            Step("autostart", { true }, { autoStartIntent() })
        )

        for (step in steps) {
            if (attempted.contains(step.name)) continue
            if (!step.needed()) continue
            val intent = step.intent() ?: continue
            markAttempted(step.name)
            if (launchIntent(intent)) {
                awaitingSettingsReturn = true
                return
            }
            // Page unavailable on this ROM: try the next step instead.
        }
        finishSetup()
    }

    private fun finishSetup() {
        setupActive = false
        awaitingSettingsReturn = false
        setupPrefs.edit().putBoolean(KEY_FIRST_RUN_DONE, true).apply()

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        ) {
            Prefs.setStepServiceEnabled(this, true)
            StepCounterService.start(this)
        }
        updateStatus()

        AlertDialog.Builder(this)
            .setTitle(R.string.setup_done_title)
            .setMessage(R.string.setup_done_body)
            .setPositiveButton(R.string.setup_add_widget) { _, _ -> WidgetAddHelper.add(this) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun launchIntent(intent: Intent?): Boolean {
        if (intent == null) return false
        return try {
            if (intent.resolveActivity(packageManager) == null) return false
            startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun notificationAccessIntent(): Intent {
        val component = ComponentName(this, MediaControlListener::class.java).flattenToString()
        val direct = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
                Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component
            )
        } else {
            null
        }
        return direct?.takeIf { it.resolveActivity(packageManager) != null }
            ?: Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    }

    private fun isIgnoringBatteryOptimizations(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        return try {
            getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)
        } catch (_: Throwable) {
            true
        }
    }

    private fun batteryOptimizationIntent(): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return null
        val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
            .setData(Uri.parse("package:$packageName"))
        if (direct.resolveActivity(packageManager) != null) return direct
        return Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    }

    /** Brand-specific autostart / background-run pages, with a safe generic fallback. */
    private fun autoStartIntent(): Intent? {
        val candidates = listOf(
            ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
            ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
            ComponentName("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"),
            ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")
        )
        for (cn in candidates) {
            val intent = Intent().setComponent(cn).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                if (intent.resolveActivity(packageManager) != null) return intent
            } catch (_: Throwable) {
                // keep looking
            }
        }
        // Generic app details: from here the user can reach 省电策略 / 后台运行.
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.parse("package:$packageName"))
    }

    // ---------------------------------------------------------------------
    // Status & existing settings UI
    // ---------------------------------------------------------------------

    private fun updateStatus() {
        val granted = { permission: String ->
            checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
        }
        val sensorOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            granted(Manifest.permission.ACTIVITY_RECOGNITION)
        } else {
            true
        }
        val steps = com.workbuddy.weatherclock.data.StepStore.steps(this)
        val weatherTime = Prefs.getWeatherFetchMs(this)
        val weatherText = if (weatherTime == 0L) "尚未获取" else
            java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(weatherTime))

        tvStatus.text = buildString {
            append("城市：${LocationNameResolver.displayCity(this@MainActivity)}\n")
            append("坐标：${String.format("%.4f", Prefs.getLat(this@MainActivity))}, ")
            append(String.format("%.4f", Prefs.getLon(this@MainActivity)))
            append("\n天气更新时间：$weatherText\n")
            append("今日步数：$steps\n")
            append("通知使用权：${if (isNotificationAccessEnabled()) "已开启" else "未开启"}\n")
            append("运动与健身权限：${if (sensorOk) "已授予" else "未授予"}\n")
            append("位置权限：${if (granted(Manifest.permission.ACCESS_COARSE_LOCATION)) "已授予" else "未授予"}\n")
            append("通知权限：${if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || granted(Manifest.permission.POST_NOTIFICATIONS)) "已授予" else "未授予"}\n")
            append("电池优化：${if (isIgnoringBatteryOptimizations()) "已忽略" else "未忽略（可能被限制后台）"}\n")
            append("计步服务：${if (Prefs.isStepServiceEnabled(this@MainActivity)) "已开启" else "已关闭"}")
        }
        btnStepService.text = if (Prefs.isStepServiceEnabled(this@MainActivity)) {
            getString(R.string.stop_step_service)
        } else {
            getString(R.string.start_step_service)
        }
    }

    private fun isNotificationAccessEnabled(): Boolean {
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: return false
        val component = ComponentName(this, MediaControlListener::class.java)
        return flat.split(":").any { ComponentName.unflattenFromString(it) == component }
    }

    private fun toggleStepService() {
        if (Prefs.isStepServiceEnabled(this)) {
            StepCounterService.stop(this)
            Prefs.setStepServiceEnabled(this, false)
            Toast.makeText(this, "已关闭计步服务", Toast.LENGTH_SHORT).show()
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED
            ) {
                requestRequiredPermissions()
                Toast.makeText(this, "请先授予运动与健身权限", Toast.LENGTH_SHORT).show()
                return
            }
            Prefs.setStepServiceEnabled(this, true)
            StepCounterService.start(this)
            Toast.makeText(this, "已开启计步服务", Toast.LENGTH_SHORT).show()
        }
        updateStatus()
    }

    private fun searchCity() {
        val name = etCity.text.toString().trim()
        if (name.isEmpty()) {
            Toast.makeText(this, "请输入城市名", Toast.LENGTH_SHORT).show()
            return
        }
        Toast.makeText(this, "正在搜索…", Toast.LENGTH_SHORT).show()
        WeatherRepository.searchCity(name) { cities ->
            runOnUiThread {
                if (cities.isEmpty()) {
                    Toast.makeText(this, "没有找到该城市", Toast.LENGTH_SHORT).show()
                } else {
                    val labels = cities.map { if (it.region.isBlank()) it.name else "${it.name}（${it.region}）" }
                    AlertDialog.Builder(this)
                        .setTitle("选择城市")
                        .setItems(labels.toTypedArray()) { _, index ->
                            val city = cities[index]
                            Prefs.saveLocation(this, city.lat, city.lon, city.name)
                            etCity.setText(city.name)
                            RefreshManager.refresh(this, forceWeather = true)
                            updateStatus()
                        }
                        .show()
                }
            }
        }
    }

    private fun useMyLocation() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
        ) {
            requestRequiredPermissions()
            return
        }
        val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val criteria = android.location.Criteria().apply { accuracy = android.location.Criteria.ACCURACY_COARSE }
        val provider = lm.getBestProvider(criteria, true) ?: LocationManager.NETWORK_PROVIDER
        val last = try { lm.getLastKnownLocation(provider) } catch (_: SecurityException) { null }
        if (last != null) {
            saveLocation(last)
        } else {
            try {
                lm.requestSingleUpdate(provider, object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        saveLocation(location)
                    }

                    @Deprecated("Deprecated by the platform")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

                    override fun onProviderEnabled(provider: String) = Unit
                    override fun onProviderDisabled(provider: String) = Unit
                }, android.os.Looper.getMainLooper())
                Toast.makeText(this, "正在获取位置…", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(this, "暂时无法获取位置，请稍后再试", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveLocation(location: Location) {
        val lat = location.latitude
        val lon = location.longitude
        val fallback = LocationNameResolver.formatCoordinate(lat, lon)
        Prefs.saveLocation(this, lat, lon, fallback)
        etCity.setText(fallback)
        RefreshManager.refresh(this, forceWeather = true)
        updateStatus()
        Toast.makeText(this, "正在获取城市名称…", Toast.LENGTH_SHORT).show()
        resolveAndStoreCity(lat, lon)
    }

    private fun migrateLocationCityName() {
        if (!LocationNameResolver.needsResolve(this)) return
        val raw = Prefs.getCity(this)
        val coords = LocationNameResolver.parseCoordinates(raw) ?: return
        resolveAndStoreCity(coords.first, coords.second)
    }

    private fun resolveAndStoreCity(lat: Double, lon: Double) {
        LocationNameResolver.resolve(this, lat, lon) { name ->
            runOnUiThread {
                Prefs.saveLocation(this, lat, lon, name)
                etCity.setText(name)
                RefreshManager.refresh(this)
                updateStatus()
            }
        }
    }

    private fun saveSettings() {
        val goal = etGoal.text.toString().toIntOrNull() ?: 12000
        Prefs.saveGoal(this, if (goal > 0) goal else 12000)
        RefreshManager.refresh(this)
        updateStatus()
        Toast.makeText(this, "设置已保存", Toast.LENGTH_SHORT).show()
    }

    companion object {
        private const val REQUEST_PERMISSIONS = 100
        private const val KEY_FIRST_RUN_DONE = "first_run_done"
        private const val KEY_ATTEMPTED = "attempted_steps"
    }
}
