package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SettingsVoice
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.KairoSettingsState
import com.example.data.PersonaCatalog
import com.example.device.TtsVoiceDescriptor
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun VoiceAndAccentDialog(
    settings: KairoSettingsState,
    availableTtsVoices: List<TtsVoiceDescriptor>,
    activeVoiceStatus: String,
    onSelectLanguage: (String, String) -> Unit,
    onSelectAccent: (String, String) -> Unit,
    onSelectTtsVoice: (String) -> Unit,
    onUpdateVoiceTuning: (Float, Float) -> Unit,
    onTestVoice: (String) -> Unit,
    onOpenSystemTtsSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    var modeTab by remember { mutableStateOf(0) } // 0 = Accents, 1 = Languages, 2 = Device TTS & Clarity
    var search by remember { mutableStateOf("") }
    var customValue by remember {
        mutableStateOf(
            if (modeTab == 0) settings.customAccentName else settings.customLanguageName
        )
    }
    var rateSlider by remember { mutableFloatStateOf(settings.voiceRate) }
    var pitchSlider by remember { mutableFloatStateOf(settings.voicePitch) }

    val regions = listOf("All", "Nigeria", "Africa", "Europe", "Americas", "Asia & Pacific", "Global Accents")
    var selectedRegion by remember { mutableStateOf("All") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Accent, Language & Voice")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = modeTab == 0,
                            onClick = { modeTab = 0; search = "" },
                            label = { Text("Accents") },
                            modifier = Modifier.testTag("voice_dialog_accents_tab")
                        )
                    }
                    item {
                        FilterChip(
                            selected = modeTab == 1,
                            onClick = { modeTab = 1; search = "" },
                            label = { Text("Languages") },
                            modifier = Modifier.testTag("voice_dialog_languages_tab")
                        )
                    }
                    item {
                        FilterChip(
                            selected = modeTab == 2,
                            onClick = { modeTab = 2 },
                            label = { Text("Clarity & Engine") },
                            modifier = Modifier.testTag("voice_dialog_clarity_tab")
                        )
                    }
                }

                when (modeTab) {
                    0 -> {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(regions) { region ->
                                FilterChip(
                                    selected = selectedRegion == region,
                                    onClick = { selectedRegion = region },
                                    label = { Text(region) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            label = { Text("Search British, American, Australian, Nigerian, Indian…") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = customValue,
                                onValueChange = { customValue = it },
                                label = { Text("Or enter custom accent") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    if (customValue.isNotBlank()) {
                                        onSelectAccent("custom", customValue.trim())
                                    }
                                }
                            ) {
                                Text("Use")
                            }
                        }
                        val filteredAccents = PersonaCatalog.supportedAccents.filter { accent ->
                            val matchesRegion = selectedRegion == "All" || accent.regionGroup == selectedRegion
                            val matchesQuery = search.isBlank() ||
                                accent.displayName.contains(search, ignoreCase = true) ||
                                accent.regionGroup.contains(search, ignoreCase = true)
                            matchesRegion && matchesQuery
                        }
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                        ) {
                            items(filteredAccents, key = { it.id }) { accent ->
                                val selected = settings.voiceAccentId == accent.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectAccent(accent.id, "") }
                                        .padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(accent.displayName, style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            text = "${accent.regionGroup}${if (accent.localeTag.isNotBlank()) " · ${accent.localeTag}" else ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = "Selected accent",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            label = { Text("Search global or native language") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = customValue,
                                onValueChange = { customValue = it },
                                label = { Text("Or type any native dialect") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    if (customValue.isNotBlank()) {
                                        onSelectLanguage("custom", customValue.trim())
                                    }
                                }
                            ) {
                                Text("Use")
                            }
                        }
                        val filteredLangs = PersonaCatalog.supportedLanguages.filter {
                            it.displayName.contains(search, ignoreCase = true) ||
                                it.nativeName.contains(search, ignoreCase = true)
                        }
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                        ) {
                            items(filteredLangs, key = { it.code }) { lang ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectLanguage(lang.code, "") }
                                        .padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(lang.displayName, style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            text = lang.nativeName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (lang.code == settings.languageCode) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = "Selected language",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Engine Status", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(activeVoiceStatus, style = MaterialTheme.typography.bodyMedium)
                            }
                        }

                        Column {
                            Text(
                                text = "Speaking Clarity Pace: ${String.format(Locale.US, "%.2fx", rateSlider)}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Slider(
                                value = rateSlider,
                                onValueChange = {
                                    rateSlider = (it * 20f).roundToInt() / 20f
                                    onUpdateVoiceTuning(rateSlider, pitchSlider)
                                },
                                valueRange = 0.80f..1.40f
                            )
                            Text(
                                text = "Voice Tone Pitch: ${String.format(Locale.US, "%.2fx", pitchSlider)}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Slider(
                                value = pitchSlider,
                                onValueChange = {
                                    pitchSlider = (it * 20f).roundToInt() / 20f
                                    onUpdateVoiceTuning(rateSlider, pitchSlider)
                                },
                                valueRange = 0.85f..1.25f
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenSystemTtsSettings,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.SettingsVoice, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("System TTS Voice Packs (en-NG / Global)")
                        }

                        if (availableTtsVoices.isNotEmpty()) {
                            Text("Installed Device Voices", style = MaterialTheme.typography.labelLarge)
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                            ) {
                                items(availableTtsVoices.take(25), key = { it.name }) { voice ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectTtsVoice(voice.name) }
                                            .padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = voice.displayLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (settings.ttsVoiceName == voice.name) {
                                            Icon(
                                                Icons.Default.CheckCircle,
                                                contentDescription = "Selected voice",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val accent = PersonaCatalog.findAccent(settings.voiceAccentId, settings.customAccentName)
                    val sample = if (accent.id == "pcm_ng") {
                        "How far! Kairo voice don set and dey crystal clear for your work today."
                    } else {
                        "Hello! Kairo is tuned to ${accent.displayName} with crisp, natural voice clarity."
                    }
                    onTestVoice(sample)
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(4.dp))
                Text("Test Voice")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}
