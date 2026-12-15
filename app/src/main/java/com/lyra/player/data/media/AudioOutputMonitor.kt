package com.lyra.player.data.media

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import com.lyra.player.data.model.OutputDeviceInfo
import com.lyra.player.data.model.OutputDeviceType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AudioOutputMonitor(context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val _outputDevice = MutableStateFlow(detectCurrentOutput())
    val outputDevice: StateFlow<OutputDeviceInfo> = _outputDevice.asStateFlow()

    private val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            _outputDevice.value = detectCurrentOutput()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            _outputDevice.value = detectCurrentOutput()
        }
    }

    init {
        audioManager.registerAudioDeviceCallback(callback, null)
    }

    fun detectCurrentOutput(): OutputDeviceInfo {
        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)

        val bt = outputs.firstOrNull { device ->
            device.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && device.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
        }
        if (bt != null) {
            val label = bt.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth"
            return OutputDeviceInfo(label, OutputDeviceType.BLUETOOTH)
        }

        val usb = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_USB_HEADSET || it.type == AudioDeviceInfo.TYPE_USB_DEVICE
        }
        if (usb != null) {
            val label = usb.productName?.toString()?.takeIf { it.isNotBlank() } ?: "USB Audio"
            return OutputDeviceInfo(label, OutputDeviceType.USB_AUDIO)
        }

        val wired = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
        }
        if (wired != null) {
            return OutputDeviceInfo("Headphones", OutputDeviceType.HEADPHONES)
        }

        return OutputDeviceInfo("Phone Speaker", OutputDeviceType.SPEAKER)
    }

    fun getNormalizedVolume(): Float {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return cur.toFloat() / max.toFloat()
    }

    fun setNormalizedVolume(fraction: Float) {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (fraction.coerceIn(0f, 1f) * max).toInt()
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
    }
}
