package com.example.ae30settings.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ae30settings.midi.MidiConnectionManager
import com.example.ae30settings.midi.MidiDeviceSummary
import com.example.ae30settings.settings.Ae30Error
import com.example.ae30settings.settings.Ae30Parameters
import com.example.ae30settings.settings.Category
import com.example.ae30settings.settings.ParameterDef
import com.example.ae30settings.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    val midi = MidiConnectionManager(application)
    private val repository = SettingsRepository(midi)

    val devices: StateFlow<List<MidiDeviceSummary>> = midi.devices
    val connection: StateFlow<MidiConnectionManager.MidiConnection?> = midi.connection

    val values: StateFlow<Map<String, Int>> = repository.values

    private val _selectedDevice = MutableStateFlow<MidiDeviceSummary?>(null)
    val selectedDevice: StateFlow<MidiDeviceSummary?> = _selectedDevice.asStateFlow()

    private val _connectionStatus = MutableStateFlow("")
    val connectionStatus: StateFlow<String> = _connectionStatus.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    init {
        midi.refreshDevices()
        viewModelScope.launch {
            repository.errors.collect { err ->
                _connectionStatus.value = when (err) {
                    Ae30Error.NotConnected -> "Non connecté à l'AE-30"
                    is Ae30Error.ReadTimeout -> "Lecture impossible : ${err.param.label}"
                    is Ae30Error.SendFailed -> "Envoi impossible : ${err.param.label}"
                }
            }
        }
    }

    fun connect(summary: MidiDeviceSummary) {
        _connectionStatus.value = "Connexion à ${summary.name}…"
        midi.open(summary) { ok ->
            if (ok) {
                _selectedDevice.value = summary
                _connectionStatus.value = "Connecté : ${summary.name}"
            } else {
                _selectedDevice.value = null
                _connectionStatus.value = "Échec de connexion à ${summary.name}"
            }
        }
    }

    fun disconnect() {
        midi.close()
        _selectedDevice.value = null
        _connectionStatus.value = "Déconnecté"
    }

    fun readAll() {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            repository.readAll()
            _busy.value = false
        }
    }

    fun write(def: ParameterDef, value: Int) {
        viewModelScope.launch {
            repository.write(def, value)
        }
    }

    fun commitSystem() {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            repository.commitSystem()
            _connectionStatus.value = "Réglages système sauvegardés"
            _busy.value = false
        }
    }

    fun parametersFor(category: Category): List<ParameterDef> =
        Ae30Parameters.all.filter { it.category == category }
}
