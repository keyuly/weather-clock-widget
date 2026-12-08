package com.workbuddy.weatherclock

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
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
import com.workbuddy.weatherclock.widget.RefreshManager

class MainActivity : Activity() {

    private lateinit var tvStatus: TextView
    private lateinit var etCity: EditText
    private lateinit var etGoal: EditText
    private lateinit var btnStepService: Button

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
            openNotificationAccess()
        }
        findViewById<Button>(R.id.btn_permissions).setOnClickListener { requestPermissions() }
        btnStepService.setOnClickListener { toggleStepService() }
        findViewById<Button>(R.id.btn_search_city).setOnClickListener { searchCity() }
        findViewById<Button>(R.id.btn_my_location).setOnClickListener { useMyLocation() }
        findViewById<Button>(R.id.btn_save).setOnClickListener { saveSettings() }
        findViewById<Button>(R.id.btn_refresh).setOnClickListener {
            RefreshManager.refresh(this, forceWeather = true)
            Toast.makeText(this, "已请求刷新", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btn_add_widget).setOnClickListener { addWidgetToHome() }
        findViewById<Button>(R.id.btn_add_widget_manual).setOnClickListener { showWidgetGuide(null) }

        TickReceiver.schedule(this)
        updateStatus()
    }

    override fun onResume() {
        super.onResume()
        TickReceiver.schedule(this)
        syncMediaState()
        RefreshManager.refresh(this)
        updateStatus()
        maybeShowFirstRunWidgetGuide()
    }

    /** Re-reads the live playback state so the widget icon is never stale. */
    private fun syncMediaState() {
        val controller = MediaControlListener.resolveController(this) ?: return
        val playing = MediaControlListener.isControllerPlaying(controller)
        Prefs.setPlaying(this, playing)
    }

    private fun maybeShowFirstRunWidgetGuide() {
        val prefs = getSharedPreferences("widget_guide", Context.MODE_PRIVATE)
        val version = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "unknown"
        } catch (_: Exception) {
            "unknown"
        }
        val key = "shown_$version"
        if (prefs.getBoolean(key, false)) return
        val manager = getSystemService(AppWidgetManager::class.java)
        val provider = ComponentName(this, com.workbuddy.weatherclock.widget.WeatherClockWidget::class.java)
        if (manager.getAppWidgetIds(provider).isNotEmpty()) return
        prefs.edit().putBoolean(key, true).apply()
        showWidgetGuide(null)
    }

    private fun addWidgetToHome() {
        val manager = getSystemService(AppWidgetManager::class.java)
        val provider = ComponentName(this, com.workbuddy.weatherclock.widget.WeatherClockWidget::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
            val ok = try {
                manager.requestPinAppWidget(provider, null, null)
            } catch (_: Exception) {
                false
            }
            if (ok) {
                Toast.makeText(this, R.string.widget_pin_requested, Toast.LENGTH_LONG).show()
                return
            }
        }
        showWidgetGuide(getString(R.string.widget_pin_failed))
    }

    private fun showWidgetGuide(message: String?) {
        val body = if (message.isNullOrEmpty()) {
            getString(R.string.add_widget_guide_steps)
        } else {
            "$message\n\n${getString(R.string.add_widget_guide_steps)}"
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.add_widget_guide_title)
            .setMessage(body)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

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

    private fun openNotificationAccess() {
        val component = ComponentName(this, MediaControlListener::class.java).flattenToString()
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).apply {
                putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component)
            }
        } else {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
    }

    private fun requestPermissions() {
        val permissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            permissions.add(Manifest.permission.ACTIVITY_RECOGNITION)
        }
        permissions.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
        requestPermissions(permissions.toTypedArray(), REQUEST_PERMISSIONS)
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
        }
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
                requestPermissions()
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
            requestPermissions()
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
    }
}
