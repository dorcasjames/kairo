package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ShareLocation
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun TermsConsentScreen(
    onAgreeAndContinue: () -> Unit,
    onDeclineAndLeave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gradientBg = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.background
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(gradientBg)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.widthIn(max = 620.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.kairo_brand_logo),
                        contentDescription = "Kairo Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(22.dp))
                    )
                    Text(
                        text = stringResource(R.string.terms_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Before starting Kairo, review our Terms & Conditions and the exact device permissions used when you invoke each feature.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Terms & Conditions Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.widthIn(max = 620.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Terms & Conditions Summary", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "• Accessibility & Global Language: Kairo acts as a voice & visual assistant across global and native languages, working offline for tasks, reminders, hardware, games, and memory.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Zero Financial Records: Kairo permanently excludes bank accounts, cards, PINs, tax IDs, and private financial ledgers.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Ethical & Respectful Use: Cybersecurity guidance is strictly legal/defensive; health care guidance is educational only (not clinical diagnosis); respectful non-derogatory speech is enforced.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Watermark-Free Creation & Account Control: Graphics and websites you build have zero watermarks. You may link devices under one Google account or permanently delete your account & data anytime.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Transparent Permissions Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.widthIn(max = 620.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Permissions Kairo Uses (Requested Only When Needed)", style = MaterialTheme.typography.titleMedium)

                        PermissionExplainRow(
                            icon = Icons.Default.Mic,
                            title = "Microphone (RECORD_AUDIO)",
                            detail = "Voice commands, owner passphrase unlock, and natural spoken answers in your native language."
                        )
                        PermissionExplainRow(
                            icon = Icons.Default.CameraAlt,
                            title = "Camera (CAMERA)",
                            detail = "Vision Eye hazard & scene description for blind/low-vision users, label reading, and saving pictures."
                        )
                        PermissionExplainRow(
                            icon = Icons.Default.ShareLocation,
                            title = "Location (ACCESS_FINE_LOCATION)",
                            detail = "One-tap or voice Emergency SOS sharing of your live GPS coordinates with chosen emergency contacts."
                        )
                        PermissionExplainRow(
                            icon = Icons.Default.NotificationsActive,
                            title = "Notifications & Background Readiness",
                            detail = "Scheduled reminders, personalized news preference alerts, and optional quick-launch bar while screen is off."
                        )
                        PermissionExplainRow(
                            icon = Icons.Default.PowerSettingsNew,
                            title = "Device Startup Readiness (RECEIVE_BOOT_COMPLETED)",
                            detail = "Posts a lightweight Speak / Vision Eye shortcut immediately when your device powers on, even offline."
                        )
                        PermissionExplainRow(
                            icon = Icons.Default.Public,
                            title = "Internet & Storage-Light Media (INTERNET)",
                            detail = "Cloud Gemini AI, fact verification, live jobs, Bible versions, news, creative studio, and multi-device sync."
                        )
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.widthIn(max = 620.dp)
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
                            text = "Battery Saver is enabled by default to minimize background power consumption.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 620.dp)
                        .padding(top = 4.dp, bottom = 12.dp)
                ) {
                    Button(
                        onClick = onAgreeAndContinue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("terms_agree_button")
                    ) {
                        Text(stringResource(R.string.terms_agree))
                    }
                    OutlinedButton(
                        onClick = onDeclineAndLeave,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("terms_decline_button")
                    ) {
                        Text(stringResource(R.string.terms_decline))
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionExplainRow(
    icon: ImageVector,
    title: String,
    detail: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(22.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.labelLarge)
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
