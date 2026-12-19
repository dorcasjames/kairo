package com.example.device

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.provider.Settings
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

private const val TAG = "DeviceControlManager"

data class BatteryStatusInfo(
    val levelPercent: Int,
    val isCharging: Boolean,
    val statusLabel: String
)

data class VolumeStatusInfo(
    val currentLevel: Int,
    val maxLevel: Int,
    val percent: Int
)

class DeviceControlManager(private val context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _isTorchOn = MutableStateFlow(false)
    val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()

    private val _hasFlashlight = MutableStateFlow(false)
    val hasFlashlight: StateFlow<Boolean> = _hasFlashlight.asStateFlow()

    private val _volumeStatus = MutableStateFlow(readVolumeStatus())
    val volumeStatus: StateFlow<VolumeStatusInfo> = _volumeStatus.asStateFlow()

    private val _isOnline = MutableStateFlow(checkCurrentConnectivity())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private var torchCameraId: String? = null

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) {
                _isTorchOn.value = enabled
            }
        }
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = checkCurrentConnectivity()
        }

        override fun onLost(network: Network) {
            _isOnline.value = checkCurrentConnectivity()
        }

        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            _isOnline.value = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
    }

    init {
        initFlashlight()
        registerNetworkMonitor()
    }

    private fun initFlashlight() {
        try {
            val manager = cameraManager ?: return
            for (id in manager.cameraIdList) {
                val chars = manager.getCameraCharacteristics(id)
                val available = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facingBack =
                    chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                if (available && (torchCameraId == null || facingBack)) {
                    torchCameraId = id
                    _hasFlashlight.value = true
                }
            }
            if (torchCameraId != null) {
                manager.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
            }
        } catch (e: Exception) {
            Log.w(TAG, "Flashlight unavailable on this device", e)
            _hasFlashlight.value = false
        }
    }

    private fun registerNetworkMonitor() {
        try {
            connectivityManager?.registerDefaultNetworkCallback(networkCallback)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to register network callback", e)
        }
    }

    fun checkCurrentConnectivity(): Boolean {
        return try {
            val cm = connectivityManager ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (e: Exception) {
            false
        }
    }

    fun setFlashlight(enabled: Boolean?): String {
        val manager = cameraManager
        val id = torchCameraId
        if (manager == null || id == null) {
            return "No flashlight hardware detected on this device."
        }
        val target = enabled ?: !_isTorchOn.value
        return try {
            manager.setTorchMode(id, target)
            _isTorchOn.value = target
            if (target) "Flashlight turned on." else "Flashlight turned off."
        } catch (e: Exception) {
            Log.e(TAG, "Unable to toggle flashlight", e)
            "Unable to change flashlight state right now."
        }
    }

    fun readVolumeStatus(): VolumeStatusInfo {
        val am = audioManager ?: return VolumeStatusInfo(0, 15, 0)
        val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return VolumeStatusInfo(
            currentLevel = current,
            maxLevel = max,
            percent = OfflineCommandRouter.estimatePercentStep(current, max)
        )
    }

    fun adjustVolume(direction: VolumeDirection, percent: Int? = null): String {
        val am = audioManager ?: return "Audio controller unavailable."
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val target = when (direction) {
            VolumeDirection.UP -> (current + (max / 5).coerceAtLeast(1)).coerceAtMost(max)
            VolumeDirection.DOWN -> (current - (max / 5).coerceAtLeast(1)).coerceAtLeast(0)
            VolumeDirection.MUTE -> 0
            VolumeDirection.SET_PERCENT -> {
                val p = (percent ?: 50).coerceIn(0, 100)
                ((p / 100f) * max).roundToInt().coerceIn(0, max)
            }
        }
        am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        val updated = readVolumeStatus()
        _volumeStatus.value = updated
        return if (updated.percent == 0) {
            "Media volume muted (0%)."
        } else {
            "Media volume set to ${updated.percent}%."
        }
    }

    fun readBatteryStatus(): BatteryStatusInfo {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).roundToInt() else 100
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val statusText = when (status) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_FULL -> "Fully charged"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "On battery"
            else -> "Ready"
        }
        return BatteryStatusInfo(pct.coerceIn(0, 100), charging, statusText)
    }

    fun openSystemPanel(panel: SystemPanel): String {
        val candidateIntents: List<Intent> = when (panel) {
            SystemPanel.MAIN_SETTINGS -> listOf(Intent(Settings.ACTION_SETTINGS))
            SystemPanel.WIFI -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                listOf(Intent(Settings.Panel.ACTION_WIFI), Intent(Settings.ACTION_WIFI_SETTINGS))
            } else {
                listOf(Intent(Settings.ACTION_WIFI_SETTINGS))
            }
            SystemPanel.MOBILE_DATA -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                listOf(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY), Intent(Settings.ACTION_WIRELESS_SETTINGS))
            } else {
                listOf(Intent(Settings.ACTION_WIRELESS_SETTINGS))
            }
            SystemPanel.BLUETOOTH -> listOf(Intent(Settings.ACTION_BLUETOOTH_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            SystemPanel.DISPLAY -> listOf(Intent(Settings.ACTION_DISPLAY_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            SystemPanel.SOUND -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                listOf(Intent(Settings.Panel.ACTION_VOLUME), Intent(Settings.ACTION_SOUND_SETTINGS))
            } else {
                listOf(Intent(Settings.ACTION_SOUND_SETTINGS))
            }
            SystemPanel.BATTERY -> listOf(
                Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS),
                Intent(Intent.ACTION_POWER_USAGE_SUMMARY),
                Intent(Settings.ACTION_SETTINGS)
            )
            SystemPanel.LOCATION -> listOf(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            SystemPanel.ACCESSIBILITY -> listOf(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            SystemPanel.LANGUAGE_INPUT -> listOf(Intent(Settings.ACTION_LOCALE_SETTINGS), Intent(Settings.ACTION_INPUT_METHOD_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            SystemPanel.TTS_SETTINGS -> listOf(
                Intent("com.android.settings.TTS_SETTINGS"),
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
                Intent(Settings.ACTION_SETTINGS)
            )
            SystemPanel.APP_PERMISSIONS -> listOf(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                },
                Intent(Settings.ACTION_SETTINGS)
            )
            SystemPanel.ALARM -> listOf(Intent(AlarmClock.ACTION_SET_ALARM), Intent(Settings.ACTION_DATE_SETTINGS))
        }

        for (intent in candidateIntents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return when (panel) {
                    SystemPanel.MAIN_SETTINGS -> "Opened device Settings."
                    SystemPanel.WIFI -> "Opened Wi-Fi controls."
                    SystemPanel.MOBILE_DATA -> "Opened Internet & mobile network controls."
                    SystemPanel.BLUETOOTH -> "Opened Bluetooth settings."
                    SystemPanel.DISPLAY -> "Opened display and brightness settings."
                    SystemPanel.SOUND -> "Opened sound and volume settings."
                    SystemPanel.BATTERY -> "Opened battery and power saver settings."
                    SystemPanel.LOCATION -> "Opened GPS & location settings."
                    SystemPanel.ACCESSIBILITY -> "Opened Accessibility & TalkBack settings."
                    SystemPanel.LANGUAGE_INPUT -> "Opened system Language & input settings."
                    SystemPanel.TTS_SETTINGS -> "Opened Text-to-Speech voice packs (download Nigerian / regional voices here)."
                    SystemPanel.APP_PERMISSIONS -> "Opened Kairo app permissions in device Settings."
                    SystemPanel.ALARM -> "Opened system alarm setup."
                }
            } catch (e: Exception) {
                Log.w(TAG, "Intent candidate failed for $panel: ${intent.action}", e)
            }
        }
        return "System settings panel is unavailable on this device."
    }

    fun openDialer(phoneNumber: String): String {
        return try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Opened phone dialer for $phoneNumber."
        } catch (e: Exception) {
            "Phone dialer is unavailable on this device."
        }
    }

    fun openSmsComposer(recipient: String, body: String): String {
        return try {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$recipient")).apply {
                putExtra("sms_body", body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Opened messaging composer for $recipient."
        } catch (e: Exception) {
            "Messaging app is unavailable on this device."
        }
    }

    fun openMessagesInbox(): String {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_MESSAGING)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Opened your system Messages app."
        } catch (_: Exception) {
            openSmsComposer("", "")
        }
    }

    @Suppress("MissingPermission")
    fun fetchBestAvailableLocation(): android.location.Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager
            ?: return null
        val providers = listOf(
            android.location.LocationManager.GPS_PROVIDER,
            android.location.LocationManager.NETWORK_PROVIDER,
            android.location.LocationManager.PASSIVE_PROVIDER
        )
        var best: android.location.Location? = null
        for (provider in providers) {
            try {
                if (lm.isProviderEnabled(provider)) {
                    val loc = lm.getLastKnownLocation(provider)
                    if (loc != null && (best == null || loc.accuracy < best.accuracy)) {
                        best = loc
                    }
                }
            } catch (_: SecurityException) {
            } catch (_: Exception) {
            }
        }
        return best
    }

    fun sendLiveSosLocation(
        recipients: List<String>,
        latitude: Double,
        longitude: Double
    ): String {
        val mapsLink = "https://maps.google.com/?q=$latitude,$longitude"
        val message = "EMERGENCY SOS from Kairo: I need help. My live location is $mapsLink"
        return try {
            if (recipients.isNotEmpty()) {
                val joined = recipients.joinToString(",")
                val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$joined")).apply {
                    putExtra("sms_body", message)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(smsIntent)
                "Prepared live SOS location ($mapsLink) for ${recipients.size} emergency contact(s)."
            } else {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val chooser = Intent.createChooser(shareIntent, "Share Live SOS Location").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
                "Prepared live SOS location ($mapsLink) via share sheet."
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unable to launch SOS message", e)
            "Location ready ($mapsLink), but no messaging app could be opened."
        }
    }

    fun release() {
        try {
            cameraManager?.unregisterTorchCallback(torchCallback)
        } catch (_: Exception) {
        }
        try {
            connectivityManager?.unregisterNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }
    }
}
