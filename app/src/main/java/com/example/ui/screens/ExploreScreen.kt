package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.ai.DesignAspectOption
import com.example.ai.DesignCategoryOption
import com.example.device.PendingSocialDraft
import com.example.device.SocialDispatchHistoryItem
import com.example.device.SocialEngagementMetrics
import com.example.network.FactVerifyResult
import com.example.network.LiveBiblePassage
import com.example.network.LiveExploreClient
import com.example.network.LiveJobListing
import com.example.network.LiveLearnResult
import com.example.network.LiveNewsItem

enum class ExploreSection(val label: String) {
    SOCIAL("Social & DMs"),
    JOBS("Live Jobs"),
    STUDIO("Design & Web"),
    BIBLE("Bible"),
    HEALTH("Health Care"),
    NEWS("News & Verify"),
    LEARN("Learn Web")
}

private val PREFERENCE_NEWS_TOPICS = listOf(
    "technology",
    "cybersecurity",
    "startup business",
    "health wellness",
    "science",
    "crypto"
)

@Composable
fun ExploreScreen(
    activeSection: ExploreSection,
    onSelectSection: (ExploreSection) -> Unit,
    jobs: List<LiveJobListing>,
    jobsLoading: Boolean,
    jobsError: String?,
    selectedJobCategory: String,
    learnResult: LiveLearnResult?,
    learnLoading: Boolean,
    learnError: String?,
    newsItems: List<LiveNewsItem>,
    newsLoading: Boolean,
    newsError: String?,
    cryptoNewsMode: Boolean,
    verifyResult: FactVerifyResult?,
    verifyLoading: Boolean,
    verifyError: String?,
    preferredNewsTopics: List<String>,
    preferenceNotificationsEnabled: Boolean,
    biblePassage: LiveBiblePassage?,
    bibleLoading: Boolean,
    bibleError: String?,
    selectedBibleVersion: String,
    nativeLanguageLabel: String,
    studioInitialPrompt: String,
    studioInitialMode: StudioMode,
    generatedBitmap: Bitmap?,
    graphicLoading: Boolean,
    graphicError: String?,
    savedDesignMessage: String?,
    generatedWebsiteHtml: String?,
    websiteLoading: Boolean,
    websiteError: String?,
    connectedSocialPlatforms: List<String>,
    pendingSocialDraft: PendingSocialDraft?,
    socialDispatchHistory: List<SocialDispatchHistoryItem>,
    socialAiResult: String?,
    socialAiLoading: Boolean,
    socialDispatchStatus: String?,
    initialJobQuery: String,
    onSearchJobs: (String, String) -> Unit,
    onLearnTopic: (String) -> Unit,
    onFetchNews: (String, Boolean) -> Unit,
    onVerifyClaim: (String) -> Unit,
    onTogglePreferenceTopic: (String) -> Unit,
    onTogglePreferenceNotifications: (Boolean) -> Unit,
    onSendInstantPreferenceDigest: () -> Unit,
    onSearchBible: (String, String) -> Unit,
    onGenerateGraphic: (String, DesignCategoryOption, DesignAspectOption) -> Unit,
    onSaveGraphicToGallery: (Bitmap) -> Unit,
    onGenerateWebsite: (String, String) -> Unit,
    onVoiceCaptureStudio: (StudioMode) -> Unit,
    onToggleSocialPlatform: (String) -> Unit,
    onOpenSocialApp: (String) -> Unit,
    onGenerateSocialDraft: (String, Boolean, String, String) -> Unit,
    onStageSocialConfirmation: (PendingSocialDraft) -> Unit,
    onConfirmSocialDispatch: (PendingSocialDraft) -> Unit,
    onCancelPendingSocial: () -> Unit,
    onRunSocialAnalyticsAudit: (String, SocialEngagementMetrics, String) -> Unit,
    onCreateHealthReminder: (String, Int) -> Unit,
    onTriggerSos: () -> Unit,
    onVoiceCaptureIntoExplore: (ExploreSection) -> Unit,
    onAskKairoAbout: (String) -> Unit,
    onAskHealthGuide: (String) -> Unit,
    onSpeakText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var jobQuery by rememberSaveable { mutableStateOf(initialJobQuery) }
    var learnQuery by rememberSaveable { mutableStateOf("") }
    var newsOrVerifyQuery by rememberSaveable { mutableStateOf("technology") }

    LaunchedEffect(activeSection) {
        when (activeSection) {
            ExploreSection.JOBS -> if (jobs.isEmpty() && !jobsLoading && jobsError == null) {
                onSearchJobs(jobQuery, selectedJobCategory)
            }
            ExploreSection.BIBLE -> if (biblePassage == null && !bibleLoading && bibleError == null) {
                onSearchBible("John 3:16", selectedBibleVersion)
            }
            ExploreSection.NEWS -> if (newsItems.isEmpty() && !newsLoading && newsError == null) {
                val query = preferredNewsTopics.joinToString(" OR ").ifBlank { "technology" }
                onFetchNews(query, false)
            }
            else -> Unit
        }
    }

    val openExternalUrl: (String) -> Unit = { url ->
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Explore, Studio & Care",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = "Worldwide jobs, watermark-free graphics & websites, Bible versions, health care, verified news, and voice learning.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(ExploreSection.entries) { section ->
                val icon = when (section) {
                    ExploreSection.SOCIAL -> Icons.Default.Share
                    ExploreSection.JOBS -> Icons.Default.Work
                    ExploreSection.STUDIO -> Icons.Default.Brush
                    ExploreSection.BIBLE -> Icons.Default.MenuBook
                    ExploreSection.HEALTH -> Icons.Default.HealthAndSafety
                    ExploreSection.NEWS -> Icons.Default.Newspaper
                    ExploreSection.LEARN -> Icons.Default.School
                }
                FilterChip(
                    selected = activeSection == section,
                    onClick = { onSelectSection(section) },
                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(section.label) },
                    modifier = Modifier.testTag("explore_tab_${section.name.lowercase()}")
                )
            }
        }

        when (activeSection) {
            ExploreSection.SOCIAL -> SocialMediaManagerContent(
                connectedPlatforms = connectedSocialPlatforms,
                pendingDraft = pendingSocialDraft,
                dispatchHistory = socialDispatchHistory,
                socialAiResult = socialAiResult,
                socialAiLoading = socialAiLoading,
                dispatchStatusMessage = socialDispatchStatus,
                onToggleConnectedPlatform = onToggleSocialPlatform,
                onOpenPlatformApp = onOpenSocialApp,
                onGenerateSocialDraft = onGenerateSocialDraft,
                onStageForConfirmation = onStageSocialConfirmation,
                onConfirmAndDispatch = onConfirmSocialDispatch,
                onCancelPendingDraft = onCancelPendingSocial,
                onRunAnalyticsAudit = onRunSocialAnalyticsAudit,
                onVoiceCaptureSocial = { onVoiceCaptureIntoExplore(ExploreSection.SOCIAL) },
                modifier = Modifier.weight(1f)
            )

            ExploreSection.STUDIO -> StudioSectionContent(
                initialPrompt = studioInitialPrompt,
                initialMode = studioInitialMode,
                generatedBitmap = generatedBitmap,
                graphicLoading = graphicLoading,
                graphicError = graphicError,
                savedDesignMessage = savedDesignMessage,
                generatedWebsiteHtml = generatedWebsiteHtml,
                websiteLoading = websiteLoading,
                websiteError = websiteError,
                onGenerateGraphic = onGenerateGraphic,
                onSaveGraphicToGallery = onSaveGraphicToGallery,
                onGenerateWebsite = onGenerateWebsite,
                onVoiceCaptureStudio = onVoiceCaptureStudio,
                modifier = Modifier.weight(1f)
            )

            ExploreSection.BIBLE -> BibleSectionContent(
                passageResult = biblePassage,
                loading = bibleLoading,
                error = bibleError,
                selectedVersionId = selectedBibleVersion,
                nativeLanguageLabel = nativeLanguageLabel,
                onSearchBible = onSearchBible,
                onVoiceSearchBible = { onVoiceCaptureIntoExplore(ExploreSection.BIBLE) },
                onSpeakText = onSpeakText,
                onStudyInNativeLanguage = onAskKairoAbout,
                modifier = Modifier.weight(1f)
            )

            ExploreSection.HEALTH -> HealthCareSectionContent(
                onAskHealthGuide = onAskHealthGuide,
                onCreateMedicationReminder = onCreateHealthReminder,
                onTriggerSos = onTriggerSos,
                modifier = Modifier.weight(1f)
            )

            ExploreSection.JOBS -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = jobQuery,
                        onValueChange = { jobQuery = it },
                        label = { Text("Role, skill, or country (e.g., Remote, Cyber)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            onSearchJobs(jobQuery, selectedJobCategory)
                        }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("explore_job_search_input")
                    )
                    IconButton(
                        onClick = { onVoiceCaptureIntoExplore(ExploreSection.JOBS) },
                        modifier = Modifier.testTag("explore_job_voice_button")
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = "Speak job search")
                    }
                    FilledTonalButton(
                        onClick = { onSearchJobs(jobQuery, selectedJobCategory) },
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("explore_job_search_button")
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Search live jobs")
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LiveExploreClient.jobCategories) { cat ->
                        FilterChip(
                            selected = selectedJobCategory == cat,
                            onClick = { onSearchJobs(jobQuery, cat) },
                            label = { Text(cat) }
                        )
                    }
                }

                if (jobsLoading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp))
                        Text("Fetching live global jobs…", style = MaterialTheme.typography.bodyLarge)
                    }
                }

                jobsError?.let { err ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(jobs, key = { it.id }) { job ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${job.source} · ${job.category}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    IconButton(onClick = {
                                        onSpeakText("${job.title} at ${job.company}. Location: ${job.location}.")
                                    }) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Read job aloud")
                                    }
                                }
                                Text(job.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${job.company} · ${job.location} (${job.jobType})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { openExternalUrl(job.url) },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text("Apply")
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            onAskKairoAbout(
                                                "Help me prepare a tailored application pitch and interview checklist for '${job.title}' at '${job.company}' (${job.location})."
                                            )
                                        },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Default.Work, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text("Prep with Kairo")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ExploreSection.LEARN -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = learnQuery,
                        onValueChange = { learnQuery = it },
                        label = { Text("Learn anything (e.g., Quantum Computing, Zero Trust)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            if (learnQuery.isNotBlank()) onLearnTopic(learnQuery)
                        }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("explore_learn_input")
                    )
                    IconButton(
                        onClick = { onVoiceCaptureIntoExplore(ExploreSection.LEARN) },
                        modifier = Modifier.testTag("explore_learn_voice_button")
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = "Speak topic to learn")
                    }
                    Button(
                        onClick = { if (learnQuery.isNotBlank()) onLearnTopic(learnQuery) },
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("explore_learn_button")
                    ) {
                        Icon(Icons.Default.School, contentDescription = "Learn topic")
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val quickTopics = listOf("Ethical hacking", "Artificial intelligence", "Blockchain", "Digital marketing", "Accessibility")
                    items(quickTopics) { topic ->
                        AssistChip(
                            onClick = {
                                learnQuery = topic
                                onLearnTopic(topic)
                            },
                            label = { Text(topic) }
                        )
                    }
                }

                if (learnLoading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp))
                        Text("Fetching live web encyclopedia summary…", style = MaterialTheme.typography.bodyLarge)
                    }
                }

                learnError?.let { err ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    learnResult?.let { res ->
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
                                            Text(res.title, style = MaterialTheme.typography.titleLarge)
                                            if (res.description.isNotBlank()) {
                                                Text(
                                                    res.description,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        IconButton(onClick = { onSpeakText("${res.title}. ${res.extract}") }) {
                                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Read summary aloud")
                                        }
                                    }

                                    Text(res.extract, style = MaterialTheme.typography.bodyLarge)

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                onAskKairoAbout(
                                                    "Teach me '${res.title}' step by step in $nativeLanguageLabel and quiz me on 2 questions."
                                                )
                                            },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(6.dp))
                                            Text("Ask Kairo Deeper")
                                        }
                                        OutlinedButton(
                                            onClick = { openExternalUrl(res.sourceUrl) },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(6.dp))
                                            Text("Source")
                                        }
                                    }
                                }
                            }
                        }
                    } ?: item {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Learn Anything by Voice or Text", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Tap a topic chip above, speak into the mic, or say 'Learn about...' in the Assistant to hear live web summaries.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            ExploreSection.NEWS -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = newsOrVerifyQuery,
                        onValueChange = { newsOrVerifyQuery = it },
                        label = { Text("News topic OR claim/fact to verify") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            onFetchNews(newsOrVerifyQuery, false)
                        }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("explore_news_input")
                    )
                    IconButton(
                        onClick = { onVoiceCaptureIntoExplore(ExploreSection.NEWS) },
                        modifier = Modifier.testTag("explore_news_voice_button")
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = "Speak news topic or claim")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(
                        onClick = { onFetchNews(newsOrVerifyQuery, false) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("explore_news_search_button")
                    ) {
                        Icon(Icons.Default.Newspaper, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Latest News")
                    }
                    Button(
                        onClick = {
                            if (newsOrVerifyQuery.isNotBlank()) {
                                onVerifyClaim(newsOrVerifyQuery)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("explore_verify_claim_button")
                    ) {
                        Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Verify Info")
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = !cryptoNewsMode && newsOrVerifyQuery == "For You",
                            onClick = {
                                newsOrVerifyQuery = "For You"
                                val q = preferredNewsTopics.joinToString(" OR ").ifBlank { "technology" }
                                onFetchNews(q, false)
                            },
                            label = { Text("For You (My Prefs)") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = cryptoNewsMode,
                            onClick = { onFetchNews("crypto", true) },
                            label = { Text("Crypto (Read-Only)") },
                            modifier = Modifier.testTag("crypto_news_chip")
                        )
                    }
                    items(PREFERENCE_NEWS_TOPICS) { topic ->
                        val isPref = preferredNewsTopics.contains(topic)
                        FilterChip(
                            selected = isPref,
                            onClick = { onTogglePreferenceTopic(topic) },
                            label = { Text("★ $topic") }
                        )
                    }
                }

                // Tailored Notification Preferences Bar
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Notify Me on Preferred Topics", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "Prefs: ${preferredNewsTopics.joinToString(", ")}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = preferenceNotificationsEnabled,
                                onCheckedChange = onTogglePreferenceNotifications,
                                modifier = Modifier.testTag("preference_notifications_switch")
                            )
                        }
                        OutlinedButton(
                            onClick = onSendInstantPreferenceDigest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("send_preference_alert_now_button")
                        ) {
                            Text("Send Tailored News Notification Now")
                        }
                    }
                }

                if (newsLoading || verifyLoading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 6.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp))
                        Text(
                            if (verifyLoading) "Cross-checking live reference & news sources…" else "Fetching latest headlines…",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }

                verifyError?.let { err ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Text(err, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
                    }
                }

                newsError?.let { err ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Text(err, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    verifyResult?.let { verified ->
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.FactCheck,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "Verification Sources for \"${verified.query}\"",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    verified.referenceSummary?.let { ref ->
                                        Text(
                                            text = "${ref.title}: ${ref.extract}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    verified.sources.forEach { src ->
                                        Text(
                                            text = "• [${src.sourceName}] ${src.title}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            val sourceCtx = verified.sources.take(4)
                                                .joinToString("\n") { "- ${it.sourceName}: ${it.title} (${it.snippet})" }
                                            onAskKairoAbout(
                                                "Fact-check and verify this claim accurately in $nativeLanguageLabel using these live web sources, and cite what is confirmed vs uncertain:\nClaim: \"${verified.query}\"\nSources:\n$sourceCtx"
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Text("Run Full AI Verification Report")
                                    }
                                }
                            }
                        }
                    }

                    items(newsItems, key = { it.id }) { story ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${story.source} · ${story.publishedAt}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    IconButton(onClick = { onSpeakText(story.title) }) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Read headline aloud")
                                    }
                                }
                                Text(story.title, style = MaterialTheme.typography.titleMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { openExternalUrl(story.url) },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text("Read")
                                    }
                                    FilledTonalButton(
                                        onClick = { onVerifyClaim(story.title) },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Verify")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
