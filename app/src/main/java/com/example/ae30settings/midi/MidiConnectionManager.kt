package com.example.ae30settings.midi

import android.content.Context
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.media.midi.MidiOutputPort
import android.media.midi.MidiReceiver
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

data class MidiDeviceSummary(
    val id: Int,
    val name: String,
    val manufacturer: String,
    val transport: String,
    val inputPortCount: Int,
    val outputPortCount: Int,
    val info: MidiDeviceInfo
)

data class MidiConnection(
    val device: MidiDevice,
    val info: MidiDeviceInfo,
    val inputPortIndex: Int,
    val outputPortIndex: Int
) {
    fun send(message: ByteArray) {
        val port = device.openInputPort(inputPortIndex) ?: return
        try {
            port.send(message, 0, message.size)
        } finally {
            port.close()
        }
    }
}

class MidiConnectionManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val handler = Handler(Looper.getMainLooper())

    private val midiManager: MidiManager? =
        appContext.getSystemService(Context.MIDI_SERVICE) as? MidiManager

    private val _devices = MutableStateFlow<List<MidiDeviceSummary>>(emptyList())
    val devices: StateFlow<List<MidiDeviceSummary>> = _devices.asStateFlow()

    private val _connection = MutableStateFlow<MidiConnection?>(null)
    val connection: StateFlow<MidiConnection?> = _connection.asStateFlow()

    private val _incoming = MutableSharedFlow<ByteArray>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val incoming: SharedFlow<ByteArray> = _incoming.asSharedFlow()

    private var registeredListener = false
    private var receiver: MidiReceiver? = null

    fun refreshDevices() {
        val manager = midiManager ?: return
        registerListener(manager)
        _devices.value = manager.devices.mapNotNull { it.toSummary() }
    }

    private fun registerListener(manager: MidiManager) {
        if (registeredListener) return
        registeredListener = true
        manager.registerDeviceCallback(
            { info, action ->
                when (action) {
                    MidiManager.DEVICE_ADDED, MidiManager.DEVICE_OPENED ->
                        _devices.value = (_devices.value + listOfNotNull(info.toSummary()))
                            .distinctBy { it.id }
                    MidiManager.DEVICE_REMOVED -> {
                        _devices.value = _devices.value.filterNot { it.id == info.id }
                        _connection.value?.let { conn ->
                            if (conn.info.id == info.id) close()
                        }
                    }
                }
            },
            handler
        )
    }

    private fun MidiDeviceInfo.toSummary(): MidiDeviceSummary? {
        val props = properties
        val name = props.getString(MidiDeviceInfo.PROPERTY_PRODUCT_NAME)
            ?: props.getString(MidiDeviceInfo.PROPERTY_NAME)
            ?: "MIDI device ${this.id}"
        val manufacturer = props.getString(MidiDeviceInfo.PROPERTY_MANUFACTURER) ?: ""
        val transport = when (type) {
            MidiDeviceInfo.TYPE_BLUETOOTH -> "Bluetooth LE"
            MidiDeviceInfo.TYPE_USB -> "USB"
            MidiDeviceInfo.TYPE_VIRTUAL -> "Interne"
            else -> "Autre"
        }
        if (type != MidiDeviceInfo.TYPE_BLUETOOTH && type != MidiDeviceInfo.TYPE_USB) return null
        if (isPrivate) return null
        return MidiDeviceSummary(id, name, manufacturer, transport, inputPortCount, outputPortCount, this)
    }

    fun open(summary: MidiDeviceSummary, onResult: (Boolean) -> Unit) {
        val manager = midiManager ?: run {
            onResult(false)
            return
        }
        close()
        manager.openDevice(
            summary.info,
            { device ->
                if (device == null) {
                    onResult(false)
                } else {
                    val inputIndex = 0
                    val outputIndex = 0
                    if (summary.inputPortCount <= inputIndex || summary.outputPortCount <= outputIndex) {
                        device.close()
                        onResult(false)
                        return@openDevice
                    }
                    val conn = MidiConnection(device, summary.info, inputIndex, outputIndex)
                    attachReceiver(device, outputIndex)
                    _connection.value = conn
                    onResult(true)
                }
            },
            handler
        )
    }

    private fun attachReceiver(device: MidiDevice, outputPortIndex: Int) {
        val out: MidiOutputPort = device.openOutputPort(outputPortIndex) ?: return
        val rx = object : MidiReceiver() {
            override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) {
                if (count <= 0) return
                val copy = msg.copyOfRange(offset, offset + count)
                _incoming.tryEmit(copy)
            }
        }
        receiver = rx
        out.connect(rx)
    }

    fun send(message: ByteArray): Boolean {
        val conn = _connection.value ?: return false
        return try {
            conn.send(message)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun close() {
        receiver = null
        _connection.value?.let { conn ->
            try {
                conn.device.close()
            } catch (e: Exception) {
            }
        }
        _connection.value = null
    }
}
