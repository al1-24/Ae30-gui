package com.example.ae30settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ae30settings.settings.Category
import com.example.ae30settings.settings.ParameterDef
import com.example.ae30settings.viewmodel.SettingsViewModel

@Composable
fun SystemSettingsScreen(
    viewModel: SettingsViewModel,
    onBackToDevices: () -> Unit
) {
    val values by viewModel.values.collectAsStateWithLifecycle()
    val status by viewModel.connectionStatus.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val selected by viewModel.selectedDevice.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf(Category.BREATH) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("Réglages système AE-30", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(4.dp))
        Text(
            if (selected != null) status else "Non connecté",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(12.dp))

        val categories = Category.entries
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            categories.forEachIndexed { index, category ->
                SegmentedButton(
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    shape = SegmentedButtonDefaults.itemShape(index, categories.size)
                ) {
                    Text(category.label, maxLines = 1)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            viewModel.parametersFor(selectedCategory).forEach { def ->
                ParameterCard(
                    def = def,
                    value = values[def.id],
                    onWrite = { viewModel.write(def, it) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onBackToDevices) { Text("Appareil") }
            Button(
                onClick = { viewModel.readAll() },
                enabled = !busy && selected != null
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.height(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Lire depuis l'AE-30")
                }
            }
            OutlinedButton(
                onClick = { viewModel.commitSystem() },
                enabled = !busy && selected != null
            ) {
                Text("Sauvegarder")
            }
        }
    }
}

@Composable
private fun ParameterCard(
    def: ParameterDef,
    value: Int?,
    onWrite: (Int) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(def.label, style = MaterialTheme.typography.titleSmall)
                Text(
                    value?.let { def.labelFor(it) } ?: "—",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(8.dp))
            if (def.choices.isNotEmpty()) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    def.choices.forEachIndexed { index, choice ->
                        SegmentedButton(
                            selected = value == choice.value,
                            onClick = { onWrite(choice.value) },
                            shape = SegmentedButtonDefaults.itemShape(index, def.choices.size)
                        ) {
                            Text(choice.label, maxLines = 1)
                        }
                    }
                }
            } else {
                var sliderValue by remember(value) {
                    mutableFloatStateOf(
                        (value ?: def.defaultValue).toFloat()
                            .coerceIn(def.min.toFloat(), def.max.toFloat())
                    )
                }
                Slider(
                    value = sliderValue,
                    valueRange = def.min.toFloat()..def.max.toFloat(),
                    steps = if (def.max - def.min > 1) def.max - def.min - 1 else 0,
                    onValueChange = { sliderValue = it },
                    onValueChangeFinished = {
                        onWrite(sliderValue.toInt())
                    }
                )
            }
        }
    }
}
