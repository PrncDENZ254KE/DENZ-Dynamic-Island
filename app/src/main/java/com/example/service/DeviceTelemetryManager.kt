package com.example.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.BatteryTelemetryState
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class DeviceTelemetryManager(private val context: Context) {

    companion object {
        private const val CHANNEL_ID = "capsule_live_channel"
        private const val LIVE_NOTIF_ID = 4042
    }

    private val cameraManager: CameraManager? by lazy {
        context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    }

    private val audioManager: AudioManager? by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    private val torchCameraId: String? by lazy {
        runCatching {
            cameraManager?.cameraIdList?.firstOrNull { id ->
                val chars = cameraManager?.getCameraCharacteristics(id)
                val hasFlash = chars?.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars?.get(CameraCharacteristics.LENS_FACING)
                hasFlash && (facing == CameraCharacteristics.LENS_FACING_BACK || facing == null)
            }
        }.getOrNull()
    }

    fun isTorchAvailable(): Boolean = torchCameraId != null

    fun setTorchEnabled(enabled: Boolean): Result<Boolean> {
        val id = torchCameraId
            ?: return Result.failure(IllegalStateException("No camera flash unit detected on this device"))
        return runCatching {
            cameraManager?.setTorchMode(id, enabled)
            enabled
        }
    }

    fun getRingerModeLabel(): String {
        return when (audioManager?.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> "Silent"
            AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
            else -> "Normal"
        }
    }

    fun getMediaVolumePercent(): Int {
        val manager = audioManager ?: return 65
        val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = manager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return ((current.toFloat() / max.toFloat()) * 100f).toInt().coerceIn(0, 100)
    }

    fun setMediaVolumePercent(percent: Int) {
        val manager = audioManager ?: return
        runCatching {
            val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt()
            manager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
    }

    fun triggerHapticPulse(heavy: Boolean = false) {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() != true) return
            val durationMs = if (heavy) 32L else 14L
            val amplitude = if (heavy) 190 else 95
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun postLiveNotification(title: String, body: String) {
        if (!hasNotificationPermission()) return
        runCatching {
            ensureNotificationChannel()
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_capsule_notif)
                .setContentTitle(title)
                .setContentText(body)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setContentIntent(pendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify(LIVE_NOTIF_ID, notification)
        }
    }

    fun cancelLiveNotification() {
        runCatching {
            NotificationManagerCompat.from(context).cancel(LIVE_NOTIF_ID)
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notif_channel_desc)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun observeBatteryTelemetry(): Flow<BatteryTelemetryState> = callbackFlow {
        fun parseIntent(intent: Intent?): BatteryTelemetryState {
            if (intent == null) return BatteryTelemetryState()
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 85)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            val pct = ((level * 100f) / scale).toInt().coerceIn(0, 100)
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
            val source = when (plugged) {
                BatteryManager.BATTERY_PLUGGED_AC -> "AC Fast"
                BatteryManager.BATTERY_PLUGGED_USB -> "USB-C"
                BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
                else -> if (isCharging) "Plugged" else "Battery"
            }
            val tempDeciC = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 294)
            val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 4120)
            val health = when (intent.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_GOOD)) {
                BatteryManager.BATTERY_HEALTH_GOOD -> "Optimal"
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Warm"
                BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
                else -> "Normal"
            }
            return BatteryTelemetryState(
                levelPercent = pct,
                isCharging = isCharging,
                chargeSource = source,
                temperatureC = tempDeciC / 10f,
                voltageMv = voltageMv,
                healthLabel = health
            )
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(parseIntent(intent))
            }
        }

        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val initial = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        trySend(parseIntent(initial))

        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }
}
