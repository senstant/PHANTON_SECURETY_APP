package com.example.core.system

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

class AntiTheftController(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var alarmJob: Job? = null
    private var strobeJob: Job? = null
    private var sosJob: Job? = null
    private var whistleJob: Job? = null
    private var torchStrobeJob: Job? = null
    private var cprJob: Job? = null

    private val _isSounding = MutableStateFlow(false)
    val isSounding: StateFlow<Boolean> = _isSounding.asStateFlow()

    private val _isSosMorseActive = MutableStateFlow(false)
    val isSosMorseActive: StateFlow<Boolean> = _isSosMorseActive.asStateFlow()

    private val _isWhistleActive = MutableStateFlow(false)
    val isWhistleActive: StateFlow<Boolean> = _isWhistleActive.asStateFlow()

    private val _isSteadyTorchOn = MutableStateFlow(false)
    val isSteadyTorchOn: StateFlow<Boolean> = _isSteadyTorchOn.asStateFlow()

    private val _isTorchStrobeActive = MutableStateFlow(false)
    val isTorchStrobeActive: StateFlow<Boolean> = _isTorchStrobeActive.asStateFlow()

    private val _isCprMetronomeActive = MutableStateFlow(false)
    val isCprMetronomeActive: StateFlow<Boolean> = _isCprMetronomeActive.asStateFlow()

    private val _cprBeatCount = MutableStateFlow(0)
    val cprBeatCount: StateFlow<Int> = _cprBeatCount.asStateFlow()

    fun triggerSiren() {
        if (_isSounding.value) return
        _isSounding.value = true

        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            am.setStreamVolume(AudioManager.STREAM_ALARM, (max * 0.85f).toInt().coerceAtLeast(1), 0)
        }

        alarmJob = scope.launch {
            val sampleRate = 22050
            val bufferSamples = sampleRate / 10
            val buffer = ShortArray(bufferSamples)
            val track = createAlarmTrack(sampleRate, bufferSamples * 2)

            track?.play()
            var phase = 0.0
            var tick = 0
            while (isActive && _isSounding.value) {
                val freq = if ((tick / 4) % 2 == 0) 920.0 else 1380.0
                val increment = 2.0 * PI * freq / sampleRate
                for (i in buffer.indices) {
                    buffer[i] = (sin(phase) * Short.MAX_VALUE * 0.8).toInt().toShort()
                    phase += increment
                    if (phase > 2.0 * PI) phase -= 2.0 * PI
                }
                track?.write(buffer, 0, buffer.size)
                tick++
            }
            runCatching {
                track?.stop()
                track?.release()
            }
        }

        strobeJob = scope.launch {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            val torchCameraId = findTorchCameraId(cm)
            val vibrator = getVibrator()

            var torchOn = false
            while (isActive && _isSounding.value) {
                torchOn = !torchOn
                if (torchCameraId != null) {
                    runCatching { cm?.setTorchMode(torchCameraId, torchOn) }
                }
                vibrator?.vibrate(
                    VibrationEffect.createOneShot(180, VibrationEffect.DEFAULT_AMPLITUDE)
                )
                delay(280L)
            }
            if (torchCameraId != null) {
                runCatching { cm?.setTorchMode(torchCameraId, false) }
            }
        }
    }

    fun stopSiren() {
        _isSounding.value = false
        alarmJob?.cancel()
        strobeJob?.cancel()
        alarmJob = null
        strobeJob = null
    }

    fun toggleSosMorseBeacon(customMessage: String = "SOS") {
        if (_isSosMorseActive.value) {
            stopSosMorseBeacon()
        } else {
            startSosMorseBeacon(customMessage)
        }
    }

    fun startSosMorseBeacon(message: String = "SOS") {
        stopTorchOnly()
        stopTorchStrobe()
        if (_isSosMorseActive.value) return
        _isSosMorseActive.value = true
        val clean = message.trim().uppercase().ifBlank { "SOS" }
        val pattern = encodeMorseTimings(clean)
        sosJob = scope.launch {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            val torchId = findTorchCameraId(cm)
            while (isActive && _isSosMorseActive.value) {
                for ((on, ms) in pattern) {
                    if (!isActive || !_isSosMorseActive.value) break
                    if (torchId != null) runCatching { cm?.setTorchMode(torchId, on) }
                    delay(ms)
                }
            }
            if (torchId != null) runCatching { cm?.setTorchMode(torchId, false) }
        }
    }

    fun stopSosMorseBeacon() {
        _isSosMorseActive.value = false
        sosJob?.cancel()
        sosJob = null
        setTorch(false)
    }

    fun toggleSteadyTorch() {
        if (_isSteadyTorchOn.value) {
            stopTorchOnly()
        } else {
            stopSosMorseBeacon()
            stopTorchStrobe()
            _isSteadyTorchOn.value = true
            setTorch(true)
        }
    }

    private fun stopTorchOnly() {
        _isSteadyTorchOn.value = false
        setTorch(false)
    }

    fun toggleTorchStrobe(intervalMs: Long = 160L) {
        if (_isTorchStrobeActive.value) {
            stopTorchStrobe()
        } else {
            stopSosMorseBeacon()
            stopTorchOnly()
            _isTorchStrobeActive.value = true
            torchStrobeJob = scope.launch {
                val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                val id = findTorchCameraId(cm)
                var on = false
                while (isActive && _isTorchStrobeActive.value) {
                    on = !on
                    if (id != null) runCatching { cm?.setTorchMode(id, on) }
                    delay(intervalMs.coerceIn(70L, 1000L))
                }
                if (id != null) runCatching { cm?.setTorchMode(id, false) }
            }
        }
    }

    fun stopTorchStrobe() {
        _isTorchStrobeActive.value = false
        torchStrobeJob?.cancel()
        torchStrobeJob = null
        setTorch(false)
    }

    fun toggleRescueWhistle() {
        if (_isWhistleActive.value) stopRescueWhistle() else startRescueWhistle()
    }

    fun startRescueWhistle() {
        if (_isWhistleActive.value) return
        _isWhistleActive.value = true
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            am.setStreamVolume(AudioManager.STREAM_ALARM, (max * 0.9f).toInt().coerceAtLeast(1), 0)
        }
        whistleJob = scope.launch {
            val sampleRate = 22050
            val bufferSamples = sampleRate / 10
            val buffer = ShortArray(bufferSamples)
            val track = createAlarmTrack(sampleRate, bufferSamples * 2)
            track?.play()
            var phase = 0.0
            val increment = 2.0 * PI * 3150.0 / sampleRate
            while (isActive && _isWhistleActive.value) {
                for (i in buffer.indices) {
                    buffer[i] = (sin(phase) * Short.MAX_VALUE * 0.85).toInt().toShort()
                    phase += increment
                    if (phase > 2.0 * PI) phase -= 2.0 * PI
                }
                track?.write(buffer, 0, buffer.size)
            }
            runCatching {
                track?.stop()
                track?.release()
            }
        }
    }

    fun stopRescueWhistle() {
        _isWhistleActive.value = false
        whistleJob?.cancel()
        whistleJob = null
    }

    /**
     * 110 BPM CPR Chest Compression Metronome (AHA standard 100-120 BPM) with audio + haptic beat.
     */
    fun toggleCprMetronome() {
        if (_isCprMetronomeActive.value) {
            stopCprMetronome()
        } else {
            _isCprMetronomeActive.value = true
            _cprBeatCount.value = 0
            cprJob = scope.launch {
                val sampleRate = 22050
                val clickSamples = (sampleRate * 0.055).toInt() // 55ms crisp beep
                val clickBuf = ShortArray(clickSamples)
                for (i in clickBuf.indices) {
                    val env = 1.0 - (i.toDouble() / clickSamples)
                    clickBuf[i] = (sin(2.0 * PI * 880.0 * i / sampleRate) * Short.MAX_VALUE * 0.75 * env).toInt().toShort()
                }
                val vibrator = getVibrator()
                val track = createAlarmTrack(sampleRate, clickSamples * 2)
                track?.play()
                while (isActive && _isCprMetronomeActive.value) {
                    _cprBeatCount.value += 1
                    vibrator?.vibrate(VibrationEffect.createOneShot(45, VibrationEffect.DEFAULT_AMPLITUDE))
                    track?.write(clickBuf, 0, clickBuf.size)
                    delay(545L) // ~110 BPM
                }
                runCatching {
                    track?.stop()
                    track?.release()
                }
            }
        }
    }

    fun stopCprMetronome() {
        _isCprMetronomeActive.value = false
        cprJob?.cancel()
        cprJob = null
    }

    private fun setTorch(on: Boolean) {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        findTorchCameraId(cm)?.let { id -> runCatching { cm?.setTorchMode(id, on) } }
    }

    private fun getVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun createAlarmTrack(sampleRate: Int, bufferSizeBytes: Int): AudioTrack? {
        return runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSizeBytes.coerceAtLeast(1024))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull()
    }

    private fun encodeMorseTimings(text: String): List<Pair<Boolean, Long>> {
        val map = mapOf(
            'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".",
            'F' to "..-.", 'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---",
            'K' to "-.-", 'L' to ".-..", 'M' to "--", 'N' to "-.", 'O' to "---",
            'P' to ".--.", 'Q' to "--.-", 'R' to ".-.", 'S' to "...", 'T' to "-",
            'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-", 'Y' to "-.--",
            'Z' to "--..", '0' to "-----", '1' to ".----", '2' to "..---", '3' to "...--",
            '4' to "....-", '5' to ".....", '6' to "-....", '7' to "--...", '8' to "---..", '9' to "----."
        )
        val unit = 180L
        val out = mutableListOf<Pair<Boolean, Long>>()
        text.forEachIndexed { idx, ch ->
            if (ch == ' ') {
                out.add(false to unit * 4)
            } else {
                val code = map[ch] ?: return@forEachIndexed
                code.forEachIndexed { cIdx, sym ->
                    out.add(true to if (sym == '.') unit else unit * 3)
                    if (cIdx < code.lastIndex) out.add(false to unit)
                }
                if (idx < text.lastIndex) out.add(false to unit * 3)
            }
        }
        out.add(false to 1200L)
        return out
    }

    private fun findTorchCameraId(cm: CameraManager?): String? {
        return runCatching {
            cm?.cameraIdList?.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }
}
