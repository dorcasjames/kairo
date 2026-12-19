package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddAlarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.network.LiveBiblePassage
import com.example.network.LiveExploreClient

private val POPULAR_BIBLE_PASSAGES = listOf(
    "John 3:16",
    "Psalm 23",
    "Proverbs 3:5-6",
    "Romans 8:28",
    "Isaiah 41:10",
    "Philippians 4:6-7"
)

private val HEALTH_EDUCATION_TOPICS = listOf(
    "Calm first-aid steps for a minor burn or cut",
    "Questions to ask my doctor at an annual checkup",
    "Balanced daily hydration, nutrition, and sleep hygiene",
    "Warning signs when to seek urgent medical care",
    "Accessibility & low-stress posture exercises at my desk"
)

@Composable
fun BibleSectionContent(
    passageResult: LiveBiblePassage?,
    loading: Boolean,
    error: String?,
    selectedVersionId: String,
    nativeLanguageLabel: String,
    onSearchBible: (passage: String, versionId: String) -> Unit,
    onVoiceSearchBible: () -> Unit,
    onSpeakText: (String) -> Unit,
    onStudyInNativeLanguage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var passageQuery by rememberSaveable { mutableStateOf("John 3:16") }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxSize()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = passageQuery,
                onValueChange = { passageQuery = it },
                label = { Text("Book & verse (e.g., Psalm 23, John 3:16)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    onSearchBible(passageQuery, selectedVersionId)
                }),
                modifier = Modifier
                    .weight(1f)
                    .testTag("bible_passage_input")
            )
            IconButton(
                onClick = onVoiceSearchBible,
                modifier = Modifier.testTag("bible_voice_button")
            ) {
                Icon(Icons.Default.Mic, contentDescription = "Speak Bible passage")
            }
            Button(
                onClick = { onSearchBible(passageQuery, selectedVersionId) },
                modifier = Modifier
                    .height(52.dp)
                    .testTag("bible_search_button")
            ) {
                Icon(Icons.Default.Search, contentDescription = "Read passage")
            }
        }

        // Bible Versions Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(LiveExploreClient.bibleVersions, key = { it.id }) { version ->
                FilterChip(
                    selected = selectedVersionId == version.id,
                    onClick = { onSearchBible(passageQuery, version.id) },
                    label = { Text(version.id.uppercase()) },
                    modifier = Modifier.testTag("bible_version_${version.id}")
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(POPULAR_BIBLE_PASSAGES) { ref ->
                AssistChip(
                    onClick = {
                        passageQuery = ref
                        onSearchBible(ref, selectedVersionId)
                    },
                    label = { Text(ref) }
                )
            }
        }

        if (loading) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp))
                Text("Loading Scripture version…", style = MaterialTheme.typography.bodyLarge)
            }
        }

        error?.let { err ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            passageResult?.let { passage ->
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(passage.reference, style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        text = passage.translationName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = {
                                    onSpeakText("${passage.reference}. ${passage.fullText}")
                                }) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Read Bible passage aloud"
                                    )
                                }
                            }

                            if (passage.verses.isNotEmpty()) {
                                passage.verses.forEach { v ->
                                    Text(
                                        text = "${v.verse}. ${v.text}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            } else {
                                Text(passage.fullText, style = MaterialTheme.typography.bodyLarge)
                            }

                            Button(
                                onClick = {
                                    onStudyInNativeLanguage(
                                        "Translate and explain ${passage.reference} (${passage.translationName}): \"${passage.fullText}\" clearly in my language ($nativeLanguageLabel), with practical encouragement."
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Explain & Translate ($nativeLanguageLabel)")
                            }
                        }
                    }
                }
            } ?: item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Choose any Bible translation (WEB, KJV, BBE, OEB-US, Almeida, RCCV, Vulgate) or ask Kairo to translate verses into your native tongue.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HealthCareSectionContent(
    onAskHealthGuide: (String) -> Unit,
    onCreateMedicationReminder: (String, Int) -> Unit,
    onTriggerSos: () -> Unit,
    modifier: Modifier = Modifier
) {
    var question by rememberSaveable { mutableStateOf("") }
    var reminderName by rememberSaveable { mutableStateOf("Hydration & Medication Check") }
    var reminderCreated by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.HealthAndSafety,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Educational Health Care Companion: Kairo helps with wellness habits, first-aid basics, and doctor prep in your native language. For diagnosis or emergencies, contact a clinician or tap SOS.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                label = { Text("Ask a wellness, nutrition, or first-aid question") },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("health_question_input")
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    if (question.isNotBlank()) {
                        onAskHealthGuide(question)
                    }
                },
                enabled = question.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("health_ask_button")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text("Ask Health & Wellness Guide")
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Offline Care & Medication Reminder", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = reminderName,
                        onValueChange = {
                            reminderName = it
                            reminderCreated = false
                        },
                        label = { Text("Care reminder title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (reminderName.isNotBlank()) {
                                    onCreateMedicationReminder(reminderName, 60)
                                    reminderCreated = true
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.AddAlarm, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("In 1 hr")
                        }
                        OutlinedButton(
                            onClick = {
                                if (reminderName.isNotBlank()) {
                                    onCreateMedicationReminder(reminderName, 480)
                                    reminderCreated = true
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.AddAlarm, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("In 8 hrs")
                        }
                    }
                    if (reminderCreated) {
                        Text(
                            text = "Offline reminder scheduled for '$reminderName'.",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }

        item {
            Text("Quick Health Education Topics", style = MaterialTheme.typography.titleMedium)
        }

        items(HEALTH_EDUCATION_TOPICS) { topic ->
            Card(
                onClick = { onAskHealthGuide(topic) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Text(
                    text = topic,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        item {
            OutlinedButton(
                onClick = onTriggerSos,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.size(8.dp))
                Text("Emergency SOS Live Location")
            }
        }
    }
}
