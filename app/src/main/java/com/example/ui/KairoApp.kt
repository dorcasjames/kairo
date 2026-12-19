package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.ShareLocation
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.PersonaCatalog
import com.example.data.findActivity
import com.example.device.SystemPanel
import com.example.games.GamesArenaScreen
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.SignUpOnboardingScreen
import com.example.ui.screens.TermsConsentScreen
import com.example.ui.screens.VisionEyeScreen
import com.example.ui.screens.VoiceAndAccentDialog

@Composable
fun KairoApp(viewModel: KairoViewModel) {
    val context = LocalContext.current
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedGame by viewModel.selectedGame.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val emergencyContacts by viewModel.emergencyContacts.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val personas by viewModel.personas.collectAsStateWithLifecycle()
    val aiUiState by viewModel.aiUiState.collectAsStateWithLifecycle()
    val voiceStatus by viewModel.voiceStatus.collectAsStateWithLifecycle()
    val batteryStatus by viewModel.batteryStatus.collectAsStateWithLifecycle()
    val batteryOptimizationIgnored by viewModel.batteryOptimizationIgnored.collectAsStateWithLifecycle()
    val activeTimer by viewModel.activeTimer.collectAsStateWithLifecycle()
    val visionResult by viewModel.visionPreviewResult.collectAsStateWithLifecycle()
    val sosLocationRequested by viewModel.sosLocationRequested.collectAsStateWithLifecycle()
    val isEditingProfile by viewModel.isEditingProfile.collectAsStateWithLifecycle()
    val showVoiceAccentDialog by viewModel.showVoiceAccentDialog.collectAsStateWithLifecycle()
    val isKairoLocked by viewModel.isKairoLocked.collectAsStateWithLifecycle()
    val voiceUnlockFeedback by viewModel.voiceUnlockFeedback.collectAsStateWithLifecycle()

    // Cloud Account & Multi-Device Sync
    val signedInEmail by viewModel.signedInEmail.collectAsStateWithLifecycle()
    val authBusy by viewModel.authBusy.collectAsStateWithLifecycle()
    val authFeedback by viewModel.authFeedback.collectAsStateWithLifecycle()
    val linkedDevicesState by viewModel.linkedDevicesState.collectAsStateWithLifecycle()
    val accountActionBusy by viewModel.accountActionBusy.collectAsStateWithLifecycle()
    val accountActionFeedback by viewModel.accountActionFeedback.collectAsStateWithLifecycle()

    // Explore & Studio & Bible & Verify & Social
    val exploreSection by viewModel.exploreSection.collectAsStateWithLifecycle()
    val jobs by viewModel.jobs.collectAsStateWithLifecycle()
    val jobsLoading by viewModel.jobsLoading.collectAsStateWithLifecycle()
    val jobsError by viewModel.jobsError.collectAsStateWithLifecycle()
    val selectedJobCategory by viewModel.selectedJobCategory.collectAsStateWithLifecycle()
    val learnResult by viewModel.learnResult.collectAsStateWithLifecycle()
    val learnLoading by viewModel.learnLoading.collectAsStateWithLifecycle()
    val learnError by viewModel.learnError.collectAsStateWithLifecycle()
    val newsItems by viewModel.newsItems.collectAsStateWithLifecycle()
    val newsLoading by viewModel.newsLoading.collectAsStateWithLifecycle()
    val newsError by viewModel.newsError.collectAsStateWithLifecycle()
    val cryptoNewsMode by viewModel.cryptoNewsMode.collectAsStateWithLifecycle()
    val verifyResult by viewModel.verifyResult.collectAsStateWithLifecycle()
    val verifyLoading by viewModel.verifyLoading.collectAsStateWithLifecycle()
    val verifyError by viewModel.verifyError.collectAsStateWithLifecycle()
    val biblePassage by viewModel.biblePassage.collectAsStateWithLifecycle()
    val bibleLoading by viewModel.bibleLoading.collectAsStateWithLifecycle()
    val bibleError by viewModel.bibleError.collectAsStateWithLifecycle()
    val selectedBibleVersion by viewModel.selectedBibleVersion.collectAsStateWithLifecycle()

    val studioInitialPrompt by viewModel.studioInitialPrompt.collectAsStateWithLifecycle()
    val studioInitialMode by viewModel.studioInitialMode.collectAsStateWithLifecycle()
    val generatedBitmap by viewModel.generatedBitmap.collectAsStateWithLifecycle()
    val graphicLoading by viewModel.graphicLoading.collectAsStateWithLifecycle()
    val graphicError by viewModel.graphicError.collectAsStateWithLifecycle()
    val savedDesignMessage by viewModel.savedDesignMessage.collectAsStateWithLifecycle()
    val generatedWebsiteHtml by viewModel.generatedWebsiteHtml.collectAsStateWithLifecycle()
    val websiteLoading by viewModel.websiteLoading.collectAsStateWithLifecycle()
    val websiteError by viewModel.websiteError.collectAsStateWithLifecycle()

    val pendingSocialDraft by viewModel.pendingSocialDraft.collectAsStateWithLifecycle()
    val socialDispatchHistory by viewModel.socialDispatchHistory.collectAsStateWithLifecycle()
    val socialAiResult by viewModel.socialAiResult.collectAsStateWithLifecycle()
    val socialAiLoading by viewModel.socialAiLoading.collectAsStateWithLifecycle()
    val socialDispatchStatus by viewModel.socialDispatchStatus.collectAsStateWithLifecycle()

    val isTorchOn by viewModel.deviceManager.isTorchOn.collectAsStateWithLifecycle()
    val hasFlashlight by viewModel.deviceManager.hasFlashlight.collectAsStateWithLifecycle()
    val volumeStatus by viewModel.deviceManager.volumeStatus.collectAsStateWithLifecycle()
    val isOnline by viewModel.deviceManager.isOnline.collectAsStateWithLifecycle()

    val playbackState by viewModel.mediaManager.playbackState.collectAsStateWithLifecycle()
    val storageInfo by viewModel.mediaManager.storageInfo.collectAsStateWithLifecycle()

    val isListening by viewModel.voiceIo.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceIo.isSpeaking.collectAsStateWithLifecycle()
    val voiceAmplitude by viewModel.voiceIo.voiceAmplitude.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.voiceIo.partialTranscript.collectAsStateWithLifecycle()
    val speechError by viewModel.voiceIo.speechError.collectAsStateWithLifecycle()
    val availableTtsVoices by viewModel.voiceIo.availableVoices.collectAsStateWithLifecycle()
    val activeVoiceStatus by viewModel.voiceIo.activeVoiceStatus.collectAsStateWithLifecycle()

    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                viewModel.startVoiceCapture()
            }
        }
    )

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                pendingNotificationAction?.invoke()
            }
            pendingNotificationAction = null
        }
    )

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { perms ->
            val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            if (granted) {
                viewModel.triggerEmergencySos()
            }
        }
    )

    LaunchedEffect(sosLocationRequested) {
        if (sosLocationRequested) {
            viewModel.consumeSosLocationRequest()
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val ensureNotificationPermissionThen: (() -> Unit) -> Unit = { action ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                action()
            } else {
                pendingNotificationAction = action
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            action()
        }
    }

    val toggleListening: () -> Unit = {
        if (isListening) {
            viewModel.stopVoiceCapture()
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                viewModel.startVoiceCapture()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val toggleBackgroundServiceWithPermission: (Boolean) -> Unit = { enable ->
        if (enable) {
            ensureNotificationPermissionThen { viewModel.setBackgroundServiceEnabled(true) }
        } else {
            viewModel.setBackgroundServiceEnabled(false)
        }
    }

    val togglePreferenceNotificationsWithPermission: (Boolean) -> Unit = { enable ->
        if (enable) {
            ensureNotificationPermissionThen { viewModel.setPreferenceNotificationsEnabled(true) }
        } else {
            viewModel.setPreferenceNotificationsEnabled(false)
        }
    }

    val triggerSosWithPermission: () -> Unit = {
        val hasLoc = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        if (hasLoc) {
            viewModel.triggerEmergencySos()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val activePersona = personas.firstOrNull { it.id == settings.activePersonaId }
        ?: PersonaCatalog.builtInPersonas.first()
    val activeLanguage = PersonaCatalog.findLanguage(
        settings.languageCode,
        settings.customLanguageName
    )
    val activeAccent = PersonaCatalog.findAccent(
        settings.voiceAccentId,
        settings.customAccentName
    )

    // Voice & Accent Dialog (available from Assistant, Hub, or Profile)
    if (showVoiceAccentDialog) {
        VoiceAndAccentDialog(
            settings = settings,
            availableTtsVoices = availableTtsVoices,
            activeVoiceStatus = activeVoiceStatus,
            onSelectLanguage = viewModel::selectLanguage,
            onSelectAccent = viewModel::selectAccent,
            onSelectTtsVoice = viewModel::selectTtsVoice,
            onUpdateVoiceTuning = viewModel::updateVoiceTuning,
            onTestVoice = viewModel::testVoiceSample,
            onOpenSystemTtsSettings = { viewModel.openSystemPanel(SystemPanel.TTS_SETTINGS) },
            onDismiss = viewModel::closeVoiceAccentDialog
        )
    }

    // 1. Mandatory Terms & Permissions Disclosure Gate
    if (!settings.hasAcceptedTerms) {
        Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
            TermsConsentScreen(
                onAgreeAndContinue = viewModel::acceptTerms,
                onDeclineAndLeave = { context.findActivity()?.finishAffinity() },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
        }
        return
    }

    // 2. Owner Voice Lock Screen Gate
    if (isKairoLocked) {
        Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
            OwnerVoiceLockScreen(
                userName = settings.userName,
                isListening = isListening,
                feedback = voiceUnlockFeedback,
                onSpeakUnlock = {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        viewModel.startVoiceUnlockListening()
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onSubmitPassphrase = viewModel::attemptVoiceUnlock,
                onEmergencySos = triggerSosWithPermission,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
        }
        return
    }

    // 3. Sign-Up & Tailoring Onboarding Page (initial start or when editing profile)
    if (!settings.hasCompletedSignUp || isEditingProfile) {
        BackHandler(enabled = isEditingProfile) {
            viewModel.closeEditProfileSignUp()
        }
        Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
            SignUpOnboardingScreen(
                currentSettings = settings,
                isEditingExisting = isEditingProfile,
                signedInEmail = signedInEmail,
                authBusy = authBusy,
                authFeedback = authFeedback,
                onGoogleSignIn = { viewModel.signInWithGoogle(context) },
                onSelectAccent = viewModel::selectAccent,
                onCompleteSignUp = viewModel::completeSignUp,
                onSkip = viewModel::skipSignUp,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
            )
        }
        return
    }

    BackHandler(enabled = selectedTab != KairoTab.ASSISTANT) {
        viewModel.selectTab(KairoTab.ASSISTANT)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 600.dp
        val isDesktopPane = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        KairoTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = stringResource(tabLabelRes(tab))
                                    )
                                },
                                label = { Text(stringResource(tabLabelRes(tab))) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Image(
                            painter = painterResource(id = R.drawable.kairo_brand_logo),
                            contentDescription = "Kairo Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        KairoTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = stringResource(tabLabelRes(tab))
                                    )
                                },
                                label = { Text(stringResource(tabLabelRes(tab))) },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)

                    when (selectedTab) {
                        KairoTab.ASSISTANT -> AssistantScreen(
                            assistantName = settings.assistantName,
                            customGreeting = settings.customGreeting,
                            voiceStatus = voiceStatus,
                            messages = messages,
                            aiUiState = aiUiState,
                            activePersona = activePersona,
                            activeLanguage = activeLanguage,
                            activeAccent = activeAccent,
                            isOnline = isOnline,
                            offlineOnlyMode = settings.offlineOnlyMode,
                            isListening = isListening,
                            isSpeaking = isSpeaking,
                            voiceAmplitude = voiceAmplitude,
                            partialTranscript = partialTranscript,
                            speechError = speechError,
                            voiceReplyEnabled = settings.voiceReplyEnabled,
                            continuousConversation = settings.continuousConversation,
                            activeTimer = activeTimer,
                            pendingSocialDraft = pendingSocialDraft,
                            onToggleListening = toggleListening,
                            onSendPrompt = viewModel::submitPrompt,
                            onToggleVoiceReply = viewModel::toggleVoiceReply,
                            onToggleContinuousConversation = {
                                viewModel.setContinuousConversation(!settings.continuousConversation)
                            },
                            onStopSpeaking = viewModel::stopSpeaking,
                            onSpeakMessage = viewModel::speakMessage,
                            onTriggerSos = triggerSosWithPermission,
                            onOpenVisionTab = { viewModel.selectTab(KairoTab.VISION) },
                            onOpenGamesTab = { viewModel.selectTab(KairoTab.GAMES) },
                            onOpenPersonasTab = { viewModel.selectTab(KairoTab.HUB) },
                            onOpenVoiceAccentPicker = viewModel::openVoiceAccentDialog,
                            onConfirmPendingSocial = { draft ->
                                viewModel.confirmAndDispatchSocialDraft(context, draft)
                            },
                            onCancelPendingSocial = viewModel::cancelPendingSocialDraft,
                            onCancelTimer = viewModel::cancelTimer,
                            onClearHistory = viewModel::clearHistory,
                            onDismissSpeechError = viewModel.voiceIo::clearSpeechError,
                            modifier = contentModifier
                        )

                        KairoTab.VISION -> VisionEyeScreen(
                            aiUiState = aiUiState,
                            visionResult = visionResult,
                            isTorchOn = isTorchOn,
                            hasFlashlight = hasFlashlight,
                            onToggleTorch = { viewModel.setFlashlight(null) },
                            onAnalyzeBitmap = viewModel::analyzeVisionBitmap,
                            onPictureSaved = viewModel::onPictureSaved,
                            onDecodeUri = viewModel::decodeUriToBitmap,
                            onSpeakText = viewModel::speakMessage,
                            modifier = contentModifier
                        )

                        KairoTab.EXPLORE -> ExploreScreen(
                            activeSection = exploreSection,
                            onSelectSection = viewModel::selectExploreSection,
                            jobs = jobs,
                            jobsLoading = jobsLoading,
                            jobsError = jobsError,
                            selectedJobCategory = selectedJobCategory,
                            learnResult = learnResult,
                            learnLoading = learnLoading,
                            learnError = learnError,
                            newsItems = newsItems,
                            newsLoading = newsLoading,
                            newsError = newsError,
                            cryptoNewsMode = cryptoNewsMode,
                            verifyResult = verifyResult,
                            verifyLoading = verifyLoading,
                            verifyError = verifyError,
                            preferredNewsTopics = settings.preferredNewsTopics,
                            preferenceNotificationsEnabled = settings.preferenceNotificationsEnabled,
                            biblePassage = biblePassage,
                            bibleLoading = bibleLoading,
                            bibleError = bibleError,
                            selectedBibleVersion = selectedBibleVersion,
                            nativeLanguageLabel = activeLanguage.displayName,
                            studioInitialPrompt = studioInitialPrompt,
                            studioInitialMode = studioInitialMode,
                            generatedBitmap = generatedBitmap,
                            graphicLoading = graphicLoading,
                            graphicError = graphicError,
                            savedDesignMessage = savedDesignMessage,
                            generatedWebsiteHtml = generatedWebsiteHtml,
                            websiteLoading = websiteLoading,
                            websiteError = websiteError,
                            connectedSocialPlatforms = settings.connectedSocialPlatforms,
                            pendingSocialDraft = pendingSocialDraft,
                            socialDispatchHistory = socialDispatchHistory,
                            socialAiResult = socialAiResult,
                            socialAiLoading = socialAiLoading,
                            socialDispatchStatus = socialDispatchStatus,
                            initialJobQuery = settings.userCareerFocus.ifBlank { settings.userOccupation },
                            onSearchJobs = viewModel::searchJobs,
                            onLearnTopic = { viewModel.learnTopic(it, speakAfterFetch = false) },
                            onFetchNews = { topic, crypto -> viewModel.fetchNews(topic, crypto, speakAfterFetch = false) },
                            onVerifyClaim = { viewModel.verifyClaim(it, speakAfterFetch = false) },
                            onTogglePreferenceTopic = viewModel::togglePreferenceTopic,
                            onTogglePreferenceNotifications = togglePreferenceNotificationsWithPermission,
                            onSendInstantPreferenceDigest = {
                                ensureNotificationPermissionThen { viewModel.sendPreferenceNotificationDigestNow() }
                            },
                            onSearchBible = { passage, versionId -> viewModel.searchBible(passage, versionId, speakAfterFetch = false) },
                            onGenerateGraphic = viewModel::generateGraphic,
                            onSaveGraphicToGallery = viewModel::saveGraphicToGallery,
                            onGenerateWebsite = viewModel::generateWebsite,
                            onVoiceCaptureStudio = { mode ->
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    viewModel.startStudioVoiceCapture(mode)
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            onToggleSocialPlatform = viewModel::toggleConnectedSocialPlatform,
                            onOpenSocialApp = viewModel::openSocialPlatformApp,
                            onGenerateSocialDraft = viewModel::generateSocialDraft,
                            onStageSocialConfirmation = viewModel::stageSocialDraftForConfirmation,
                            onConfirmSocialDispatch = { draft ->
                                viewModel.confirmAndDispatchSocialDraft(context, draft)
                            },
                            onCancelPendingSocial = viewModel::cancelPendingSocialDraft,
                            onRunSocialAnalyticsAudit = viewModel::runSocialAnalyticsAudit,
                            onCreateHealthReminder = { title, mins ->
                                viewModel.createTaskReminder(title, "Health & Wellness Care Reminder", mins)
                            },
                            onTriggerSos = triggerSosWithPermission,
                            onVoiceCaptureIntoExplore = { section ->
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    viewModel.startExploreVoiceSearch(section)
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            onAskKairoAbout = viewModel::askKairoFromExplore,
                            onAskHealthGuide = viewModel::askHealthGuide,
                            onSpeakText = viewModel::speakMessage,
                            modifier = contentModifier
                        )

                        KairoTab.GAMES -> GamesArenaScreen(
                            initialGame = selectedGame,
                            onSpeakAnnouncement = { text ->
                                if (settings.voiceReplyEnabled) {
                                    viewModel.speakMessage(text)
                                }
                            },
                            modifier = contentModifier
                        )

                        KairoTab.HUB -> HubScreen(
                            isTorchOn = isTorchOn,
                            hasFlashlight = hasFlashlight,
                            volumeStatus = volumeStatus,
                            batteryStatus = batteryStatus,
                            settings = settings,
                            playbackState = playbackState,
                            storageInfo = storageInfo,
                            notes = notes,
                            memories = memories,
                            emergencyContacts = emergencyContacts,
                            tasks = tasks,
                            alarms = alarms,
                            auditLogs = auditLogs,
                            batteryOptimizationIgnored = batteryOptimizationIgnored,
                            personas = personas,
                            signedInEmail = signedInEmail,
                            authBusy = authBusy,
                            authFeedback = authFeedback,
                            linkedDevicesState = linkedDevicesState,
                            accountActionBusy = accountActionBusy,
                            accountActionFeedback = accountActionFeedback,
                            onToggleTorch = { viewModel.setFlashlight(it) },
                            onVolumeChange = viewModel::setVolumePercent,
                            onOpenPanel = viewModel::openSystemPanel,
                            onToggleOfflineOnly = viewModel::setOfflineOnlyMode,
                            onToggleBatterySaver = viewModel::setBatterySaverMode,
                            onToggleBackgroundService = toggleBackgroundServiceWithPermission,
                            onCreateTaskReminder = viewModel::createTaskReminder,
                            onToggleTaskCompleted = viewModel::toggleTaskCompleted,
                            onDeleteTask = viewModel::deleteTask,
                            onCreateAlarm = viewModel::createAlarm,
                            onToggleAlarm = viewModel::toggleAlarmEnabled,
                            onDeleteAlarm = viewModel::deleteAlarm,
                            onAddCalendarEvent = viewModel::addCalendarEvent,
                            onOpenBatteryOptimization = viewModel::openBatteryOptimizationSettings,
                            onToggleAmbientMusic = viewModel::toggleAmbientMusic,
                            onPlayAudioUri = viewModel::playAudioUri,
                            onSearchVideoStream = viewModel::searchVideoStream,
                            onCleanStorageCache = viewModel::cleanStorageCache,
                            onTriggerSos = triggerSosWithPermission,
                            onAddEmergencyContact = viewModel::addEmergencyContact,
                            onDeleteEmergencyContact = viewModel::deleteEmergencyContact,
                            onAddMemory = viewModel::addMemoryFact,
                            onUpdateMemory = viewModel::updateMemoryFact,
                            onDeleteMemory = viewModel::deleteMemoryFact,
                            onClearAllMemories = viewModel::clearAllMemories,
                            onRunOfflineCommand = {
                                viewModel.submitPrompt(it)
                                viewModel.selectTab(KairoTab.ASSISTANT)
                            },
                            onAddNote = viewModel::addManualNote,
                            onDeleteNote = viewModel::deleteNote,
                            onImportDocument = viewModel::importTextDocumentToVault,
                            onSaveAssistantIdentity = viewModel::saveAssistantIdentity,
                            onUpdateAppearance = viewModel::updateAppearance,
                            onClearAuditLogs = viewModel::clearAuditLogs,
                            onGoogleSignIn = { viewModel.signInWithGoogle(context) },
                            onGoogleSignOut = { viewModel.signOutGoogle(context) },
                            onLinkThisDevice = viewModel::linkCurrentDevice,
                            onAddNamedDevice = viewModel::addNamedDevice,
                            onToggleDeviceStatus = viewModel::toggleDeviceStatus,
                            onRemoveDevice = viewModel::removeLinkedDevice,
                            onDeleteAccount = { viewModel.deleteFullAccount(context) },
                            onSelectPersona = viewModel::selectPersona,
                            onCreateCustomPersona = viewModel::createCustomPersona,
                            onDeleteCustomPersona = viewModel::deleteCustomPersona,
                            onOpenVoiceAndAccentPicker = viewModel::openVoiceAccentDialog,
                            onSetBootReady = viewModel::setBootReadyEnabled,
                            onSetContinuousConversation = viewModel::setContinuousConversation,
                            onSetVisionAutoSpeak = viewModel::setVisionAutoSpeak,
                            onUpdateScope = viewModel::updateDataScope,
                            onEditProfileSignUp = viewModel::openEditProfileSignUp,
                            onSaveOwnerVoiceLock = viewModel::saveOwnerVoiceLock,
                            onLockKairoNow = viewModel::lockKairoNow,
                            modifier = contentModifier
                        )
                    }
                }

                if (isDesktopPane) {
                    VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    DesktopInspectorPane(
                        userName = settings.userName,
                        activePersonaName = activePersona.name,
                        activePersonaSummary = activePersona.roleSummary,
                        activeLanguageName = "${activeLanguage.displayName} · ${activeAccent.displayName}",
                        isOnline = isOnline,
                        offlineOnlyMode = settings.offlineOnlyMode,
                        batteryPercent = batteryStatus.levelPercent,
                        isTorchOn = isTorchOn,
                        hasFlashlight = hasFlashlight,
                        openTasksCount = tasks.count { !it.isCompleted },
                        memoriesCount = memories.size,
                        storageKb = storageInfo.totalKb,
                        onToggleOffline = viewModel::setOfflineOnlyMode,
                        onToggleTorch = { viewModel.setFlashlight(it) },
                        onTriggerSos = triggerSosWithPermission,
                        modifier = Modifier
                            .width(300.dp)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun OwnerVoiceLockScreen(
    userName: String,
    isListening: Boolean,
    feedback: String?,
    onSpeakUnlock: () -> Unit,
    onSubmitPassphrase: (String) -> Boolean,
    onEmergencySos: () -> Unit,
    modifier: Modifier = Modifier
) {
    var typedPhrase by remember { mutableStateOf("") }

    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.kairo_brand_logo),
            contentDescription = "Kairo Logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(16.dp))
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = if (userName.isNotBlank()) "Kairo Locked · $userName" else "Kairo Owner Voice Lock",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Speak or enter your enrolled owner passphrase to unlock Kairo's workspace.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))

        Button(
            onClick = onSpeakUnlock,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .height(56.dp)
                .testTag("voice_unlock_mic_button")
        ) {
            Icon(Icons.Default.Mic, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text(if (isListening) "Listening for Passphrase…" else "Speak Passphrase to Unlock")
        }

        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = typedPhrase,
            onValueChange = { typedPhrase = it },
            label = { Text("Or type owner passphrase") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
        )
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { onSubmitPassphrase(typedPhrase) },
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .height(48.dp)
        ) {
            Text("Unlock")
        }

        feedback?.let { msg ->
            Spacer(Modifier.height(10.dp))
            Text(
                text = msg,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onEmergencySos,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
            ),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .height(48.dp)
        ) {
            Icon(Icons.Default.ShareLocation, contentDescription = null)
            Spacer(Modifier.size(6.dp))
            Text("Emergency SOS Location")
        }
    }
}

@Composable
private fun DesktopInspectorPane(
    userName: String,
    activePersonaName: String,
    activePersonaSummary: String,
    activeLanguageName: String,
    isOnline: Boolean,
    offlineOnlyMode: Boolean,
    batteryPercent: Int,
    isTorchOn: Boolean,
    hasFlashlight: Boolean,
    openTasksCount: Int,
    memoriesCount: Int,
    storageKb: Long,
    onToggleOffline: (Boolean) -> Unit,
    onToggleTorch: (Boolean) -> Unit,
    onTriggerSos: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.kairo_brand_logo),
                contentDescription = "Kairo Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
            )
            Text(
                text = if (userName.isNotBlank()) "Kairo Desktop · $userName" else "Kairo Desktop Console",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("ACTIVE ANCHOR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(activePersonaName, style = MaterialTheme.typography.titleMedium)
                Text(activePersonaSummary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(activeLanguageName, style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = "Network: ${if (isOnline && !offlineOnlyMode) "Online · Gemini Ready" else "Offline Local Mode"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Battery: $batteryPercent% · Tasks: $openTasksCount · Memory: $memoriesCount · Cache: $storageKb KB",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Offline Mode", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = offlineOnlyMode, onCheckedChange = onToggleOffline)
                }
                if (hasFlashlight) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.FlashlightOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Flashlight", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(checked = isTorchOn, onCheckedChange = onToggleTorch)
                    }
                }
            }
        }

        Button(
            onClick = onTriggerSos,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(Icons.Default.ShareLocation, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(6.dp))
            Text("Send Live SOS")
        }

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.errorContainer
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(18.dp))
                Text(
                    text = "Financial Records Excluded",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}

private fun tabIcon(tab: KairoTab, selected: Boolean) = when (tab) {
    KairoTab.ASSISTANT -> if (selected) Icons.Filled.RecordVoiceOver else Icons.Outlined.RecordVoiceOver
    KairoTab.VISION -> if (selected) Icons.Filled.Visibility else Icons.Outlined.Visibility
    KairoTab.EXPLORE -> if (selected) Icons.Filled.Explore else Icons.Outlined.Explore
    KairoTab.GAMES -> if (selected) Icons.Filled.SportsEsports else Icons.Outlined.SportsEsports
    KairoTab.HUB -> if (selected) Icons.Filled.Tune else Icons.Outlined.Tune
}

private fun tabLabelRes(tab: KairoTab): Int = when (tab) {
    KairoTab.ASSISTANT -> R.string.nav_assistant
    KairoTab.VISION -> R.string.nav_vision
    KairoTab.EXPLORE -> R.string.nav_explore
    KairoTab.GAMES -> R.string.nav_games
    KairoTab.HUB -> R.string.nav_hub
}
