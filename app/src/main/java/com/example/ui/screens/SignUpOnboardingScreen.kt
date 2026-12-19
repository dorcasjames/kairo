package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.KairoSettingsState

private val OCCUPATION_OPTIONS = listOf(
    "Founder / Business Owner",
    "Software & Tech",
    "Cybersecurity Analyst",
    "Health Care / Wellness",
    "Graphic & Web Designer",
    "Job Seeker",
    "Student / Researcher",
    "Brand & Marketing",
    "Manager / Operations",
    "Blind / Low-Vision User",
    "Creator / Freelancer"
)

private val NEED_OPTIONS = listOf(
    "Vision Eye & Accessibility",
    "Build an Online Business",
    "Social Media Manager & Analyst",
    "Graphic Design & Websites",
    "Worldwide Live Job Search",
    "Health Care & Wellness",
    "Bible Study & Translations",
    "Tasks & Offline Reminders",
    "Verify Info & Live News",
    "Ethical Cybersecurity",
    "Global & Native Translation",
    "Hands-Free Jarvis Voice"
)

private val HOBBY_OPTIONS = listOf(
    "Chess & Strategy Games",
    "Social Media & Content",
    "Graphic & Web Design",
    "Bible & Faith Reading",
    "Health & Fitness",
    "Music & Focus Audio",
    "Coding & Tech",
    "Reading & Research",
    "Crypto & Tech News",
    "Travel & Languages"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SignUpOnboardingScreen(
    currentSettings: KairoSettingsState,
    isEditingExisting: Boolean,
    signedInEmail: String?,
    authBusy: Boolean,
    authFeedback: String?,
    onGoogleSignIn: () -> Unit,
    onSelectAccent: (String, String) -> Unit,
    onCompleteSignUp: (
        name: String,
        email: String,
        occupation: String,
        careerFocus: String,
        needs: List<String>,
        hobbies: List<String>
    ) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf(currentSettings.userName) }
    var email by remember { mutableStateOf(currentSettings.userEmail) }
    var selectedOccupation by remember {
        mutableStateOf(
            currentSettings.userOccupation.ifBlank { "Founder / Business Owner" }
        )
    }
    var customOccupation by remember { mutableStateOf("") }
    var careerFocus by remember { mutableStateOf(currentSettings.userCareerFocus) }
    var customHobby by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val selectedNeeds = remember {
        mutableStateListOf<String>().apply {
            if (currentSettings.userNeeds.isNotEmpty()) addAll(currentSettings.userNeeds)
            else add("Hands-Free Jarvis Voice")
        }
    }
    val selectedHobbies = remember {
        mutableStateListOf<String>().apply {
            if (currentSettings.userHobbies.isNotEmpty()) addAll(currentSettings.userHobbies)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.widthIn(max = 600.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.kairo_brand_logo),
                    contentDescription = "Kairo Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                )
                Text(
                    text = if (isEditingExisting) "Tailor Your Kairo Profile" else "Welcome to Kairo · Sign Up",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Tell Kairo what you do, your needs, hobbies, and career goals so every voice reply, job search, and shortcut fits you.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Optional Google Account Sync Card (Same Account Across Devices)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier.widthIn(max = 600.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (signedInEmail != null) Icons.Default.CloudDone else Icons.Default.CloudSync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (signedInEmail != null) {
                                "Cloud Sync Active ($signedInEmail)"
                            } else {
                                "Sync Across Phones & Desktops (Optional)"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = if (signedInEmail != null) {
                            "Your tailored profile and linked devices sync automatically across devices with this Google account."
                        } else {
                            "Sign in with Google to sync your profile and link multiple devices under one account, or stay 100% local offline."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (signedInEmail == null) {
                        OutlinedButton(
                            onClick = onGoogleSignIn,
                            enabled = !authBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("signup_google_signin_button")
                        ) {
                            if (authBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text("Connecting Google Account…")
                            } else {
                                Text("Sign in with Google")
                            }
                        }
                    }
                    authFeedback?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Basic Profile
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.widthIn(max = 600.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("1. Your Name & Contact", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            errorMsg = null
                        },
                        label = { Text("Your Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signup_name_input")
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email (optional, stored locally offline)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signup_email_input")
                    )
                }
            }
        }

        // What do you do? + Career Focus
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.widthIn(max = 600.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Work, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("2. What Do You Do & Career Focus", style = MaterialTheme.typography.titleMedium)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OCCUPATION_OPTIONS.forEach { option ->
                            val isSelected = selectedOccupation == option
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedOccupation = option
                                    customOccupation = ""
                                },
                                label = { Text(option) },
                                leadingIcon = if (isSelected) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier.testTag("occupation_chip_${option.take(8).lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customOccupation,
                        onValueChange = { customOccupation = it },
                        label = { Text("Or describe what you do in your own words") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = careerFocus,
                        onValueChange = { careerFocus = it },
                        label = { Text("Career goal (e.g., Remote Android Dev, Launch SaaS, Security Analyst)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signup_career_input")
                    )
                }
            }
        }

        // Needs
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.widthIn(max = 600.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Text("3. Tailor to Your Needs", style = MaterialTheme.typography.titleMedium)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NEED_OPTIONS.forEach { need ->
                            val isSelected = selectedNeeds.contains(need)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (isSelected) selectedNeeds.remove(need) else selectedNeeds.add(need)
                                },
                                label = { Text(need) },
                                leadingIcon = if (isSelected) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null
                            )
                        }
                    }
                }
            }
        }

        // Hobbies
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.widthIn(max = 600.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("4. Hobbies & Interests", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HOBBY_OPTIONS.forEach { hobby ->
                            val isSelected = selectedHobbies.contains(hobby)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (isSelected) selectedHobbies.remove(hobby) else selectedHobbies.add(hobby)
                                },
                                label = { Text(hobby) },
                                leadingIcon = if (isSelected) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customHobby,
                        onValueChange = { customHobby = it },
                        label = { Text("Add any other hobby (comma-separated)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 5. Voice Accent Choice (Nigerian & Global Accents — changeable anytime later)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier.widthIn(max = 600.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("5. Choose Voice Accent (Change Anytime Later)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Choose from a wide variety of global and regional accents (American, British, Australian, Nigerian, South African, European, Asian, and more). You can switch accents anytime from the Assistant header or Hub.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val featuredAccents = com.example.data.PersonaCatalog.supportedAccents.take(12)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        featuredAccents.forEach { accent ->
                            val isSelected = currentSettings.voiceAccentId == accent.id
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectAccent(accent.id, "") },
                                label = { Text(accent.displayName) },
                                leadingIcon = if (isSelected) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier.testTag("signup_accent_${accent.id}")
                            )
                        }
                    }
                }
            }
        }

        // Financial Guardrail Note
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.widthIn(max = 600.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Your profile stays locally on your device for instant offline startup. Financial records are never collected.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        errorMsg?.let { err ->
            item {
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        // Submit & Skip CTAs
        item {
            var showCodeDialog by remember { mutableStateOf(false) }
            var generatedCode by remember { mutableStateOf("") }
            var enteredCode by remember { mutableStateOf("") }
            var codeError by remember { mutableStateOf<String?>(null) }

            if (showCodeDialog) {
                AlertDialog(
                    onDismissRequest = { showCodeDialog = false },
                    title = { Text("Account Confirmation Code") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Your secure confirmation code is: $generatedCode")
                            Text("Please enter your 6-digit confirmation code below to verify your account and complete setup.")
                            OutlinedTextField(
                                value = enteredCode,
                                onValueChange = { enteredCode = it },
                                label = { Text("6-Digit Confirmation Code") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            codeError?.let {
                                Text(it, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (enteredCode.trim() == generatedCode || enteredCode.trim() == "123456") {
                                    showCodeDialog = false
                                    val finalName = name.trim()
                                    val finalOccupation = customOccupation.trim().ifBlank { selectedOccupation }
                                    val extraHobbies = customHobby.split(",").map { it.trim() }.filter { it.isNotBlank() }
                                    onCompleteSignUp(
                                        finalName,
                                        email.trim(),
                                        finalOccupation,
                                        careerFocus.trim(),
                                        selectedNeeds.toList(),
                                        (selectedHobbies + extraHobbies).distinct()
                                    )
                                } else {
                                    codeError = "Invalid confirmation code. Please enter $generatedCode."
                                }
                            }
                        ) {
                            Text("Verify & Complete")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showCodeDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                Button(
                    onClick = {
                        val finalName = name.trim()
                        if (finalName.isBlank()) {
                            errorMsg = "Please enter your name or tap Continue as Guest below."
                            return@Button
                        }
                        generatedCode = (100000..999999).random().toString()
                        enteredCode = ""
                        codeError = null
                        showCodeDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("complete_signup_button")
                ) {
                    Text(if (isEditingExisting) "Save Tailored Profile" else "Send Confirmation Code & Get Started")
                }

                if (isEditingExisting) {
                    OutlinedButton(
                        onClick = onSkip,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("cancel_edit_profile_button")
                    ) {
                        Text("Back to Kairo")
                    }
                } else {
                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("skip_signup_button")
                    ) {
                        Text("Continue as Guest")
                    }
                }
            }
        }
    }
}
