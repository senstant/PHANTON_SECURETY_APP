package com.example.core.system

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.AlarmManager
import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.role.RoleManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.SensorPrivacyManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Debug
import android.os.Environment
import android.os.PowerManager
import android.os.Process
import android.os.StatFs
import android.os.SystemClock
import android.provider.Settings
import android.view.Display
import android.view.WindowManager
import androidx.core.content.ContextCompat
import com.example.core.security.BiometricAuthManager
import com.example.core.security.BiometricStatus
import com.example.core.security.KeystoreCryptoEngine
import java.io.File
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

data class BatteryTelemetry(
    val levelPercent: Int,
    val isCharging: Boolean,
    val plugSource: String,
    val healthLabel: String,
    val temperatureCelsius: Float,
    val voltageMv: Int,
    val currentMa: Int,
    val technology: String
)

data class StorageTelemetry(
    val totalBytes: Long,
    val freeBytes: Long,
    val usedBytes: Long,
    val phantomVaultBytes: Long,
    val phantomDbBytes: Long,
    val phantomCacheBytes: Long
)

data class WifiDetailedTelemetry(
    val wifiEnabled: Boolean = false,
    val isWifiConnected: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val ssid: String = "Disconnected",
    val bssid: String = "Unavailable",
    val ipv4: String = "N/A",
    val ipv6List: List<String> = emptyList(),
    val subnetPrefix: String = "N/A",
    val gateway: String = "N/A",
    val dhcpServer: String = "N/A",
    val dnsServers: List<String> = emptyList(),
    val interfaceName: String = "N/A",
    val mtu: Int = 0,
    val rssiDbm: Int = -127,
    val signalQuality: String = "Offline",
    val signalBars: Int = 0,
    val linkSpeedMbps: Int = 0,
    val txLinkSpeedMbps: Int = 0,
    val rxLinkSpeedMbps: Int = 0,
    val frequencyMhz: Int = 0,
    val bandLabel: String = "N/A",
    val channelNumber: Int = 0,
    val wifiStandard: String = "N/A",
    val securityType: String = "N/A",
    val supports5Ghz: Boolean = false,
    val supports6Ghz: Boolean = false,
    val isHiddenSsid: Boolean = false,
    val isPrivateDnsActive: Boolean = false,
    val privateDnsServerName: String = ""
)

data class NetworkTelemetry(
    val isConnected: Boolean,
    val transportLabel: String,
    val isVpnActive: Boolean,
    val isMetered: Boolean,
    val isValidated: Boolean,
    val isCaptivePortal: Boolean,
    val downBandwidthKbps: Int,
    val upBandwidthKbps: Int,
    val totalRxBytes: Long,
    val totalTxBytes: Long,
    val mobileRxBytes: Long,
    val mobileTxBytes: Long,
    val localIpAddresses: List<String>,
    val wifiDetails: WifiDetailedTelemetry = WifiDetailedTelemetry()
)

data class LiveSystemPulse(
    val timestampMillis: Long = System.currentTimeMillis(),
    val rxBytesPerSec: Long = 0L,
    val txBytesPerSec: Long = 0L,
    val ramUsedBytes: Long = 0L,
    val ramTotalBytes: Long = 0L,
    val ramPercent: Int = 0,
    val cpuCores: Int = 1,
    val activeCpuFreqsMhz: List<Int> = emptyList(),
    val avgCpuFreqMhz: Int = 0,
    val batteryPercent: Int = 0,
    val batteryTempC: Float = 0f,
    val batteryCurrentMa: Int = 0,
    val isCharging: Boolean = false,
    val thermalStatus: String = "Nominal",
    val uptimeMillis: Long = 0L,
    val activeTransport: String = "Offline",
    val wifiSsidShort: String = ""
)

data class PingDiagnosticResult(
    val target: String,
    val port: Int,
    val reachable: Boolean,
    val latencyMs: Long,
    val resolvedIp: String,
    val error: String? = null
)

data class AppUsageStatItem(
    val packageName: String,
    val appName: String,
    val totalForegroundMillis: Long,
    val lastTimeUsed: Long,
    val launchCount: Int = 0,
    val firstUsedTime: Long = 0L
)

data class AppSessionTimelineItem(
    val packageName: String,
    val appName: String,
    val startTime: Long,
    val endTime: Long,
    val durationMillis: Long
)

data class DailyUsageSummary(
    val dateMillis: Long,
    val totalScreenTimeMillis: Long,
    val totalLaunches: Int,
    val topApps: List<AppUsageStatItem>,
    val timelineSessions: List<AppSessionTimelineItem>,
    val mostActiveHour: Int?
)

data class InstalledAppPermissionItem(
    val packageName: String,
    val appName: String,
    val hasCamera: Boolean,
    val hasMic: Boolean,
    val hasLocation: Boolean,
    val hasBackgroundLocation: Boolean
)

data class DeviceSensorItem(
    val name: String,
    val vendor: String,
    val typeLabel: String,
    val powerMa: Float,
    val maxRange: Float
)

data class DeviceHardwareInfo(
    val model: String,
    val manufacturer: String,
    val brand: String,
    val deviceCodename: String,
    val board: String,
    val hardware: String,
    val socInfo: String,
    val bootloader: String,
    val buildId: String,
    val fingerprint: String,
    val kernelVersion: String,
    val androidVersion: String,
    val apiLevel: Int,
    val securityPatch: String,
    val supportedAbis: String,
    val cpuCores: Int,
    val cpuFreqsPerCore: List<String>,
    val cpuGovernor: String,
    val thermalStatus: String,
    val uptimeMillis: Long,
    val totalRamBytes: Long,
    val availableRamBytes: Long,
    val lowMemThresholdBytes: Long,
    val javaHeapUsedBytes: Long,
    val javaHeapMaxBytes: Long,
    val nativeHeapBytes: Long,
    val screenDimensions: String,
    val refreshRateHz: Float,
    val supportedRefreshRates: String,
    val isHdrSupported: Boolean,
    val isWideColorGamut: Boolean,
    val cameraCount: Int,
    val hasRearFlash: Boolean,
    val keystoreHardwareReady: Boolean,
    val sensors: List<DeviceSensorItem>
)

data class PrivacyAuditSummary(
    val callScreeningRoleHeld: Boolean,
    val dndPolicyAccessGranted: Boolean,
    val usageStatsAccessGranted: Boolean,
    val notificationsGranted: Boolean,
    val exactAlarmGranted: Boolean,
    val biometricStatus: BiometricStatus,
    val cameraSensorBlocked: Boolean?,
    val micSensorBlocked: Boolean?,
    val keystoreReady: Boolean
)

class DeviceTelemetryManager(private val context: Context) {

    private var lastRxBytes: Long = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
    private var lastTxBytes: Long = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
    private var lastSampleTimeMs: Long = SystemClock.elapsedRealtime()

    fun sampleLivePulse(): LiveSystemPulse {
        val nowElapsed = SystemClock.elapsedRealtime()
        val dtSec = ((nowElapsed - lastSampleTimeMs).coerceAtLeast(250L)) / 1000.0
        val curRx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
        val curTx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
        val rxRate = ((curRx - lastRxBytes).coerceAtLeast(0L) / dtSec).toLong()
        val txRate = ((curTx - lastTxBytes).coerceAtLeast(0L) / dtSec).toLong()
        lastRxBytes = curRx
        lastTxBytes = curTx
        lastSampleTimeMs = nowElapsed

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mem = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mem)
        val usedRam = (mem.totalMem - mem.availMem).coerceAtLeast(0L)
        val ramPct = if (mem.totalMem > 0L) ((usedRam * 100L) / mem.totalMem).toInt() else 0

        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val freqs = readCpuFrequenciesMhz(cores)
        val nonZeroFreqs = freqs.filter { it > 0 }
        val avgFreq = if (nonZeroFreqs.isNotEmpty()) nonZeroFreqs.average().roundToInt() else 0

        val bat = getBatteryTelemetry()
        val net = getNetworkTelemetry()

        return LiveSystemPulse(
            timestampMillis = System.currentTimeMillis(),
            rxBytesPerSec = rxRate,
            txBytesPerSec = txRate,
            ramUsedBytes = usedRam,
            ramTotalBytes = mem.totalMem,
            ramPercent = ramPct,
            cpuCores = cores,
            activeCpuFreqsMhz = freqs,
            avgCpuFreqMhz = avgFreq,
            batteryPercent = bat.levelPercent,
            batteryTempC = bat.temperatureCelsius,
            batteryCurrentMa = bat.currentMa,
            isCharging = bat.isCharging,
            thermalStatus = getThermalStatusLabel(),
            uptimeMillis = SystemClock.elapsedRealtime(),
            activeTransport = net.transportLabel,
            wifiSsidShort = if (net.wifiDetails.isWifiConnected) net.wifiDetails.ssid else ""
        )
    }

    fun getBatteryTelemetry(): BatteryTelemetry {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 0
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val plugSource = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC Adapter"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB Port"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> "On Battery"
        }
        val health = when (intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, 0)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Degraded"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Normal"
        }
        val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val voltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val tech = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "Li-ion"

        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val rawCurrentUa = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0
        val currentMa = if (kotlin.math.abs(rawCurrentUa) > 10_000) rawCurrentUa / 1000 else rawCurrentUa

        return BatteryTelemetry(
            levelPercent = pct,
            isCharging = isCharging,
            plugSource = plugSource,
            healthLabel = health,
            temperatureCelsius = tempTenths / 10f,
            voltageMv = voltage,
            currentMa = currentMa,
            technology = tech
        )
    }

    fun getStorageTelemetry(): StorageTelemetry {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes
        val free = stat.availableBytes
        val used = (total - free).coerceAtLeast(0L)

        val vaultSize = dirSize(File(context.filesDir, "vault"))
        val dbFile = context.getDatabasePath("phantom_local.db")
        val dbSize = if (dbFile.exists()) dbFile.length() else 0L
        val cacheSize = dirSize(context.cacheDir)

        return StorageTelemetry(
            totalBytes = total,
            freeBytes = free,
            usedBytes = used,
            phantomVaultBytes = vaultSize,
            phantomDbBytes = dbSize,
            phantomCacheBytes = cacheSize
        )
    }

    fun clearAppCache(): Long {
        val before = dirSize(context.cacheDir)
        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        return before
    }

    private fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    fun getNetworkTelemetry(): NetworkTelemetry {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork
        val caps = if (network != null) cm.getNetworkCapabilities(network) else null
        val linkProps: LinkProperties? = if (network != null) cm.getLinkProperties(network) else null

        val connected = caps != null
        val transport = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN Tunnel"
            else -> "Other Network"
        }
        val isVpn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        val isMetered = cm.isActiveNetworkMetered
        val isValidated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        val isCaptive = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL) == true
        val downKbps = caps?.linkDownstreamBandwidthKbps ?: 0
        val upKbps = caps?.linkUpstreamBandwidthKbps ?: 0

        val totalRx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
        val totalTx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
        val mobileRx = TrafficStats.getMobileRxBytes().coerceAtLeast(0L)
        val mobileTx = TrafficStats.getMobileTxBytes().coerceAtLeast(0L)

        val ips = runCatching {
            NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
                .filter { !it.isLoopback && it.isUp }
                .flatMap { iface ->
                    iface.inetAddresses.toList()
                        .filter { !it.isLoopbackAddress }
                        .map { addr -> "${iface.displayName}: ${addr.hostAddress}" }
                }
        }.getOrDefault(emptyList())

        val wifiMgr = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val wifiEnabled = wifiMgr?.isWifiEnabled == true
        val locGranted = hasLocationPermission()
        val isWifiTransport = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true

        val transportWifiInfo: WifiInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            (caps?.transportInfo as? WifiInfo) ?: wifiMgr?.connectionInfo
        } else {
            wifiMgr?.connectionInfo
        }

        val wifiConnected = isWifiTransport && wifiEnabled
        val rawSsid = transportWifiInfo?.ssid?.removePrefix("\"")?.removeSuffix("\"") ?: ""
        val cleanSsid = when {
            !wifiConnected -> if (wifiEnabled) "Not Connected" else "Wi-Fi Off"
            rawSsid.isBlank() || rawSsid.equals("<unknown ssid>", ignoreCase = true) ->
                if (!locGranted) "Hidden (Grant Location to Reveal)" else "Unknown / Hidden SSID"
            else -> rawSsid
        }
        val cleanBssid = transportWifiInfo?.bssid?.takeIf {
            it.isNotBlank() && it != "02:00:00:00:00:00"
        } ?: if (!locGranted && wifiConnected) "Grant Location to View MAC" else "Unavailable"

        val linkIpv4 = linkProps?.linkAddresses?.firstOrNull { it.address is Inet4Address }
        val ipv4Addr = linkIpv4?.address?.hostAddress
            ?: transportWifiInfo?.ipAddress?.takeIf { it != 0 }?.let { intToIp(it) }
            ?: "N/A"
        val subnetPrefix = linkIpv4?.let { "/${it.prefixLength}" } ?: "N/A"
        val ipv6List = linkProps?.linkAddresses
            ?.filter { it.address is Inet6Address }
            ?.mapNotNull { it.address.hostAddress }
            .orEmpty()

        val gatewayIp = linkProps?.routes
            ?.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }
            ?.gateway?.hostAddress
            ?: wifiMgr?.dhcpInfo?.gateway?.takeIf { it != 0 }?.let { intToIp(it) }
            ?: "N/A"

        val dhcpIp = wifiMgr?.dhcpInfo?.serverAddress?.takeIf { it != 0 }?.let { intToIp(it) } ?: gatewayIp
        val dnsList = linkProps?.dnsServers?.mapNotNull { it.hostAddress }.orEmpty()

        val rssi = transportWifiInfo?.rssi ?: -127
        val signalLevel = if (wifiConnected && rssi > -120) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                wifiMgr?.calculateSignalLevel(rssi) ?: 0
            } else {
                WifiManager.calculateSignalLevel(rssi, 5)
            }
        } else 0
        val signalQuality = when {
            !wifiConnected -> "Disconnected"
            rssi >= -55 -> "Excellent"
            rssi >= -67 -> "Strong"
            rssi >= -75 -> "Fair"
            rssi >= -85 -> "Weak"
            else -> "Very Weak"
        }

        val freq = transportWifiInfo?.frequency ?: 0
        val band = when {
            freq in 2400..2500 -> "2.4 GHz"
            freq in 5000..5900 -> "5 GHz"
            freq in 5925..7125 -> "6 GHz"
            else -> "N/A"
        }
        val channel = freqToWifiChannel(freq)

        val standardLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wifiConnected) {
            when (transportWifiInfo?.wifiStandard) {
                4 -> "Wi-Fi 4 (802.11n)"
                5 -> "Wi-Fi 5 (802.11ac)"
                6 -> "Wi-Fi 6 (802.11ax)"
                7 -> "Wi-Fi 6E"
                8 -> "Wi-Fi 7 (802.11be)"
                1 -> "802.11a/b/g"
                else -> "802.11 Standard"
            }
        } else if (wifiConnected) "802.11" else "N/A"

        val securityLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && wifiConnected) {
            when (transportWifiInfo?.currentSecurityType) {
                WifiInfo.SECURITY_TYPE_OPEN -> "Open (Unencrypted)"
                WifiInfo.SECURITY_TYPE_WEP -> "WEP (Legacy Weak)"
                WifiInfo.SECURITY_TYPE_PSK -> "WPA / WPA2-PSK"
                WifiInfo.SECURITY_TYPE_EAP -> "WPA2 Enterprise (EAP)"
                WifiInfo.SECURITY_TYPE_SAE -> "WPA3-Personal (SAE)"
                WifiInfo.SECURITY_TYPE_OWE -> "Enhanced Open (OWE)"
                WifiInfo.SECURITY_TYPE_EAP_WPA3_ENTERPRISE -> "WPA3 Enterprise"
                WifiInfo.SECURITY_TYPE_EAP_WPA3_ENTERPRISE_192_BIT -> "WPA3-192 Enterprise"
                else -> "Encrypted Wi-Fi"
            }
        } else if (wifiConnected) "WPA/WPA2/WPA3" else "N/A"

        val txSpeed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            transportWifiInfo?.txLinkSpeedMbps ?: 0
        } else transportWifiInfo?.linkSpeed ?: 0

        val rxSpeed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            transportWifiInfo?.rxLinkSpeedMbps ?: 0
        } else transportWifiInfo?.linkSpeed ?: 0

        val supports6Ghz = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            wifiMgr?.is6GHzBandSupported == true
        } else false

        val wifiDetails = WifiDetailedTelemetry(
            wifiEnabled = wifiEnabled,
            isWifiConnected = wifiConnected,
            hasLocationPermission = locGranted,
            ssid = cleanSsid,
            bssid = cleanBssid,
            ipv4 = ipv4Addr,
            ipv6List = ipv6List,
            subnetPrefix = subnetPrefix,
            gateway = gatewayIp,
            dhcpServer = dhcpIp,
            dnsServers = dnsList,
            interfaceName = linkProps?.interfaceName ?: "N/A",
            mtu = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) linkProps?.mtu ?: 0 else 0,
            rssiDbm = rssi,
            signalQuality = signalQuality,
            signalBars = signalLevel,
            linkSpeedMbps = transportWifiInfo?.linkSpeed ?: 0,
            txLinkSpeedMbps = txSpeed,
            rxLinkSpeedMbps = rxSpeed,
            frequencyMhz = freq,
            bandLabel = band,
            channelNumber = channel,
            wifiStandard = standardLabel,
            securityType = securityLabel,
            supports5Ghz = wifiMgr?.is5GHzBandSupported == true,
            supports6Ghz = supports6Ghz,
            isHiddenSsid = transportWifiInfo?.hiddenSSID == true,
            isPrivateDnsActive = linkProps?.isPrivateDnsActive == true,
            privateDnsServerName = linkProps?.privateDnsServerName.orEmpty()
        )

        return NetworkTelemetry(
            isConnected = connected,
            transportLabel = transport,
            isVpnActive = isVpn,
            isMetered = isMetered,
            isValidated = isValidated,
            isCaptivePortal = isCaptive,
            downBandwidthKbps = downKbps,
            upBandwidthKbps = upKbps,
            totalRxBytes = totalRx,
            totalTxBytes = totalTx,
            mobileRxBytes = mobileRx,
            mobileTxBytes = mobileTx,
            localIpAddresses = ips,
            wifiDetails = wifiDetails
        )
    }

    fun runTcpPingDiagnostic(host: String, port: Int = 443): PingDiagnosticResult {
        val cleanHost = host.trim().ifBlank { "1.1.1.1" }
        return runCatching {
            val startNs = System.nanoTime()
            val addr = InetAddress.getByName(cleanHost)
            val resolved = addr.hostAddress ?: cleanHost
            Socket().use { socket ->
                socket.connect(InetSocketAddress(addr, port), 2500)
            }
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            PingDiagnosticResult(
                target = cleanHost,
                port = port,
                reachable = true,
                latencyMs = elapsedMs,
                resolvedIp = resolved
            )
        }.getOrElse { err ->
            PingDiagnosticResult(
                target = cleanHost,
                port = port,
                reachable = false,
                latencyMs = 0L,
                resolvedIp = "Unresolved",
                error = err.localizedMessage ?: "Connection timed out"
            )
        }
    }

    private fun intToIp(ip: Int): String {
        return "${ip and 0xFF}.${ip shr 8 and 0xFF}.${ip shr 16 and 0xFF}.${ip shr 24 and 0xFF}"
    }

    private fun freqToWifiChannel(freqMhz: Int): Int {
        return when {
            freqMhz == 2484 -> 14
            freqMhz in 2412..2472 -> (freqMhz - 2407) / 5
            freqMhz in 5170..5885 -> (freqMhz - 5000) / 5
            freqMhz in 5955..7115 -> (freqMhz - 5950) / 5
            else -> 0
        }
    }

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun isInternetAvailableForDownload(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun getAppUsageStats(hoursBack: Int = 24): List<AppUsageStatItem> {
        return getDailyUsageSummary(0).topApps
    }

    fun getDailyUsageSummary(dayOffsetFromToday: Int = 0): DailyUsageSummary {
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -dayOffsetFromToday)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dayStart = cal.timeInMillis
        val dayEnd = if (dayOffsetFromToday == 0) {
            System.currentTimeMillis()
        } else {
            dayStart + 86_400_000L - 1L
        }

        if (!hasUsageStatsPermission()) {
            return DailyUsageSummary(dayStart, 0L, 0, emptyList(), emptyList(), null)
        }

        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val pm = context.packageManager
        val appLabelCache = mutableMapOf<String, String>()
        fun labelFor(pkg: String): String = appLabelCache.getOrPut(pkg) {
            runCatching {
                pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
            }.getOrDefault(pkg)
        }

        val events = usm.queryEvents(dayStart, dayEnd)
        val event = UsageEvents.Event()
        val activeStarts = mutableMapOf<String, Long>()
        val sessions = mutableListOf<AppSessionTimelineItem>()
        val totals = mutableMapOf<String, Long>()
        val launches = mutableMapOf<String, Int>()
        val firstUsed = mutableMapOf<String, Long>()
        val lastUsed = mutableMapOf<String, Long>()
        val hourBuckets = LongArray(24)

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    activeStarts[pkg] = event.timeStamp
                    launches[pkg] = (launches[pkg] ?: 0) + 1
                    if (!firstUsed.containsKey(pkg)) firstUsed[pkg] = event.timeStamp
                    lastUsed[pkg] = event.timeStamp
                }
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> {
                    val startTs = activeStarts.remove(pkg) ?: continue
                    val dur = (event.timeStamp - startTs).coerceAtLeast(0L)
                    if (dur >= 1000L) {
                        totals[pkg] = (totals[pkg] ?: 0L) + dur
                        lastUsed[pkg] = event.timeStamp
                        val hour = Calendar.getInstance().apply { timeInMillis = startTs }
                            .get(Calendar.HOUR_OF_DAY)
                        hourBuckets[hour] += dur
                        sessions.add(
                            AppSessionTimelineItem(
                                packageName = pkg,
                                appName = labelFor(pkg),
                                startTime = startTs,
                                endTime = event.timeStamp,
                                durationMillis = dur
                            )
                        )
                    }
                }
            }
        }

        if (totals.isEmpty()) {
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, dayStart, dayEnd).orEmpty()
            stats.filter { it.totalTimeInForeground > 0 }.forEach { st ->
                totals[st.packageName] = (totals[st.packageName] ?: 0L) + st.totalTimeInForeground
                lastUsed[st.packageName] = maxOf(lastUsed[st.packageName] ?: 0L, st.lastTimeUsed)
                if (!firstUsed.containsKey(st.packageName)) firstUsed[st.packageName] = st.firstTimeStamp
            }
        }

        val topApps = totals.entries
            .sortedByDescending { it.value }
            .take(30)
            .map { (pkg, dur) ->
                AppUsageStatItem(
                    packageName = pkg,
                    appName = labelFor(pkg),
                    totalForegroundMillis = dur,
                    lastTimeUsed = lastUsed[pkg] ?: dayStart,
                    launchCount = launches[pkg] ?: 1,
                    firstUsedTime = firstUsed[pkg] ?: dayStart
                )
            }

        val peakHour = hourBuckets.indices.maxByOrNull { hourBuckets[it] }
            ?.takeIf { hourBuckets[it] > 0L }

        return DailyUsageSummary(
            dateMillis = dayStart,
            totalScreenTimeMillis = totals.values.sum(),
            totalLaunches = launches.values.sum(),
            topApps = topApps,
            timelineSessions = sessions.sortedByDescending { it.startTime }.take(60),
            mostActiveHour = peakHour
        )
    }

    fun getLauncherAppsWithPermissions(): List<InstalledAppPermissionItem> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveList = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        return resolveList
            .map { it.activityInfo.packageName }
            .distinct()
            .filter { it != context.packageName }
            .map { pkg ->
                val label = runCatching {
                    pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                }.getOrDefault(pkg)
                InstalledAppPermissionItem(
                    packageName = pkg,
                    appName = label,
                    hasCamera = pm.checkPermission(Manifest.permission.CAMERA, pkg) == PackageManager.PERMISSION_GRANTED,
                    hasMic = pm.checkPermission(Manifest.permission.RECORD_AUDIO, pkg) == PackageManager.PERMISSION_GRANTED,
                    hasLocation = pm.checkPermission(Manifest.permission.ACCESS_FINE_LOCATION, pkg) == PackageManager.PERMISSION_GRANTED ||
                        pm.checkPermission(Manifest.permission.ACCESS_COARSE_LOCATION, pkg) == PackageManager.PERMISSION_GRANTED,
                    hasBackgroundLocation = pm.checkPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION, pkg) == PackageManager.PERMISSION_GRANTED
                )
            }
            .sortedBy { it.appName.lowercase() }
    }

    private fun readCpuFrequenciesMhz(cores: Int): List<Int> {
        return (0 until cores).map { idx ->
            runCatching {
                val f = File("/sys/devices/system/cpu/cpu$idx/cpufreq/scaling_cur_freq")
                if (f.exists() && f.canRead()) {
                    (f.readText().trim().toLong() / 1000L).toInt()
                } else 0
            }.getOrDefault(0)
        }
    }

    private fun readCpuGovernor(): String {
        return runCatching {
            val f = File("/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor")
            if (f.exists() && f.canRead()) f.readText().trim() else "schedutil / kernel"
        }.getOrDefault("kernel-managed")
    }

    private fun getThermalStatusLabel(): String {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return "Nominal"
        return when (pm.currentThermalStatus) {
            PowerManager.THERMAL_STATUS_NONE -> "Nominal (Cool)"
            PowerManager.THERMAL_STATUS_LIGHT -> "Light Warmth"
            PowerManager.THERMAL_STATUS_MODERATE -> "Moderate Load"
            PowerManager.THERMAL_STATUS_SEVERE -> "High Thermal"
            PowerManager.THERMAL_STATUS_CRITICAL -> "Critical Heat"
            PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency Throttle"
            else -> "Nominal"
        }
    }

    @Suppress("DEPRECATION")
    fun getHardwareInfo(): DeviceHardwareInfo {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val dm = context.resources.displayMetrics

        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val display: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { context.display }.getOrNull() ?: wm.defaultDisplay
        } else {
            wm.defaultDisplay
        }
        val refreshRate = display?.refreshRate ?: 60f
        val supportedRates = display?.supportedModes
            ?.map { it.refreshRate.roundToInt() }
            ?.distinct()
            ?.sorted()
            ?.joinToString(" / ") { "${it}Hz" }
            ?: "${refreshRate.roundToInt()}Hz"

        val isHdr = display?.isHdr == true
        val isWideGamut = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            display?.isWideColorGamut == true
        } else false

        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val curFreqs = readCpuFrequenciesMhz(cores)
        val coreLines = (0 until cores).map { idx ->
            val maxMhz = runCatching {
                val mf = File("/sys/devices/system/cpu/cpu$idx/cpufreq/cpuinfo_max_freq")
                if (mf.exists() && mf.canRead()) (mf.readText().trim().toLong() / 1000L).toInt() else 0
            }.getOrDefault(0)
            val cur = curFreqs.getOrElse(idx) { 0 }
            when {
                cur > 0 && maxMhz > 0 -> "Core $idx: $cur MHz (Max $maxMhz MHz)"
                cur > 0 -> "Core $idx: $cur MHz"
                else -> "Core $idx: Kernel Governor Controlled"
            }
        }

        val socLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mfg = Build.SOC_MANUFACTURER.takeIf { it != Build.UNKNOWN }.orEmpty()
            val mod = Build.SOC_MODEL.takeIf { it != Build.UNKNOWN }.orEmpty()
            listOf(mfg, mod).filter { it.isNotBlank() }.joinToString(" ").ifBlank { Build.HARDWARE }
        } else Build.HARDWARE

        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        val camIds = runCatching { cm?.cameraIdList?.toList().orEmpty() }.getOrDefault(emptyList())
        val hasFlash = runCatching {
            camIds.any { id ->
                cm?.getCameraCharacteristics(id)?.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrDefault(false)

        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensorItems = sm.getSensorList(Sensor.TYPE_ALL).map { s ->
            DeviceSensorItem(
                name = s.name,
                vendor = s.vendor,
                typeLabel = s.stringType.substringAfterLast('.').uppercase(Locale.US),
                powerMa = s.power,
                maxRange = s.maximumRange
            )
        }

        val rt = Runtime.getRuntime()
        val javaUsed = rt.totalMemory() - rt.freeMemory()

        return DeviceHardwareInfo(
            model = Build.MODEL,
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            brand = Build.BRAND.replaceFirstChar { it.uppercase() },
            deviceCodename = Build.DEVICE,
            board = Build.BOARD,
            hardware = Build.HARDWARE,
            socInfo = socLabel,
            bootloader = Build.BOOTLOADER,
            buildId = Build.DISPLAY,
            fingerprint = Build.FINGERPRINT,
            kernelVersion = System.getProperty("os.version") ?: "Linux Kernel",
            androidVersion = Build.VERSION.RELEASE ?: "Unknown",
            apiLevel = Build.VERSION.SDK_INT,
            securityPatch = Build.VERSION.SECURITY_PATCH,
            supportedAbis = Build.SUPPORTED_ABIS.joinToString(", "),
            cpuCores = cores,
            cpuFreqsPerCore = coreLines,
            cpuGovernor = readCpuGovernor(),
            thermalStatus = getThermalStatusLabel(),
            uptimeMillis = SystemClock.elapsedRealtime(),
            totalRamBytes = memInfo.totalMem,
            availableRamBytes = memInfo.availMem,
            lowMemThresholdBytes = memInfo.threshold,
            javaHeapUsedBytes = javaUsed,
            javaHeapMaxBytes = rt.maxMemory(),
            nativeHeapBytes = Debug.getNativeHeapAllocatedSize(),
            screenDimensions = "${dm.widthPixels} × ${dm.heightPixels} (${dm.densityDpi} dpi)",
            refreshRateHz = refreshRate,
            supportedRefreshRates = supportedRates,
            isHdrSupported = isHdr,
            isWideColorGamut = isWideGamut,
            cameraCount = camIds.size,
            hasRearFlash = hasFlash,
            keystoreHardwareReady = KeystoreCryptoEngine.isHardwareKeystoreReady(),
            sensors = sensorItems
        )
    }

    fun getPrivacyAuditSummary(): PrivacyAuditSummary {
        val roleManager = context.getSystemService(RoleManager::class.java)
        val callRoleHeld = roleManager?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val dndGranted = nm.isNotificationPolicyAccessGranted

        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else true

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val exactAlarmGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else true

        var cameraBlocked: Boolean? = null
        var micBlocked: Boolean? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val spm = context.getSystemService(SensorPrivacyManager::class.java)
            if (spm != null) {
                cameraBlocked = runCatching {
                    !spm.supportsSensorToggle(SensorPrivacyManager.Sensors.CAMERA)
                }.getOrNull()
                micBlocked = runCatching {
                    !spm.supportsSensorToggle(SensorPrivacyManager.Sensors.MICROPHONE)
                }.getOrNull()
            }
        }

        return PrivacyAuditSummary(
            callScreeningRoleHeld = callRoleHeld,
            dndPolicyAccessGranted = dndGranted,
            usageStatsAccessGranted = hasUsageStatsPermission(),
            notificationsGranted = notifGranted,
            exactAlarmGranted = exactAlarmGranted,
            biometricStatus = BiometricAuthManager.checkStatus(context),
            cameraSensorBlocked = cameraBlocked,
            micSensorBlocked = micBlocked,
            keystoreReady = KeystoreCryptoEngine.isHardwareKeystoreReady()
        )
    }

    fun createCallScreeningRoleIntent(): Intent? {
        val roleManager = context.getSystemService(RoleManager::class.java) ?: return null
        return if (roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
            roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
        } else null
    }

    fun openUsageAccessSettings() {
        context.startActivity(
            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openWifiSettings() {
        context.startActivity(
            Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openDndPolicySettings() {
        context.startActivity(
            Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openPrivacySettings() {
        val action = Settings.ACTION_PRIVACY_SETTINGS
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openLocationSettings() {
        context.startActivity(
            Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.startActivity(
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
