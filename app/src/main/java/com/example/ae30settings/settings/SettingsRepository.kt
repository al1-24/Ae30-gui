package com.example.ae30settings.settings

import com.example.ae30settings.midi.MidiConnectionManager
import com.example.ae30settings.midi.RolandSysex
import com.example.ae30settings.midi.RolandSysex.Incoming
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

sealed interface Ae30Error {
    data object NotConnected : Ae30Error
    data class ReadTimeout(val param: ParameterDef) : Ae30Error
    data class SendFailed(val param: ParameterDef) : Ae30Error
}

class SettingsRepository(private val midi: MidiConnectionManager) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _values = MutableStateFlow<Map<String, Int>>(emptyMap())
    val values: StateFlow<Map<String, Int>> = _values.asStateFlow()

    private val _errors = MutableSharedFlow<Ae30Error>(extraBufferCapacity = 16)
    val errors: SharedFlow<Ae30Error> = _errors.asSharedFlow()

    private val pending = HashMap<String, kotlinx.coroutines.CompletableDeferred<Int>>()

    init {
        scope.launch {
            midi.incoming.collect { raw ->
                val msg = RolandSysex.parse(raw) ?: return@collect
                if (msg is Incoming.Dt1) {
                    val def = Ae30Parameters.all.firstOrNull {
                        it.address.contentEquals(msg.address)
                    } ?: return@collect
                    val data = msg.data.firstOrNull() ?: return@collect
                    val signed = if (def.signed && data >= 0x40) data - 0x80 else data
                    pending.remove(def.id)?.complete(signed)
                    _values.value = _values.value + (def.id to signed)
                }
            }
        }
        scope.launch {
            midi.connection.collect { conn ->
                if (conn == null) {
                    pending.values.forEach { it.cancel() }
                    pending.clear()
                    _values.value = emptyMap()
                }
            }
        }
    }

    suspend fun readAll(): Map<String, Int> {
        val conn = midi.connection.value ?: run {
            _errors.tryEmit(Ae30Error.NotConnected)
            return emptyMap()
        }
        val results = HashMap<String, Int>()
        for (def in Ae30Parameters.all) {
            try {
                val value = withTimeout(1500) { read(def) }
                results[def.id] = value
            } catch (e: TimeoutCancellationException) {
                _errors.tryEmit(Ae30Error.ReadTimeout(def))
            }
        }
        _values.value = _values.value + results
        return results
    }

    suspend fun write(def: ParameterDef, value: Int): Boolean {
        val wire = if (def.signed) value and 0x7F else value
        val msg = RolandSysex.dt1(Ae30Parameters.deviceId, def.address, intArrayOf(wire))
        val sent = midi.send(msg)
        if (!sent) {
            _errors.tryEmit(Ae30Error.SendFailed(def))
        } else {
            _values.value = _values.value + (def.id to value)
        }
        return sent
    }

    private suspend fun read(def: ParameterDef): Int {
        val deferred = kotlinx.coroutines.CompletableDeferred<Int>()
        pending[def.id] = deferred
        val msg = RolandSysex.rq1(Ae30Parameters.deviceId, def.address, 1)
        if (!midi.send(msg)) {
            pending.remove(def.id)
            throw IllegalStateException("send failed")
        }
        return deferred.await()
    }
}
