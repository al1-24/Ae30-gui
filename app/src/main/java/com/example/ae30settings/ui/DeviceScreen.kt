package com.example.ae30settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ae30settings.midi.MidiDeviceSummary
import com.example.ae30settings.viewmodel.SettingsViewModel

@Composable
fun DeviceScreen(
    viewModel: SettingsViewModel,
    onGoToSettings: () -> Unit
) {
    val devices by viewModel.devices.collectAsStateWithLifecycle()
    val selected by viewModel.selectedDevice.collectAsStateWithLifecycle()
    val status by viewModel.connectionStatus.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("Appareils MIDI", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            status.ifEmpty { "Sélectionne l'Aerophone AE-30 dans la liste." },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(12.dp))

        if (devices.isEmpty()) {
            Text(
                "Aucun appareil MIDI détecté. Allume l'AE-30 et vérifie le Bluetooth " +
                    "(Paramètres > Applications connectées > MIDI) ou le câble USB-OTG."
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(devices, key = { it.id }) { device ->
                    DeviceCard(
                        device = device,
                        selected = selected?.id == device.id,
                        onConnect = { viewModel.connect(device) },
                        onDisconnect = { viewModel.disconnect() }
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onGoToSettings,
            enabled = selected != null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Ouvrir les réglages système")
        }
    }
}

@Composable
private fun DeviceCard(
    device: MidiDeviceSummary,
    selected: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(device.name, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "${device.manufacturer} • ${device.transport}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (selected) {
                    OutlinedButton(onClick = onDisconnect) { Text("Déconnecter") }
                } else {
                    Button(onClick = onConnect) { Text("Connecter") }
                }
            }
        }
    }
}
