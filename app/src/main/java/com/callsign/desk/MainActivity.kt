package com.callsign.desk

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.callsign.desk.data.CalendarRepository
import com.callsign.desk.data.CalendarSnapshot
import com.callsign.desk.ui.CallsignScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity(), SensorEventListener {

    private var sensorManager: SensorManager? = null
    private var hingeSensor: Sensor? = null
    private val hingeAngleState = mutableStateOf<Float?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableImmersiveMode()

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            hingeSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_HINGE_ANGLE)
        }

        val repository = CalendarRepository(applicationContext)

        setContent {
            val scope = rememberCoroutineScope()
            var hasPermission by remember {
                mutableStateOf(
                    ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.READ_CALENDAR
                    ) == PackageManager.PERMISSION_GRANTED
                )
            }
            var ignoreAllDay by remember { mutableStateOf(true) }
            var snapshot by remember { mutableStateOf(CalendarSnapshot()) }

            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                hasPermission = granted
                if (granted) {
                    scope.launch { snapshot = repository.fetchSnapshot(ignoreAllDay) }
                }
            }

            LaunchedEffect(hasPermission, ignoreAllDay) {
                if (!hasPermission) return@LaunchedEffect
                while (true) {
                    snapshot = repository.fetchSnapshot(ignoreAllDay)
                    delay(20_000L)
                }
            }

            val windowLayoutInfo by remember(this@MainActivity) {
                WindowInfoTracker.getOrCreate(this@MainActivity).windowLayoutInfo(this@MainActivity)
            }.collectAsState(initial = null)

            val foldingFeature = windowLayoutInfo?.displayFeatures
                ?.filterIsInstance<FoldingFeature>()
                ?.firstOrNull()

            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Color.Black,
                    surface = Color(0xFF101010),
                    primary = Color(0xFFFF1744)
                )
            ) {
                CallsignScreen(
                    hasCalendarPermission = hasPermission,
                    onRequestCalendarPermission = {
                        permissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                    },
                    snapshot = snapshot,
                    onRefreshCalendar = {
                        if (hasPermission) {
                            scope.launch { snapshot = repository.fetchSnapshot(ignoreAllDay) }
                        }
                    },
                    foldingFeature = foldingFeature,
                    hingeAngle = hingeAngleState.value,
                    ignoreAllDay = ignoreAllDay,
                    onToggleIgnoreAllDay = { ignoreAllDay = !ignoreAllDay }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        enableImmersiveMode()
        hingeSensor?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            event.sensor.type == Sensor.TYPE_HINGE_ANGLE
        ) {
            hingeAngleState.value = event.values.firstOrNull()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun enableImmersiveMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
