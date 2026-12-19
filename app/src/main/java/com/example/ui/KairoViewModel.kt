package com.example.ui

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ChatHistoryTurn
import com.example.ai.CreativeStudioService
import com.example.ai.DesignAspectOption
import com.example.ai.DesignCategoryOption
import com.example.ai.GeminiAssistantService
import com.example.data.AlarmEntity
import com.example.data.AssistantPersona
import com.example.data.AuditLogEntity
import com.example.data.CloudAccountRepository
import com.example.data.CloudSyncUiState
import com.example.data.ConversationMessageEntity
import com.example.data.EmergencyContactEntity
import com.example.data.GoogleCredentialAuthHelper
import com.example.data.KairoDatabase
import com.example.data.KairoPreferences
import com.example.data.KairoRepository
import com.example.data.KairoSettingsState
import com.example.data.KnowledgeNoteEntity
import com.example.data.LinkedDevice
import com.example.data.MemoryFactEntity
import com.example.data.MessageMode
import com.example.data.PersonaCatalog
import com.example.data.TaskReminderEntity
import com.example.device.BatteryStatusInfo
import com.example.device.DeviceControlManager
import com.example.device.KairoBackgroundService
import com.example.device.KairoLaunchIntents
import com.example.device.MediaAndStorageManager
import com.example.device.MusicCommand
import com.example.device.OfflineAction
import com.example.device.OfflineCommandRouter
import com.example.device.PendingSocialDraft
import com.example.device.ReminderScheduler
import com.example.device.SocialDispatchHistoryItem
import com.example.device.SocialEngagementMetrics
import com.example.device.SocialMediaDispatchManager
import com.example.device.SystemPanel
import com.example.device.VoiceIoManager
import com.example.device.VolumeDirection
import com.example.games.ArenaGame
import com.example.network.ExploreFetchResult
import com.example.network.FactVerifyResult
import com.example.network.LiveBiblePassage
import com.example.network.LiveExploreClient
import com.example.network.LiveJobListing
import com.example.network.LiveLearnResult
import com.example.network.LiveNewsItem
import com.example.ui.screens.ExploreSection
import com.example.ui.screens.StudioMode
import com.example.ui.theme.AccentColorOption
import com.example.ui.theme.AnimationPreferenceOption
import com.example.ui.theme.BackgroundStyleOption
import com.example.ui.theme.TextSizeOption
import com.example.ui.theme.ThemeModeOption
import com.example.ui.theme.UiDensityOption
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Locale

private const val TAG = "KairoViewModel"

enum class KairoTab {
    ASSISTANT,
    VISION,
    EXPLORE,
    GAMES,
    HUB
}

enum class AssistantVoiceStatus(val label: String) {
    IDLE("Idle"),
    LISTENING("Listening"),
    PROCESSING("Processing"),
    SPEAKING("Speaking"),
    EXECUTING_TASK("Executing a task"),
    WAITING_CONFIRMATION("Waiting for confirmation")
}

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

data class ActiveTimerState(
    val label: String,
    val remainingSeconds: Int,
    val totalSeconds: Int
)

class KairoViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = KairoRepository(KairoDatabase.getInstance(application))
    private val preferences = KairoPreferences(application)
    private val geminiService = GeminiAssistantService()
    private val creativeStudioService = CreativeStudioService()
    private val cloudAccountRepo = CloudAccountRepository(application)
    val deviceManager = DeviceControlManager(application)
    val mediaManager = MediaAndStorageManager(application)
    val voiceIo = VoiceIoManager(application)

    val settings: StateFlow<KairoSettingsState> = preferences.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = KairoSettingsState()
    )

    val messages: StateFlow<List<ConversationMessageEntity>> = repository.messages.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val notes: StateFlow<List<KnowledgeNoteEntity>> = repository.notes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val memories: StateFlow<List<MemoryFactEntity>> = repository.memories.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val emergencyContacts: StateFlow<List<EmergencyContactEntity>> = repository.emergencyContacts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val tasks: StateFlow<List<TaskReminderEntity>> = repository.tasks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val alarms: StateFlow<List<AlarmEntity>> = repository.alarms.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val auditLogs: StateFlow<List<AuditLogEntity>> = repository.auditLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val personas: StateFlow<List<AssistantPersona>> = repository.customPersonas
        .combine(preferences.settingsFlow) { customList, _ ->
            val mappedCustom = customList.map { custom ->
                AssistantPersona(
                    id = "custom_${custom.id}",
                    name = custom.name,
                    shortTitle = custom.name.take(12),
                    roleSummary = custom.roleSummary,
                    systemPrompt = custom.systemPrompt,
                    starterPrompts = listOf(
                        "Introduce your role as ${custom.name}",
                        "Help me plan my next step",
                        "Review my saved memories"
                    ),
                    iconKey = "person_pin",
                    isCustom = true
                )
            }
            PersonaCatalog.builtInPersonas + mappedCustom
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PersonaCatalog.builtInPersonas
        )

    private val _selectedTab = MutableStateFlow(KairoTab.ASSISTANT)
    val selectedTab: StateFlow<KairoTab> = _selectedTab.asStateFlow()

    private val _selectedGame = MutableStateFlow(ArenaGame.CHESS)
    val selectedGame: StateFlow<ArenaGame> = _selectedGame.asStateFlow()

    private val _aiUiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiUiState: StateFlow<AiUiState> = _aiUiState.asStateFlow()

    private val _batteryStatus = MutableStateFlow(deviceManager.readBatteryStatus())
    val batteryStatus: StateFlow<BatteryStatusInfo> = _batteryStatus.asStateFlow()

    private val _batteryOptimizationIgnored = MutableStateFlow(ReminderScheduler.isBatteryOptimizationIgnored(application))
    val batteryOptimizationIgnored: StateFlow<Boolean> = _batteryOptimizationIgnored.asStateFlow()

    private val _isExecutingTask = MutableStateFlow(false)

    private val _activeTimer = MutableStateFlow<ActiveTimerState?>(null)
    val activeTimer: StateFlow<ActiveTimerState?> = _activeTimer.asStateFlow()

    private val _visionPreviewResult = MutableStateFlow<String?>(null)
    val visionPreviewResult: StateFlow<String?> = _visionPreviewResult.asStateFlow()

    private val _sosLocationRequested = MutableStateFlow(false)
    val sosLocationRequested: StateFlow<Boolean> = _sosLocationRequested.asStateFlow()

    // Sign-Up & Tailoring state
    private val _isEditingProfile = MutableStateFlow(false)
    val isEditingProfile: StateFlow<Boolean> = _isEditingProfile.asStateFlow()

    // Voice & Accent Dialog state
    private val _showVoiceAccentDialog = MutableStateFlow(false)
    val showVoiceAccentDialog: StateFlow<Boolean> = _showVoiceAccentDialog.asStateFlow()

    // Owner Voice Lock state
    private val _isKairoLocked = MutableStateFlow(false)
    val isKairoLocked: StateFlow<Boolean> = _isKairoLocked.asStateFlow()

    private val _voiceUnlockFeedback = MutableStateFlow<String?>(null)
    val voiceUnlockFeedback: StateFlow<String?> = _voiceUnlockFeedback.asStateFlow()

    // Cloud Account & Multi-Device Sync state
    private val _signedInEmail = MutableStateFlow<String?>(Firebase.auth.currentUser?.email)
    val signedInEmail: StateFlow<String?> = _signedInEmail.asStateFlow()

    private val _authBusy = MutableStateFlow(false)
    val authBusy: StateFlow<Boolean> = _authBusy.asStateFlow()

    private val _authFeedback = MutableStateFlow<String?>(null)
    val authFeedback: StateFlow<String?> = _authFeedback.asStateFlow()

    private val _linkedDevicesState = MutableStateFlow<CloudSyncUiState<List<LinkedDevice>>>(CloudSyncUiState.Idle)
    val linkedDevicesState: StateFlow<CloudSyncUiState<List<LinkedDevice>>> = _linkedDevicesState.asStateFlow()

    private val _accountActionBusy = MutableStateFlow(false)
    val accountActionBusy: StateFlow<Boolean> = _accountActionBusy.asStateFlow()

    private val _accountActionFeedback = MutableStateFlow<String?>(null)
    val accountActionFeedback: StateFlow<String?> = _accountActionFeedback.asStateFlow()

    // Explore Live sections
    private val _exploreSection = MutableStateFlow(ExploreSection.SOCIAL)
    val exploreSection: StateFlow<ExploreSection> = _exploreSection.asStateFlow()

    private val _jobs = MutableStateFlow<List<LiveJobListing>>(emptyList())
    val jobs: StateFlow<List<LiveJobListing>> = _jobs.asStateFlow()

    private val _jobsLoading = MutableStateFlow(false)
    val jobsLoading: StateFlow<Boolean> = _jobsLoading.asStateFlow()

    private val _jobsError = MutableStateFlow<String?>(null)
    val jobsError: StateFlow<String?> = _jobsError.asStateFlow()

    private val _selectedJobCategory = MutableStateFlow("All")
    val selectedJobCategory: StateFlow<String> = _selectedJobCategory.asStateFlow()

    private val _learnResult = MutableStateFlow<LiveLearnResult?>(null)
    val learnResult: StateFlow<LiveLearnResult?> = _learnResult.asStateFlow()

    private val _learnLoading = MutableStateFlow(false)
    val learnLoading: StateFlow<Boolean> = _learnLoading.asStateFlow()

    private val _learnError = MutableStateFlow<String?>(null)
    val learnError: StateFlow<String?> = _learnError.asStateFlow()

    private val _newsItems = MutableStateFlow<List<LiveNewsItem>>(emptyList())
    val newsItems: StateFlow<List<LiveNewsItem>> = _newsItems.asStateFlow()

    private val _newsLoading = MutableStateFlow(false)
    val newsLoading: StateFlow<Boolean> = _newsLoading.asStateFlow()

    private val _newsError = MutableStateFlow<String?>(null)
    val newsError: StateFlow<String?> = _newsError.asStateFlow()

    private val _cryptoNewsMode = MutableStateFlow(false)
    val cryptoNewsMode: StateFlow<Boolean> = _cryptoNewsMode.asStateFlow()

    // Fact Verification state
    private val _verifyResult = MutableStateFlow<FactVerifyResult?>(null)
    val verifyResult: StateFlow<FactVerifyResult?> = _verifyResult.asStateFlow()

    private val _verifyLoading = MutableStateFlow(false)
    val verifyLoading: StateFlow<Boolean> = _verifyLoading.asStateFlow()

    private val _verifyError = MutableStateFlow<String?>(null)
    val verifyError: StateFlow<String?> = _verifyError.asStateFlow()

    // Bible Reader state
    private val _biblePassage = MutableStateFlow<LiveBiblePassage?>(null)
    val biblePassage: StateFlow<LiveBiblePassage?> = _biblePassage.asStateFlow()

    private val _bibleLoading = MutableStateFlow(false)
    val bibleLoading: StateFlow<Boolean> = _bibleLoading.asStateFlow()

    private val _bibleError = MutableStateFlow<String?>(null)
    val bibleError: StateFlow<String?> = _bibleError.asStateFlow()

    private val _selectedBibleVersion = MutableStateFlow("web")
    val selectedBibleVersion: StateFlow<String> = _selectedBibleVersion.asStateFlow()

    // Graphic & Website Studio state (watermark-free)
    private val _studioInitialPrompt = MutableStateFlow("")
    val studioInitialPrompt: StateFlow<String> = _studioInitialPrompt.asStateFlow()

    private val _studioInitialMode = MutableStateFlow(StudioMode.GRAPHICS)
    val studioInitialMode: StateFlow<StudioMode> = _studioInitialMode.asStateFlow()

    private val _generatedBitmap = MutableStateFlow<Bitmap?>(null)
    val generatedBitmap: StateFlow<Bitmap?> = _generatedBitmap.asStateFlow()

    private val _graphicLoading = MutableStateFlow(false)
    val graphicLoading: StateFlow<Boolean> = _graphicLoading.asStateFlow()

    private val _graphicError = MutableStateFlow<String?>(null)
    val graphicError: StateFlow<String?> = _graphicError.asStateFlow()

    private val _savedDesignMessage = MutableStateFlow<String?>(null)
    val savedDesignMessage: StateFlow<String?> = _savedDesignMessage.asStateFlow()

    private val _generatedWebsiteHtml = MutableStateFlow<String?>(null)
    val generatedWebsiteHtml: StateFlow<String?> = _generatedWebsiteHtml.asStateFlow()

    private val _websiteLoading = MutableStateFlow(false)
    val websiteLoading: StateFlow<Boolean> = _websiteLoading.asStateFlow()

    private val _websiteError = MutableStateFlow<String?>(null)
    val websiteError: StateFlow<String?> = _websiteError.asStateFlow()

    // Social Media Manager & Confirmed Dispatch state
    private val _pendingSocialDraft = MutableStateFlow<PendingSocialDraft?>(null)
    val pendingSocialDraft: StateFlow<PendingSocialDraft?> = _pendingSocialDraft.asStateFlow()

    private val _socialDispatchHistory = MutableStateFlow<List<SocialDispatchHistoryItem>>(emptyList())
    val socialDispatchHistory: StateFlow<List<SocialDispatchHistoryItem>> = _socialDispatchHistory.asStateFlow()

    private val _socialAiResult = MutableStateFlow<String?>(null)
    val socialAiResult: StateFlow<String?> = _socialAiResult.asStateFlow()

    private val _socialAiLoading = MutableStateFlow(false)
    val socialAiLoading: StateFlow<Boolean> = _socialAiLoading.asStateFlow()

    private val _socialDispatchStatus = MutableStateFlow<String?>(null)
    val socialDispatchStatus: StateFlow<String?> = _socialDispatchStatus.asStateFlow()

    val voiceStatus: StateFlow<AssistantVoiceStatus> = combine(
        voiceIo.isListening,
        voiceIo.isSpeaking,
        _aiUiState,
        _pendingSocialDraft,
        _isExecutingTask
    ) { listening, speaking, ai, pendingDraft, executing ->
        when {
            pendingDraft != null -> AssistantVoiceStatus.WAITING_CONFIRMATION
            executing -> AssistantVoiceStatus.EXECUTING_TASK
            listening -> AssistantVoiceStatus.LISTENING
            ai is AiUiState.Loading || ai is AiUiState.Streaming -> AssistantVoiceStatus.PROCESSING
            speaking -> AssistantVoiceStatus.SPEAKING
            else -> AssistantVoiceStatus.IDLE
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AssistantVoiceStatus.IDLE
    )

    private var timerJob: Job? = null
    private var activeInferenceJob: Job? = null
    private var cloudSyncJob: Job? = null

    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        val user = auth.currentUser
        _signedInEmail.value = user?.email ?: user?.displayName
        cloudSyncJob?.cancel()
        if (user == null) {
            _linkedDevicesState.value = CloudSyncUiState.Idle
        } else {
            cloudSyncJob = viewModelScope.launch {
                _linkedDevicesState.value = CloudSyncUiState.Loading
                launch {
                    cloudAccountRepo.observeLinkedDevices(user.uid).collect { state ->
                        _linkedDevicesState.value = state
                    }
                }
                launch {
                    cloudAccountRepo.observeProfile(user.uid).collect { profileState ->
                        if (profileState is CloudSyncUiState.Success) {
                            val profile = profileState.data
                            val current = settings.value
                            if (profile != null && current.userName.isBlank() && profile.displayName.isNotBlank()) {
                                preferences.saveUserProfile(
                                    completedSignUp = true,
                                    name = profile.displayName,
                                    email = user.email.orEmpty(),
                                    occupation = profile.occupation,
                                    careerFocus = profile.careerFocus,
                                    needs = profile.needs,
                                    hobbies = profile.hobbies,
                                    recommendedPersonaId = profile.activePersonaId.ifBlank { "general" }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    init {
        Firebase.auth.addAuthStateListener(authStateListener)
        viewModelScope.launch {
            val initial = preferences.settingsFlow.first()
            if (initial.ownerVoiceLockEnabled && initial.ownerVoicePassphrase.isNotBlank()) {
                _isKairoLocked.value = true
            }
            if (initial.backgroundServiceEnabled && !initial.batterySaverMode) {
                runCatching { KairoBackgroundService.start(getApplication()) }
            }
            // Attempt silent Google credential sign-in if previously authorized
            if (Firebase.auth.currentUser == null) {
                GoogleCredentialAuthHelper.attemptSilentSignIn(getApplication())
            }
        }
        viewModelScope.launch {
            preferences.settingsFlow.collect { state ->
                val localeTag = PersonaCatalog.resolveSpeechLocaleTag(
                    languageCode = state.languageCode,
                    customLanguageName = state.customLanguageName,
                    accentId = state.voiceAccentId,
                    customAccentName = state.customAccentName
                )
                voiceIo.updateVoiceConfig(
                    localeTag = localeTag,
                    preferredVoiceName = state.ttsVoiceName,
                    speechRate = state.voiceRate,
                    pitch = state.voicePitch
                )
            }
        }
        voiceIo.setOnSpeechDoneListener {
            viewModelScope.launch(Dispatchers.Main) {
                val st = settings.value
                if (!st.batterySaverMode &&
                    st.continuousConversation &&
                    st.allowMicScope &&
                    _selectedTab.value == KairoTab.ASSISTANT &&
                    !_isKairoLocked.value &&
                    hasMicPermission()
                ) {
                    delay(350L)
                    startVoiceCapture()
                }
            }
        }
    }

    private fun currentSpeechLocaleTag(state: KairoSettingsState = settings.value): String {
        return PersonaCatalog.resolveSpeechLocaleTag(
            languageCode = state.languageCode,
            customLanguageName = state.customLanguageName,
            accentId = state.voiceAccentId,
            customAccentName = state.customAccentName
        )
    }

    private fun hasMicPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            getApplication(),
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun hasLocationPermission(): Boolean {
        val app = getApplication<Application>()
        return ContextCompat.checkSelfPermission(
            app,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                app,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
    }

    fun selectTab(tab: KairoTab) {
        _selectedTab.value = tab
        if (tab == KairoTab.HUB) {
            refreshBattery()
            mediaManager.refreshStorageUsage()
        }
    }

    fun selectExploreSection(section: ExploreSection) {
        _exploreSection.value = section
    }

    fun handleLaunchIntentMode(mode: String?) {
        when (mode) {
            KairoLaunchIntents.MODE_VISION -> {
                _selectedTab.value = KairoTab.VISION
                viewModelScope.launch { preferences.setActivePersona("vision_guide") }
            }
            KairoLaunchIntents.MODE_VOICE -> {
                _selectedTab.value = KairoTab.ASSISTANT
            }
        }
    }

    fun refreshBattery() {
        _batteryStatus.value = deviceManager.readBatteryStatus()
        _batteryOptimizationIgnored.value = ReminderScheduler.isBatteryOptimizationIgnored(getApplication())
    }

    fun activePersona(): AssistantPersona {
        val id = settings.value.activePersonaId
        return personas.value.firstOrNull { it.id == id } ?: PersonaCatalog.builtInPersonas.first()
    }

    // --- Assistant Identity, Appearance & Terms ---

    fun saveAssistantIdentity(name: String, greeting: String, style: String) {
        viewModelScope.launch {
            preferences.setAssistantIdentity(name, greeting, style)
            repository.addAuditLog("Assistant Identity", "Updated name='$name', style='$style'")
        }
    }

    fun updateAppearance(
        themeMode: ThemeModeOption? = null,
        accentColor: AccentColorOption? = null,
        backgroundStyle: BackgroundStyleOption? = null,
        textSize: TextSizeOption? = null,
        animationPreference: AnimationPreferenceOption? = null,
        uiDensity: UiDensityOption? = null
    ) {
        viewModelScope.launch {
            preferences.setAppearance(
                themeMode = themeMode,
                accentColor = accentColor,
                backgroundStyle = backgroundStyle,
                textSize = textSize,
                animationPreference = animationPreference,
                uiDensity = uiDensity
            )
        }
    }

    fun acceptTerms() {
        viewModelScope.launch {
            preferences.setTermsAccepted(true)
        }
    }

    fun setBatterySaverMode(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setBatterySaverMode(enabled)
            if (enabled && settings.value.backgroundServiceEnabled) {
                KairoBackgroundService.stop(getApplication())
            }
        }
    }

    fun openVoiceAccentDialog() {
        voiceIo.refreshAvailableVoices()
        _showVoiceAccentDialog.value = true
    }

    fun closeVoiceAccentDialog() {
        _showVoiceAccentDialog.value = false
    }

    fun selectAccent(accentId: String, customAccentName: String = "") {
        viewModelScope.launch {
            preferences.setVoiceAccent(accentId, customAccentName)
        }
    }

    fun selectTtsVoice(voiceName: String) {
        viewModelScope.launch {
            preferences.setTtsVoiceName(voiceName)
        }
    }

    fun updateVoiceTuning(rate: Float, pitch: Float) {
        viewModelScope.launch {
            preferences.setVoiceTuning(rate, pitch)
        }
    }

    fun testVoiceSample(sampleText: String) {
        voiceIo.speak(sampleText)
    }

    // --- Cloud Account, Multi-Device Sync & Delete Account ---

    fun signInWithGoogle(context: Context) {
        viewModelScope.launch {
            _authBusy.value = true
            _authFeedback.value = null
            _accountActionFeedback.value = null
            val res = GoogleCredentialAuthHelper.signInWithGoogle(context)
            res.onSuccess { user ->
                _signedInEmail.value = user.email ?: user.displayName
                _authFeedback.value = "Signed in as ${user.email ?: "Google User"}."
                // Sync current profile + register this device automatically
                val st = settings.value
                if (st.userName.isNotBlank()) {
                    cloudAccountRepo.saveUserProfile(
                        displayName = st.userName,
                        occupation = st.userOccupation,
                        careerFocus = st.userCareerFocus,
                        needs = st.userNeeds,
                        hobbies = st.userHobbies,
                        preferredLanguage = st.languageCode,
                        activePersonaId = st.activePersonaId
                    )
                }
                cloudAccountRepo.linkOrUpdateDevice(
                    deviceId = CloudAccountRepository.currentHardwareDeviceId(),
                    deviceName = CloudAccountRepository.currentHardwareDeviceName(),
                    platform = "Android"
                )
            }.onFailure { err ->
                _authFeedback.value = err.localizedMessage ?: "Google Sign-In did not complete."
            }
            _authBusy.value = false
        }
    }

    fun signOutGoogle(context: Context) {
        viewModelScope.launch {
            _authBusy.value = true
            GoogleCredentialAuthHelper.signOut(context)
            _signedInEmail.value = null
            _linkedDevicesState.value = CloudSyncUiState.Idle
            _authFeedback.value = "Signed out of Google Account."
            _authBusy.value = false
        }
    }

    fun linkCurrentDevice() {
        viewModelScope.launch {
            _accountActionBusy.value = true
            val res = cloudAccountRepo.linkOrUpdateDevice(
                deviceId = CloudAccountRepository.currentHardwareDeviceId(),
                deviceName = CloudAccountRepository.currentHardwareDeviceName(),
                platform = "Android"
            )
            _accountActionFeedback.value = res.fold(
                onSuccess = { "This device is linked and synced to your account." },
                onFailure = { it.localizedMessage ?: "Could not link device." }
            )
            _accountActionBusy.value = false
        }
    }

    fun addNamedDevice(name: String, platform: String) {
        viewModelScope.launch {
            _accountActionBusy.value = true
            val id = "named_${name.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "_")}_${System.currentTimeMillis() % 10000}"
            val res = cloudAccountRepo.linkOrUpdateDevice(
                deviceId = id,
                deviceName = name,
                platform = platform
            )
            _accountActionFeedback.value = res.fold(
                onSuccess = { "Added '$name' ($platform) to your account." },
                onFailure = { it.localizedMessage ?: "Could not add device." }
            )
            _accountActionBusy.value = false
        }
    }

    fun toggleDeviceStatus(deviceId: String, newStatus: String) {
        viewModelScope.launch {
            _accountActionBusy.value = true
            val res = cloudAccountRepo.toggleDeviceStatus(deviceId, newStatus)
            _accountActionFeedback.value = res.fold(
                onSuccess = { "Device status updated to $newStatus." },
                onFailure = { it.localizedMessage ?: "Could not update device status." }
            )
            _accountActionBusy.value = false
        }
    }

    fun removeLinkedDevice(deviceId: String) {
        viewModelScope.launch {
            _accountActionBusy.value = true
            val res = cloudAccountRepo.removeLinkedDevice(deviceId)
            _accountActionFeedback.value = res.fold(
                onSuccess = { "Removed device from account." },
                onFailure = { it.localizedMessage ?: "Could not remove device." }
            )
            _accountActionBusy.value = false
        }
    }

    fun deleteFullAccount(context: Context) {
        viewModelScope.launch {
            _accountActionBusy.value = true
            _accountActionFeedback.value = null
            if (Firebase.auth.currentUser != null) {
                val cloudRes = cloudAccountRepo.deleteFullCloudAccount(context)
                if (cloudRes.isFailure) {
                    _accountActionFeedback.value = cloudRes.exceptionOrNull()?.localizedMessage
                        ?: "Cloud account deletion failed."
                    _accountActionBusy.value = false
                    return@launch
                }
            }
            // Clear all local Room tables, DataStore preferences, caches, and background services
            KairoBackgroundService.stop(getApplication())
            mediaManager.clearKairoCacheAndDownloads()
            repository.clearAllUserData()
            preferences.resetAllForAccountDeletion()
            _signedInEmail.value = null
            _linkedDevicesState.value = CloudSyncUiState.Idle
            _isKairoLocked.value = false
            _isEditingProfile.value = false
            _pendingSocialDraft.value = null
            _socialDispatchHistory.value = emptyList()
            _aiUiState.value = AiUiState.Idle
            _accountActionFeedback.value = "Account & all local data deleted."
            _accountActionBusy.value = false
        }
    }

    // --- Sign-Up & Profile Tailoring ---

    fun openEditProfileSignUp() {
        _isEditingProfile.value = true
    }

    fun closeEditProfileSignUp() {
        _isEditingProfile.value = false
    }

    fun completeSignUp(
        name: String,
        email: String,
        occupation: String,
        careerFocus: String,
        needs: List<String>,
        hobbies: List<String>
    ) {
        val recommendedPersona = inferRecommendedPersona(occupation, needs)
        viewModelScope.launch {
            preferences.saveUserProfile(
                completedSignUp = true,
                name = name,
                email = email,
                occupation = occupation,
                careerFocus = careerFocus,
                needs = needs,
                hobbies = hobbies,
                recommendedPersonaId = recommendedPersona
            )
            val summary = buildString {
                append("$name works as $occupation")
                if (careerFocus.isNotBlank()) append(" targeting $careerFocus")
                if (hobbies.isNotEmpty()) append(". Hobbies: ${hobbies.joinToString(", ")}")
            }
            repository.addMemory("Profile", summary)
            _isEditingProfile.value = false
            if (needs.any { it.contains("Vision", ignoreCase = true) }) {
                preferences.setVisionAutoSpeak(true)
            }
            if (Firebase.auth.currentUser != null) {
                cloudAccountRepo.saveUserProfile(
                    displayName = name,
                    occupation = occupation,
                    careerFocus = careerFocus,
                    needs = needs,
                    hobbies = hobbies,
                    preferredLanguage = settings.value.languageCode,
                    activePersonaId = recommendedPersona
                )
            }
        }
    }

    fun skipSignUp() {
        viewModelScope.launch {
            preferences.markSignUpSkipped()
            _isEditingProfile.value = false
        }
    }

    private fun inferRecommendedPersona(occupation: String, needs: List<String>): String {
        val combined = "$occupation ${needs.joinToString(" ")}".lowercase(Locale.ROOT)
        return when {
            combined.contains("vision") || combined.contains("blind") -> "vision_guide"
            combined.contains("social") || combined.contains("dm") -> "social_media"
            combined.contains("health") || combined.contains("wellness") -> "healthcare"
            combined.contains("graphic") || combined.contains("website") || combined.contains("design") -> "creative_studio"
            combined.contains("cyber") || combined.contains("security") -> "cybersecurity"
            combined.contains("job") -> "job_coach"
            combined.contains("brand") || combined.contains("marketing") -> "brand_manager"
            combined.contains("manager") || combined.contains("operations") -> "manager"
            combined.contains("founder") || combined.contains("business") -> "business_anchor"
            combined.contains("research") || combined.contains("student") -> "analyst"
            else -> "general"
        }
    }

    // --- Owner Voice Recognition & In-App Lock ---

    fun saveOwnerVoiceLock(passphrase: String, enabled: Boolean) {
        viewModelScope.launch {
            preferences.setOwnerVoiceLock(passphrase, enabled)
            if (!enabled) {
                _isKairoLocked.value = false
                _voiceUnlockFeedback.value = null
            }
        }
    }

    fun lockKairoNow() {
        if (settings.value.ownerVoiceLockEnabled && settings.value.ownerVoicePassphrase.isNotBlank()) {
            _isKairoLocked.value = true
            _voiceUnlockFeedback.value = null
        }
    }

    fun attemptVoiceUnlock(spokenOrTypedPhrase: String): Boolean {
        val expected = settings.value.ownerVoicePassphrase.trim()
        if (expected.isBlank()) {
            _isKairoLocked.value = false
            return true
        }
        val cleanedAttempt = spokenOrTypedPhrase.trim()
        val matched = cleanedAttempt.equals(expected, ignoreCase = true) ||
            cleanedAttempt.lowercase(Locale.ROOT).contains(expected.lowercase(Locale.ROOT))
        return if (matched) {
            _isKairoLocked.value = false
            _voiceUnlockFeedback.value = null
            speakIfEnabled("Owner voice verified. Welcome back to Kairo.")
            true
        } else {
            _voiceUnlockFeedback.value = "Passphrase did not match. Please try again."
            false
        }
    }

    fun startVoiceUnlockListening() {
        voiceIo.startListening(currentSpeechLocaleTag()) { spoken ->
            attemptVoiceUnlock(spoken)
        }
    }

    // --- Voice Input ---

    fun startVoiceCapture() {
        if (!settings.value.allowMicScope) {
            _aiUiState.value = AiUiState.Error("Microphone access is turned off in Data Scope settings.")
            return
        }
        voiceIo.startListening(currentSpeechLocaleTag()) { spokenText ->
            submitPrompt(spokenText)
        }
    }

    fun stopVoiceCapture() {
        voiceIo.stopListening()
    }

    fun startExploreVoiceSearch(section: ExploreSection) {
        if (!settings.value.allowMicScope) return
        voiceIo.startListening(currentSpeechLocaleTag()) { spoken ->
            when (section) {
                ExploreSection.SOCIAL -> {
                    _selectedTab.value = KairoTab.ASSISTANT
                    submitPrompt(spoken)
                }
                ExploreSection.JOBS -> searchJobs(spoken, _selectedJobCategory.value)
                ExploreSection.LEARN -> learnTopic(spoken)
                ExploreSection.NEWS -> fetchNews(spoken, spoken.contains("crypto", ignoreCase = true))
                ExploreSection.BIBLE -> searchBible(spoken, _selectedBibleVersion.value, speakAfterFetch = true)
                ExploreSection.STUDIO -> _studioInitialPrompt.value = spoken
                ExploreSection.HEALTH -> askHealthGuide(spoken)
            }
        }
    }

    fun startStudioVoiceCapture(mode: StudioMode) {
        if (!settings.value.allowMicScope) return
        _studioInitialMode.value = mode
        voiceIo.startListening(currentSpeechLocaleTag()) { spoken ->
            _studioInitialPrompt.value = spoken
        }
    }

    // --- Explore: Jobs, Learn, News, Verify & Notifications ---

    fun searchJobs(query: String, category: String) {
        _selectedJobCategory.value = category
        viewModelScope.launch {
            _jobsLoading.value = true
            _jobsError.value = null
            when (val res = LiveExploreClient.fetchLiveJobs(query, category)) {
                is ExploreFetchResult.Success -> _jobs.value = res.data
                is ExploreFetchResult.Failure -> _jobsError.value = res.message
            }
            _jobsLoading.value = false
        }
    }

    fun learnTopic(topic: String, speakAfterFetch: Boolean = false) {
        viewModelScope.launch {
            _learnLoading.value = true
            _learnError.value = null
            when (val res = LiveExploreClient.fetchLearningSummary(topic)) {
                is ExploreFetchResult.Success -> {
                    _learnResult.value = res.data
                    if (speakAfterFetch) {
                        speakIfEnabled("${res.data.title}. ${res.data.extract}")
                    }
                }
                is ExploreFetchResult.Failure -> {
                    _learnError.value = res.message
                    if (speakAfterFetch) speakIfEnabled(res.message)
                }
            }
            _learnLoading.value = false
        }
    }

    fun fetchNews(topic: String, cryptoReadOnly: Boolean, speakAfterFetch: Boolean = false) {
        _cryptoNewsMode.value = cryptoReadOnly
        viewModelScope.launch {
            _newsLoading.value = true
            _newsError.value = null
            when (val res = LiveExploreClient.fetchLiveNews(topic, cryptoReadOnly)) {
                is ExploreFetchResult.Success -> {
                    _newsItems.value = res.data
                    if (speakAfterFetch && res.data.isNotEmpty()) {
                        val topHeadlines = res.data.take(3).joinToString(". ") { it.title }
                        speakIfEnabled("Top live headlines: $topHeadlines")
                    }
                }
                is ExploreFetchResult.Failure -> _newsError.value = res.message
            }
            _newsLoading.value = false
        }
    }

    fun verifyClaim(claim: String, speakAfterFetch: Boolean = false) {
        viewModelScope.launch {
            _verifyLoading.value = true
            _verifyError.value = null
            when (val res = LiveExploreClient.verifyInformation(claim)) {
                is ExploreFetchResult.Success -> {
                    _verifyResult.value = res.data
                    if (speakAfterFetch) {
                        val summary = res.data.referenceSummary?.extract
                            ?: res.data.liveHeadlines.firstOrNull()?.title
                            ?: "Found ${res.data.sources.size} live sources."
                        speakIfEnabled("Verification for $claim: $summary")
                    }
                }
                is ExploreFetchResult.Failure -> {
                    _verifyError.value = res.message
                    if (speakAfterFetch) speakIfEnabled(res.message)
                }
            }
            _verifyLoading.value = false
        }
    }

    fun togglePreferenceTopic(topic: String) {
        viewModelScope.launch {
            val current = settings.value.preferredNewsTopics.toMutableList()
            if (current.contains(topic)) {
                if (current.size > 1) current.remove(topic)
            } else {
                current.add(topic)
            }
            preferences.setPreferredNewsTopics(current)
        }
    }

    fun setPreferenceNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setPreferenceNotificationsEnabled(enabled)
            if (enabled) {
                ReminderScheduler.schedulePreferenceDigest(
                    context = getApplication(),
                    topics = settings.value.preferredNewsTopics,
                    delayMinutes = 60
                )
            } else {
                ReminderScheduler.cancelPreferenceDigest(getApplication())
            }
        }
    }

    fun sendPreferenceNotificationDigestNow(): String {
        val topics = settings.value.preferredNewsTopics
        val firstHeadline = newsItems.value.firstOrNull()?.title
        val body = if (!firstHeadline.isNullOrBlank()) {
            "Topics (${topics.joinToString(", ")}): $firstHeadline"
        } else {
            "Tailored updates ready for: ${topics.joinToString(", ")}. Open Explore to read & listen."
        }
        val posted = ReminderScheduler.postPreferenceNotification(
            context = getApplication(),
            title = "Kairo Preference Alert",
            body = body
        )
        return if (posted) {
            "Sent preference alert notification for ${topics.joinToString(", ")}."
        } else {
            "Notification permission is needed to post alerts. Enable Notifications in Android Settings."
        }
    }

    // --- Bible Versions ---

    fun searchBible(passage: String, versionId: String = _selectedBibleVersion.value, speakAfterFetch: Boolean = false) {
        _selectedBibleVersion.value = versionId
        viewModelScope.launch {
            _bibleLoading.value = true
            _bibleError.value = null
            when (val res = LiveExploreClient.fetchBiblePassage(passage, versionId)) {
                is ExploreFetchResult.Success -> {
                    _biblePassage.value = res.data
                    if (speakAfterFetch) {
                        speakIfEnabled("${res.data.reference}, ${res.data.translationName}. ${res.data.fullText}")
                    }
                }
                is ExploreFetchResult.Failure -> {
                    _bibleError.value = res.message
                    if (speakAfterFetch) speakIfEnabled(res.message)
                }
            }
            _bibleLoading.value = false
        }
    }

    // --- Graphic Design & Website Builder (Watermark-Free) ---

    fun generateGraphic(
        prompt: String,
        category: DesignCategoryOption,
        aspect: DesignAspectOption
    ) {
        if (prompt.isBlank()) {
            _graphicError.value = "Describe the graphic, logo, or flyer you want to design."
            return
        }
        if (settings.value.offlineOnlyMode || !deviceManager.isOnline.value) {
            _graphicError.value = "Graphic generation requires an internet connection."
            return
        }
        viewModelScope.launch {
            _graphicLoading.value = true
            _graphicError.value = null
            _savedDesignMessage.value = null
            try {
                val bmp = creativeStudioService.generateWatermarkFreeGraphic(
                    prompt = prompt,
                    category = category,
                    aspect = aspect
                )
                _generatedBitmap.value = bmp
                speakIfEnabled("Your watermark-free ${category.label} design is ready.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Graphic generation failed", e)
                _graphicError.value = e.localizedMessage ?: "Failed to generate graphic design."
            }
            _graphicLoading.value = false
        }
    }

    fun saveGraphicToGallery(bitmap: Bitmap) {
        viewModelScope.launch {
            val uri = creativeStudioService.saveCleanBitmapToGallery(getApplication(), bitmap)
            _savedDesignMessage.value = if (uri != null) {
                "Saved watermark-free PNG to Pictures/KairoDesigns."
            } else {
                "Could not save PNG to gallery."
            }
        }
    }

    fun generateWebsite(prompt: String, visualTheme: String) {
        if (prompt.isBlank()) {
            _websiteError.value = "Describe the website or landing page you want to build."
            return
        }
        if (settings.value.offlineOnlyMode || !deviceManager.isOnline.value) {
            _websiteError.value = "Website builder requires an internet connection."
            return
        }
        val lang = PersonaCatalog.findLanguage(settings.value.languageCode, settings.value.customLanguageName)
        viewModelScope.launch {
            _websiteLoading.value = true
            _websiteError.value = null
            try {
                val html = creativeStudioService.generateWatermarkFreeWebsite(
                    prompt = prompt,
                    visualTheme = visualTheme,
                    languageLabel = lang.displayName,
                    onChunk = { partial -> _generatedWebsiteHtml.value = partial }
                )
                _generatedWebsiteHtml.value = html
                speakIfEnabled("Your watermark-free responsive website is ready for live preview and export.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Website generation failed", e)
                _websiteError.value = e.localizedMessage ?: "Failed to build website."
            }
            _websiteLoading.value = false
        }
    }

    // --- Social Media Manager & Confirmed Dispatch ---

    fun toggleConnectedSocialPlatform(platformName: String) {
        viewModelScope.launch {
            val current = settings.value.connectedSocialPlatforms.toMutableList()
            if (current.contains(platformName)) {
                current.remove(platformName)
            } else {
                current.add(platformName)
            }
            preferences.setConnectedSocialPlatforms(current)
        }
    }

    fun openSocialPlatformApp(platformName: String) {
        _socialDispatchStatus.value = SocialMediaDispatchManager.openPlatformApp(getApplication(), platformName)
    }

    fun generateSocialDraft(
        platform: String,
        isDm: Boolean,
        topic: String,
        recipient: String
    ) {
        if (topic.isBlank()) {
            _socialDispatchStatus.value = "Enter a topic or message goal first."
            return
        }
        if (OfflineCommandRouter.isFinancialRecordRequest("$topic $recipient")) {
            _socialDispatchStatus.value = "Blocked: financial details cannot be included in social posts or messages."
            return
        }
        viewModelScope.launch {
            _socialAiLoading.value = true
            _socialDispatchStatus.value = null
            val currentSettings = settings.value
            val lang = PersonaCatalog.findLanguage(currentSettings.languageCode, currentSettings.customLanguageName)
            val accent = PersonaCatalog.findAccent(currentSettings.voiceAccentId, currentSettings.customAccentName)

            val contentText: String
            val tagsText: String
            if (!currentSettings.offlineOnlyMode && deviceManager.isOnline.value) {
                val prompt = buildString {
                    append("Act as my Social Media Manager. ")
                    if (isDm) {
                        append("Write a natural, polite, effective direct message on $platform")
                        if (recipient.isNotBlank()) append(" to $recipient")
                        append(" about: $topic.")
                        append(" Return ONLY the exact message text ready to send—no quotes, no markdown headings.")
                    } else {
                        append("Write an engaging, high-converting $platform post about: $topic.")
                        append(" Include a strong opening hook and clear call to action.")
                        append(" On the very last line only, put 3-5 relevant hashtags starting with #.")
                    }
                }
                val sysPrompt = GeminiAssistantService.buildSystemPrompt(
                    personaName = "Social Media Manager",
                    personaInstructions = "Write clean, human, authentic social media copy ready for user confirmation.",
                    languageLabel = lang.displayName,
                    isAutoLanguage = lang.code == "auto",
                    vaultContext = "",
                    userProfileContext = currentSettings.buildProfileContext(),
                    accentLabel = accent.displayName,
                    accentGuidance = accent.cadenceGuidance
                )
                val generated = try {
                    geminiService.streamTextResponse(
                        userPrompt = prompt,
                        history = emptyList(),
                        systemPrompt = sysPrompt,
                        onChunk = {}
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Social draft Gemini fallback to template", e)
                    buildOfflineSocialFallback(platform, isDm, topic, recipient)
                }
                val cleanGenerated = OfflineCommandRouter.sanitizeOutputRespect(generated).trim()
                val lines = cleanGenerated.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
                if (!isDm && lines.size >= 2 && lines.last().trimStart().startsWith("#")) {
                    tagsText = lines.last().trim()
                    contentText = lines.dropLast(1).joinToString("\n").trim()
                } else {
                    contentText = cleanGenerated
                    tagsText = if (isDm) "" else "#growth #brand"
                }
            } else {
                contentText = buildOfflineSocialFallback(platform, isDm, topic, recipient)
                tagsText = if (isDm) "" else "#kairo #updates"
            }

            val draft = PendingSocialDraft(
                platform = platform,
                isDirectMessage = isDm,
                recipient = recipient.trim(),
                content = contentText,
                hashtags = tagsText
            )
            _pendingSocialDraft.value = draft
            _socialDispatchStatus.value = "Draft ready for your confirmation before ${if (isDm) "sending" else "posting"} on $platform."
            speakIfEnabled("I drafted your $platform ${if (isDm) "message" else "post"}. Please review and confirm before I send it.")
            _socialAiLoading.value = false
        }
    }

    private fun buildOfflineSocialFallback(
        platform: String,
        isDm: Boolean,
        topic: String,
        recipient: String
    ): String {
        return if (isDm) {
            val greeting = if (recipient.isNotBlank()) "Hi $recipient, " else "Hi there, "
            "${greeting}quick message regarding $topic. Let me know what time works best to connect!"
        } else {
            "$topic\n\nSharing this update with our $platform community—let us know your thoughts below!"
        }
    }

    fun stageSocialDraftForConfirmation(draft: PendingSocialDraft) {
        if (OfflineCommandRouter.isFinancialRecordRequest("${draft.content} ${draft.recipient}")) {
            _socialDispatchStatus.value = "Blocked: financial details cannot be posted or sent."
            return
        }
        _pendingSocialDraft.value = draft
        _socialDispatchStatus.value = "Waiting for your confirmation to ${if (draft.isDirectMessage) "send" else "post"} on ${draft.platform}."
    }

    fun confirmAndDispatchSocialDraft(context: Context, draft: PendingSocialDraft) {
        val status = SocialMediaDispatchManager.dispatchConfirmedSocialAction(context, draft)
        _pendingSocialDraft.value = null
        _socialDispatchStatus.value = status
        _socialDispatchHistory.value = listOf(
            SocialDispatchHistoryItem(
                id = System.currentTimeMillis(),
                platform = draft.platform,
                actionType = if (draft.isDirectMessage) "Direct Message" else "Post",
                recipient = draft.recipient,
                preview = draft.content.take(120),
                status = "Confirmed & Dispatched"
            )
        ) + _socialDispatchHistory.value.take(14)

        viewModelScope.launch {
            repository.addMessage(
                isUser = false,
                text = "Social Action Confirmed: $status",
                mode = MessageMode.OFFLINE_COMMAND,
                personaId = "social_media"
            )
            repository.addAuditLog(
                action = "Social Dispatch",
                details = "${draft.platform} ${if (draft.isDirectMessage) "DM" else "Post"} confirmed",
                status = "COMPLETED"
            )
        }
        speakIfEnabled(status)
    }

    fun cancelPendingSocialDraft() {
        _pendingSocialDraft.value = null
        _socialDispatchStatus.value = "Cancelled—nothing was posted or sent."
    }

    fun runSocialAnalyticsAudit(
        platform: String,
        metrics: SocialEngagementMetrics,
        notes: String
    ) {
        viewModelScope.launch {
            _socialAiLoading.value = true
            val baseline = "Platform: $platform · Engagement Rate: ${metrics.formattedRate()} (${metrics.performanceTier()})\n" +
                "Impressions: ${metrics.impressions}, Likes: ${metrics.likes}, Comments: ${metrics.comments}, Shares: ${metrics.shares}, Clicks: ${metrics.clicks}."

            if (settings.value.offlineOnlyMode || !deviceManager.isOnline.value) {
                val offlineTips = buildString {
                    appendLine(baseline)
                    appendLine()
                    appendLine("Offline Analyst Summary:")
                    if (metrics.engagementRatePercent >= 3.0) {
                        appendLine("• Strong resonance. Repurpose this format into a follow-up carousel or short video.")
                    } else {
                        appendLine("• Tighten the first 2 lines (hook) and ask a specific single-choice question to lift comments and shares.")
                    }
                    appendLine("• Post during your audience's top morning/evening window and reply to comments within 30 minutes.")
                }
                _socialAiResult.value = offlineTips.trim()
                _socialAiLoading.value = false
                return@launch
            }

            val currentSettings = settings.value
            val lang = PersonaCatalog.findLanguage(currentSettings.languageCode, currentSettings.customLanguageName)
            val accent = PersonaCatalog.findAccent(currentSettings.voiceAccentId, currentSettings.customAccentName)
            val sysPrompt = GeminiAssistantService.buildSystemPrompt(
                personaName = "Social Media Analyst",
                personaInstructions = "Analyze social campaign telemetry concisely and give 4 concrete, high-impact improvements.",
                languageLabel = lang.displayName,
                isAutoLanguage = lang.code == "auto",
                vaultContext = "",
                userProfileContext = currentSettings.buildProfileContext(),
                accentLabel = accent.displayName,
                accentGuidance = accent.cadenceGuidance,
                assistantName = currentSettings.assistantName,
                communicationStyle = currentSettings.communicationStyle
            )
            val prompt = buildString {
                appendLine("Audit these $platform performance metrics:")
                appendLine(baseline)
                if (notes.isNotBlank()) appendLine("Context / Content Notes: $notes")
                appendLine("Give: (1) Diagnosis of hook vs retention vs conversion, (2) 3 exact actions for the next post, (3) Recommended best posting cadence.")
            }
            val audit = try {
                OfflineCommandRouter.sanitizeOutputRespect(
                    geminiService.streamTextResponse(
                        userPrompt = prompt,
                        history = emptyList(),
                        systemPrompt = sysPrompt,
                        onChunk = { partial -> _socialAiResult.value = "$baseline\n\n$partial" }
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Social analytics Gemini failed", e)
                "$baseline\n\nCould not reach Gemini analyst right now: ${e.localizedMessage}"
            }
            _socialAiResult.value = if (audit.startsWith("Platform:")) audit else "$baseline\n\n$audit"
            _socialAiLoading.value = false
        }
    }

    fun askHealthGuide(question: String) {
        viewModelScope.launch {
            preferences.setActivePersona("healthcare")
            _selectedTab.value = KairoTab.ASSISTANT
            submitPrompt(question)
        }
    }

    fun askKairoFromExplore(prompt: String) {
        _selectedTab.value = KairoTab.ASSISTANT
        submitPrompt(prompt)
    }

    // --- Tasks, Advanced Alarms & Calendar ---

    fun createTaskReminder(title: String, details: String, reminderMinutes: Int?): String? {
        if (title.isBlank()) return "Task title is required."
        if (OfflineCommandRouter.isFinancialRecordRequest("$title $details")) {
            return "Financial tasks and card reminders are blocked for privacy."
        }
        viewModelScope.launch {
            val dueMillis = reminderMinutes?.let { System.currentTimeMillis() + it * 60_000L }
            val taskId = repository.addTask(
                title = title,
                details = details,
                dueAtMillis = dueMillis,
                category = if (dueMillis != null) "Reminder" else "Task"
            )
            if (dueMillis != null) {
                ReminderScheduler.scheduleReminder(getApplication(), taskId, title, dueMillis)
            }
            repository.addAuditLog("Task / Reminder", title)
        }
        return null
    }

    fun toggleTaskCompleted(id: Long, completed: Boolean) {
        viewModelScope.launch {
            repository.setTaskCompleted(id, completed)
            if (completed) {
                ReminderScheduler.cancelReminder(getApplication(), id)
            }
        }
    }

    fun deleteTask(id: Long) {
        viewModelScope.launch {
            repository.deleteTask(id)
            ReminderScheduler.cancelReminder(getApplication(), id)
        }
    }

    fun createAlarm(
        hour: Int,
        minute: Int,
        label: String,
        category: String = "Wake-Up",
        recurringRule: String = "DAILY",
        soundLabel: String = "Default Alarm"
    ) {
        viewModelScope.launch {
            val draft = AlarmEntity(
                hour = hour.coerceIn(0, 23),
                minute = minute.coerceIn(0, 59),
                label = label.trim().ifBlank { "$category Alarm" },
                category = category,
                recurringRule = recurringRule,
                soundLabel = soundLabel,
                isEnabled = true
            )
            val id = repository.addAlarm(draft)
            val saved = draft.copy(id = id)
            val nextAt = ReminderScheduler.scheduleAlarm(getApplication(), saved)
            repository.updateAlarmStatus(id, enabled = true, nextTriggerMillis = nextAt)
            repository.addAuditLog(
                "Alarm Scheduled",
                "${ReminderScheduler.formatAlarmTime(saved.hour, saved.minute)} · ${saved.label} ($recurringRule)"
            )
        }
    }

    fun toggleAlarmEnabled(alarm: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) {
                val nextAt = ReminderScheduler.scheduleAlarm(getApplication(), alarm)
                repository.updateAlarmStatus(alarm.id, enabled = true, nextTriggerMillis = nextAt)
            } else {
                ReminderScheduler.cancelAlarm(getApplication(), alarm.id)
                repository.updateAlarmStatus(alarm.id, enabled = false, nextTriggerMillis = 0L)
            }
        }
    }

    fun deleteAlarm(id: Long) {
        viewModelScope.launch {
            ReminderScheduler.cancelAlarm(getApplication(), id)
            repository.deleteAlarm(id)
            repository.addAuditLog("Alarm Deleted", "Alarm #$id removed")
        }
    }

    fun openBatteryOptimizationSettings() {
        val msg = ReminderScheduler.openBatteryOptimizationSettings(getApplication())
        viewModelScope.launch {
            repository.addAuditLog("Battery Settings", msg)
        }
    }

    fun addCalendarEvent(title: String) {
        val msg = ReminderScheduler.openCalendarEventComposer(getApplication(), title)
        viewModelScope.launch {
            repository.addAuditLog("Calendar Intent", msg)
        }
    }

    fun clearAuditLogs() {
        viewModelScope.launch { repository.clearAuditLogs() }
    }

    // --- Background Service Readiness ---

    fun setBackgroundServiceEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setBackgroundServiceEnabled(enabled)
            if (enabled) {
                if (settings.value.batterySaverMode) {
                    preferences.setBatterySaverMode(false)
                }
                KairoBackgroundService.start(getApplication())
            } else {
                KairoBackgroundService.stop(getApplication())
            }
        }
    }

    // --- Main Prompt & Offline Router ---

    fun submitPrompt(rawInput: String) {
        val input = rawInput.trim()
        if (input.isEmpty()) return
        val currentSettings = settings.value
        val persona = activePersona()

        activeInferenceJob?.cancel()
        activeInferenceJob = viewModelScope.launch {
            val safeUserDisplay = if (OfflineCommandRouter.containsDerogatoryLanguage(input)) {
                OfflineCommandRouter.sanitizeOutputRespect(input)
            } else {
                input
            }

            repository.addMessage(
                isUser = true,
                text = safeUserDisplay,
                mode = MessageMode.OFFLINE_COMMAND,
                personaId = persona.id
            )

            val action = OfflineCommandRouter.route(input, currentSettings.assistantName)
            if (action !is OfflineAction.RequiresCloudAi) {
                _isExecutingTask.value = true
                try {
                    handleOfflineAction(action, persona, currentSettings)
                } finally {
                    _isExecutingTask.value = false
                }
                return@launch
            }

            val isOnline = deviceManager.isOnline.value
            if (currentSettings.offlineOnlyMode || !isOnline) {
                val offlineNotice = if (currentSettings.offlineOnlyMode) {
                    "Offline Mode is enabled. I can still manage alarms, tasks & reminders, open device settings, draft social posts, control flashlight/volume/music, check battery, send SOS location, play chess/games, and search saved memory locally. Turn off Offline Mode for Gemini reasoning."
                } else {
                    "You're offline right now. Offline commands (alarms, tasks, reminders, device settings, SOS location, music, flashlight, volume, battery, timers, math, memory, and games) still work immediately. Reconnect for Gemini AI."
                }
                repository.addMessage(
                    isUser = false,
                    text = offlineNotice,
                    mode = MessageMode.OFFLINE_COMMAND,
                    personaId = persona.id
                )
                _aiUiState.value = AiUiState.Success(offlineNotice)
                speakIfEnabled(offlineNotice)
                return@launch
            }

            streamGeminiReply(input, persona, currentSettings)
        }
    }

    private suspend fun handleOfflineAction(
        action: OfflineAction,
        persona: AssistantPersona,
        currentSettings: KairoSettingsState
    ) {
        var mode = MessageMode.OFFLINE_COMMAND
        val reply = when (action) {
            is OfflineAction.FinancialBlocked -> {
                mode = MessageMode.SYSTEM_GUARDRAIL
                action.reply
            }
            is OfflineAction.DerogatoryBlocked -> {
                mode = MessageMode.SYSTEM_GUARDRAIL
                action.reply
            }
            is OfflineAction.RespondOnly -> action.reply
            is OfflineAction.SetFlashlight -> {
                if (!currentSettings.allowDeviceTelemetryScope) {
                    "Device hardware control is disabled in Data Scope settings."
                } else {
                    deviceManager.setFlashlight(action.enabled)
                }
            }
            is OfflineAction.AdjustVolume -> {
                if (!currentSettings.allowDeviceTelemetryScope) {
                    "Device volume control is disabled in Data Scope settings."
                } else {
                    deviceManager.adjustVolume(action.direction, action.percent)
                }
            }
            OfflineAction.QueryBattery -> {
                if (!currentSettings.allowDeviceTelemetryScope) {
                    "Device telemetry is disabled in Data Scope settings."
                } else {
                    val b = deviceManager.readBatteryStatus()
                    _batteryStatus.value = b
                    "Battery is at ${b.levelPercent}% (${b.statusLabel})."
                }
            }
            is OfflineAction.OpenSystemPanel -> deviceManager.openSystemPanel(action.panel)
            is OfflineAction.StartTimer -> {
                startInAppTimer(action.durationSeconds, action.label)
                "Started offline timer for ${OfflineCommandRouter.formatDuration(action.durationSeconds)}."
            }
            is OfflineAction.DialNumber -> deviceManager.openDialer(action.phoneNumber)
            is OfflineAction.ComposeSms -> deviceManager.openSmsComposer(action.recipient, action.body)
            OfflineAction.OpenMessages -> {
                val opened = deviceManager.openMessagesInbox()
                "$opened (Direct background SMS reading is restricted on Google Play Creator Program, so Kairo opens your Messages app safely.)"
            }
            OfflineAction.TriggerEmergencySos -> executeEmergencySosInternal(currentSettings)
            is OfflineAction.ControlMusic -> when (action.command) {
                MusicCommand.PLAY_AMBIENT -> mediaManager.playAmbientFocusAudio()
                MusicCommand.PAUSE_OR_RESUME -> mediaManager.pauseOrResume()
                MusicCommand.STOP -> mediaManager.stopAllAudio()
                MusicCommand.SEARCH_EXTERNAL -> mediaManager.searchExternalMusic(action.query)
            }
            is OfflineAction.VideoCommand -> {
                if (action.isDirectDownload) {
                    mediaManager.downloadDirectVideoUrl(action.queryOrUrl)
                } else {
                    mediaManager.openVideoStreamSearch(action.queryOrUrl)
                }
            }
            OfflineAction.CleanAppCache -> mediaManager.clearKairoCacheAndDownloads()
            is OfflineAction.SaveNote -> {
                if (!currentSettings.allowLocalVaultScope) {
                    "Local Knowledge Vault is disabled in Data Scope settings."
                } else if (OfflineCommandRouter.isFinancialRecordRequest(action.content)) {
                    mode = MessageMode.SYSTEM_GUARDRAIL
                    "Cannot save financial or banking records to the Knowledge Vault."
                } else {
                    repository.addNote(action.title, action.content, "Voice Note")
                    "Saved offline note: \"${action.content}\"."
                }
            }
            OfflineAction.ListNotes -> {
                val list = notes.value
                if (list.isEmpty()) {
                    "Your offline Knowledge Vault has no notes yet. Say 'Remember that...' or import a document in Hub."
                } else {
                    "Your latest saved notes:\n" + list.take(5).joinToString("\n") { "• ${it.title}: ${it.content}" }
                }
            }
            is OfflineAction.SaveMemory -> {
                if (OfflineCommandRouter.isFinancialRecordRequest(action.fact)) {
                    mode = MessageMode.SYSTEM_GUARDRAIL
                    "Financial facts cannot be stored in Kairo memory."
                } else {
                    repository.addMemory(action.topic, action.fact)
                    "Got it—saved to Kairo's persistent memory: \"${action.fact}\"."
                }
            }
            OfflineAction.ListMemories -> {
                val mems = memories.value
                if (mems.isEmpty()) {
                    "Kairo's memory is currently empty. Say 'Remember my...' to store personal preferences or goals."
                } else {
                    "Here is what I remember:\n" + mems.take(8).joinToString("\n") { "• [${it.topic}] ${it.fact}" }
                }
            }
            is OfflineAction.SwitchPersona -> {
                preferences.setActivePersona(action.personaId)
                "Switched active specialist to ${action.personaLabel}."
            }
            is OfflineAction.SwitchLanguage -> {
                preferences.setLanguage(action.languageCode, action.languageName)
                "Language updated to ${action.languageName}."
            }
            is OfflineAction.SwitchAccent -> {
                preferences.setVoiceAccent(action.accentId, "")
                "Voice accent switched to ${action.accentLabel}. You can fine-tune or change accents anytime."
            }
            OfflineAction.OpenVisionEye -> {
                _selectedTab.value = KairoTab.VISION
                preferences.setActivePersona("vision_guide")
                "Opened Vision Eye. Tap Describe Scene or Read Text."
            }
            OfflineAction.TakePicture -> {
                _selectedTab.value = KairoTab.VISION
                "Opened Camera Vision. Tap Save Picture to snap and save a photo."
            }
            is OfflineAction.FindJobs -> {
                _exploreSection.value = ExploreSection.JOBS
                _selectedTab.value = KairoTab.EXPLORE
                searchJobs(action.query, "All")
                if (action.query.isBlank()) {
                    "Opened Live Worldwide Jobs in Explore."
                } else {
                    "Searching worldwide live jobs for '${action.query}' in Explore."
                }
            }
            is OfflineAction.LearnTopic -> {
                _exploreSection.value = ExploreSection.LEARN
                _selectedTab.value = KairoTab.EXPLORE
                learnTopic(action.topic, speakAfterFetch = currentSettings.voiceReplyEnabled)
                "Looking up '${action.topic}' from the open web in Explore."
            }
            is OfflineAction.FetchNews -> {
                _exploreSection.value = ExploreSection.NEWS
                _selectedTab.value = KairoTab.EXPLORE
                fetchNews(action.topic, action.cryptoReadOnly, speakAfterFetch = currentSettings.voiceReplyEnabled)
                if (action.cryptoReadOnly) {
                    "Fetching live read-only crypto news headlines in Explore."
                } else {
                    "Fetching live '${action.topic}' news headlines in Explore."
                }
            }
            is OfflineAction.ReadBible -> {
                _exploreSection.value = ExploreSection.BIBLE
                _selectedTab.value = KairoTab.EXPLORE
                searchBible(action.passage, action.translationId, speakAfterFetch = currentSettings.voiceReplyEnabled)
                "Opening Bible (${action.translationId.uppercase(Locale.ROOT)}) for ${action.passage}."
            }
            OfflineAction.OpenHealthCare -> {
                preferences.setActivePersona("healthcare")
                _exploreSection.value = ExploreSection.HEALTH
                _selectedTab.value = KairoTab.EXPLORE
                "Opened Health & Wellness Care in Explore and activated the Health Guide specialist."
            }
            is OfflineAction.OpenGraphicStudio -> {
                _studioInitialMode.value = StudioMode.GRAPHICS
                _studioInitialPrompt.value = action.prompt
                _exploreSection.value = ExploreSection.STUDIO
                _selectedTab.value = KairoTab.EXPLORE
                if (action.prompt.isNotBlank()) {
                    generateGraphic(action.prompt, DesignCategoryOption.LOGO, DesignAspectOption.SQUARE)
                    "Opened Graphic Design Studio (watermark-free) and generating '${action.prompt}'."
                } else {
                    "Opened Graphic Design Studio (100% watermark-free)."
                }
            }
            is OfflineAction.OpenWebsiteStudio -> {
                _studioInitialMode.value = StudioMode.WEBSITE
                _studioInitialPrompt.value = action.prompt
                _exploreSection.value = ExploreSection.STUDIO
                _selectedTab.value = KairoTab.EXPLORE
                if (action.prompt.isNotBlank()) {
                    generateWebsite(action.prompt, "Obsidian Dark Luxury")
                    "Opened Website Builder (watermark-free) and building '${action.prompt}'."
                } else {
                    "Opened Website Builder Studio (100% watermark-free)."
                }
            }
            is OfflineAction.VerifyClaim -> {
                _exploreSection.value = ExploreSection.NEWS
                _selectedTab.value = KairoTab.EXPLORE
                verifyClaim(action.claim, speakAfterFetch = currentSettings.voiceReplyEnabled)
                "Verifying '${action.claim}' across live encyclopedia and news sources."
            }
            OfflineAction.SendPreferenceNotification -> {
                sendPreferenceNotificationDigestNow()
            }
            is OfflineAction.SetBatterySaver -> {
                setBatterySaverMode(action.enabled)
                if (action.enabled) {
                    "Battery Saver Mode enabled—background wakeups and auto-mic loop paused to save power."
                } else {
                    "Battery Saver Mode turned off."
                }
            }
            is OfflineAction.SocialMediaDraft -> {
                preferences.setActivePersona("social_media")
                generateSocialDraft(
                    platform = action.platform,
                    isDm = action.isDirectMessage,
                    topic = action.content,
                    recipient = action.recipient
                )
                "Drafting your ${action.platform} ${if (action.isDirectMessage) "message" else "post"} for your explicit review & confirmation."
            }
            OfflineAction.ConfirmPendingSocialAction -> {
                val pending = _pendingSocialDraft.value
                if (pending == null) {
                    "There is no pending social post or message waiting for confirmation right now."
                } else {
                    val result = SocialMediaDispatchManager.dispatchConfirmedSocialAction(getApplication(), pending)
                    _pendingSocialDraft.value = null
                    _socialDispatchStatus.value = result
                    _socialDispatchHistory.value = listOf(
                        SocialDispatchHistoryItem(
                            id = System.currentTimeMillis(),
                            platform = pending.platform,
                            actionType = if (pending.isDirectMessage) "Direct Message" else "Post",
                            recipient = pending.recipient,
                            preview = pending.content.take(120),
                            status = "Confirmed & Dispatched"
                        )
                    ) + _socialDispatchHistory.value.take(14)
                    result
                }
            }
            OfflineAction.OpenSocialHub -> {
                preferences.setActivePersona("social_media")
                _exploreSection.value = ExploreSection.SOCIAL
                _selectedTab.value = KairoTab.EXPLORE
                "Opened Social Media Manager & Analytics in Explore."
            }
            is OfflineAction.CreateTask -> {
                repository.addTask(action.title, category = "Task")
                "Added offline task: \"${action.title}\"."
            }
            is OfflineAction.CreateReminder -> {
                val triggerAt = System.currentTimeMillis() + action.delayMinutes * 60_000L
                val taskId = repository.addTask(
                    title = action.title,
                    dueAtMillis = triggerAt,
                    category = "Reminder"
                )
                ReminderScheduler.scheduleReminder(getApplication(), taskId, action.title, triggerAt)
                repository.addAuditLog("Voice Reminder", action.title)
                "Reminder set for ${action.delayMinutes} minutes from now: \"${action.title}\"."
            }
            is OfflineAction.CreateAlarm -> {
                val alarmDraft = AlarmEntity(
                    hour = action.hour,
                    minute = action.minute,
                    label = action.label,
                    category = action.category,
                    recurringRule = action.recurringRule,
                    soundLabel = "Default Alarm",
                    isEnabled = true
                )
                val alarmId = repository.addAlarm(alarmDraft)
                val nextAt = ReminderScheduler.scheduleAlarm(getApplication(), alarmDraft.copy(id = alarmId))
                repository.updateAlarmStatus(alarmId, enabled = true, nextTriggerMillis = nextAt)
                val formattedTime = ReminderScheduler.formatAlarmTime(action.hour, action.minute)
                repository.addAuditLog("Voice Alarm", "$formattedTime · ${action.label} (${action.recurringRule})")
                "Alarm set for $formattedTime (${action.recurringRule}, ${action.category}): \"${action.label}\"."
            }
            OfflineAction.ListTasks -> {
                val open = repository.getOpenTasks()
                if (open.isEmpty()) {
                    "You have no open tasks or reminders right now."
                } else {
                    "Open tasks:\n" + open.take(8).joinToString("\n") { "• ${it.title}" }
                }
            }
            OfflineAction.LockKairo -> {
                if (currentSettings.ownerVoicePassphrase.isBlank()) {
                    "No owner voice passphrase enrolled yet. Open Hub → Profile & Lock to enroll one."
                } else {
                    preferences.setOwnerVoiceLock(currentSettings.ownerVoicePassphrase, true)
                    _isKairoLocked.value = true
                    "Kairo locked. Speak your owner passphrase to unlock."
                }
            }
            is OfflineAction.VoiceUnlockAttempt -> {
                if (attemptVoiceUnlock(action.spokenPassphrase)) {
                    "Owner voice passphrase verified. Kairo is unlocked."
                } else {
                    mode = MessageMode.SYSTEM_GUARDRAIL
                    "Voice passphrase did not match."
                }
            }
            is OfflineAction.OpenGames -> {
                _selectedGame.value = when (action.gameKey) {
                    "cards" -> ArenaGame.CARDS
                    "wheel" -> ArenaGame.WHEEL
                    else -> ArenaGame.CHESS
                }
                _selectedTab.value = KairoTab.GAMES
                "Opened Kairo Games Arena."
            }
            OfflineAction.RequiresCloudAi -> ""
        }

        repository.addMessage(
            isUser = false,
            text = reply,
            mode = mode,
            personaId = persona.id
        )
        _aiUiState.value = AiUiState.Success(reply)
        speakIfEnabled(reply)
    }

    fun onPictureSaved(confirmationMessage: String) {
        viewModelScope.launch {
            repository.addMessage(
                isUser = false,
                text = confirmationMessage,
                mode = MessageMode.VISION_EYE,
                personaId = "vision_guide"
            )
            if (settings.value.visionAutoSpeak || settings.value.voiceReplyEnabled) {
                voiceIo.speak(confirmationMessage)
            }
        }
    }

    fun triggerEmergencySos() {
        viewModelScope.launch {
            val reply = executeEmergencySosInternal(settings.value)
            repository.addMessage(
                isUser = false,
                text = reply,
                mode = MessageMode.OFFLINE_COMMAND,
                personaId = settings.value.activePersonaId
            )
            _aiUiState.value = AiUiState.Success(reply)
            speakIfEnabled(reply)
        }
    }

    fun consumeSosLocationRequest() {
        _sosLocationRequested.value = false
    }

    private suspend fun executeEmergencySosInternal(currentSettings: KairoSettingsState): String {
        if (!currentSettings.allowLocationSosScope) {
            return "Live Location SOS is turned off in Data Scope settings."
        }
        if (!hasLocationPermission()) {
            _sosLocationRequested.value = true
            return "Location permission is needed to fetch your live coordinates for SOS. Please allow location access."
        }
        val location = deviceManager.fetchBestAvailableLocation()
            ?: return "Unable to get a GPS/network fix right now. Ensure device Location is turned on and try again."
        val contacts = repository.getEmergencyContacts().map { it.phoneNumber }
        return deviceManager.sendLiveSosLocation(
            recipients = contacts,
            latitude = location.latitude,
            longitude = location.longitude
        )
    }

    private suspend fun streamGeminiReply(
        prompt: String,
        persona: AssistantPersona,
        currentSettings: KairoSettingsState
    ) {
        _aiUiState.value = AiUiState.Loading
        val language = PersonaCatalog.findLanguage(
            currentSettings.languageCode,
            currentSettings.customLanguageName
        )
        val accent = PersonaCatalog.findAccent(
            currentSettings.voiceAccentId,
            currentSettings.customAccentName
        )
        val vaultContext = if (currentSettings.allowLocalVaultScope) {
            repository.buildVaultAndMemoryContext()
        } else {
            ""
        }
        val systemPrompt = GeminiAssistantService.buildSystemPrompt(
            personaName = persona.name,
            personaInstructions = persona.systemPrompt,
            languageLabel = language.displayName,
            isAutoLanguage = language.code == "auto",
            vaultContext = vaultContext,
            userProfileContext = currentSettings.buildProfileContext(),
            accentLabel = accent.displayName,
            accentGuidance = accent.cadenceGuidance,
            assistantName = currentSettings.assistantName,
            communicationStyle = currentSettings.communicationStyle
        )

        val history = messages.value.dropLast(1).map {
            ChatHistoryTurn(isUser = it.isUser, text = it.text)
        }

        val replyRowId = repository.addMessage(
            isUser = false,
            text = "…",
            mode = MessageMode.GEMINI_AI,
            personaId = persona.id
        )

        try {
            val rawFullText = geminiService.streamTextResponse(
                userPrompt = prompt,
                history = history,
                systemPrompt = systemPrompt,
                onChunk = { partial ->
                    _aiUiState.value = AiUiState.Streaming(
                        OfflineCommandRouter.sanitizeOutputRespect(partial)
                    )
                }
            )
            val fullText = OfflineCommandRouter.sanitizeOutputRespect(rawFullText)

            if (fullText.isNotBlank()) {
                repository.updateMessage(replyRowId, fullText, MessageMode.GEMINI_AI)
                _aiUiState.value = AiUiState.Success(fullText)
                speakIfEnabled(fullText)
            } else {
                val emptyMsg = "Kairo received an empty response. Please try asking again."
                repository.updateMessage(replyRowId, emptyMsg, MessageMode.GEMINI_AI)
                _aiUiState.value = AiUiState.Error(emptyMsg)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini timed out after fallback", e)
            val errMsg = "Request timed out. Please check your network and try again."
            repository.updateMessage(replyRowId, errMsg, MessageMode.GEMINI_AI)
            _aiUiState.value = AiUiState.Error(errMsg)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini generation failed", e)
            val errMsg = e.localizedMessage ?: "Unable to reach Gemini AI right now."
            repository.updateMessage(replyRowId, errMsg, MessageMode.GEMINI_AI)
            _aiUiState.value = AiUiState.Error(errMsg)
        }
    }

    fun analyzeVisionBitmap(bitmap: Bitmap, readTextMode: Boolean) {
        val currentSettings = settings.value
        if (!currentSettings.allowCameraScope) {
            val blocked = "Camera & Vision access is disabled in Data Scope settings."
            _visionPreviewResult.value = blocked
            _aiUiState.value = AiUiState.Error(blocked)
            if (currentSettings.visionAutoSpeak) voiceIo.speak(blocked)
            return
        }

        if (currentSettings.offlineOnlyMode || !deviceManager.isOnline.value) {
            val offlineMsg = "Vision scene reasoning requires an internet connection. Save Picture and offline device controls remain available."
            _visionPreviewResult.value = offlineMsg
            _aiUiState.value = AiUiState.Error(offlineMsg)
            if (currentSettings.visionAutoSpeak) voiceIo.speak(offlineMsg)
            return
        }

        activeInferenceJob?.cancel()
        activeInferenceJob = viewModelScope.launch {
            _aiUiState.value = AiUiState.Loading
            _visionPreviewResult.value = "Analyzing HD visual frame…"

            val language = PersonaCatalog.findLanguage(
                currentSettings.languageCode,
                currentSettings.customLanguageName
            )
            val accent = PersonaCatalog.findAccent(
                currentSettings.voiceAccentId,
                currentSettings.customAccentName
            )
            val visionPersona = PersonaCatalog.builtInPersonas.first { it.id == "vision_guide" }
            val systemPrompt = GeminiAssistantService.buildSystemPrompt(
                personaName = visionPersona.name,
                personaInstructions = visionPersona.systemPrompt,
                languageLabel = language.displayName,
                isAutoLanguage = language.code == "auto",
                vaultContext = "",
                userProfileContext = currentSettings.buildProfileContext(),
                accentLabel = accent.displayName,
                accentGuidance = accent.cadenceGuidance,
                assistantName = currentSettings.assistantName,
                communicationStyle = currentSettings.communicationStyle
            )

            val taskPrompt = if (readTextMode) {
                "Read all visible text, signs, small print, labels, instructions, or documents in this image verbatim, clearly organized for a blind or low-vision listener. Do not expose or store sensitive card/financial numbers if seen; warn the user if a payment card is in frame."
            } else {
                "Act as clear eyes for a blind user. First state any immediate hazards, obstacles, stairs, or moving objects. Then describe the layout from left to right and key details or text clearly."
            }

            val userLabel = if (readTextMode) "[Vision Eye HD: Read Text & Labels]" else "[Vision Eye HD: Describe Surroundings]"
            repository.addMessage(
                isUser = true,
                text = userLabel,
                mode = MessageMode.VISION_EYE,
                personaId = "vision_guide",
                attachmentSummary = "HD Camera/Photo frame"
            )
            val replyRowId = repository.addMessage(
                isUser = false,
                text = "…",
                mode = MessageMode.VISION_EYE,
                personaId = "vision_guide"
            )

            try {
                val fullText = OfflineCommandRouter.sanitizeOutputRespect(
                    geminiService.streamVisionResponse(
                        bitmap = bitmap,
                        prompt = taskPrompt,
                        systemPrompt = systemPrompt,
                        highDetailForText = readTextMode,
                        onChunk = { partial ->
                            val cleanPartial = OfflineCommandRouter.sanitizeOutputRespect(partial)
                            _aiUiState.value = AiUiState.Streaming(cleanPartial)
                            _visionPreviewResult.value = cleanPartial
                        }
                    )
                )
                if (fullText.isNotBlank()) {
                    repository.updateMessage(replyRowId, fullText, MessageMode.VISION_EYE)
                    _visionPreviewResult.value = fullText
                    _aiUiState.value = AiUiState.Success(fullText)
                    if (currentSettings.visionAutoSpeak || currentSettings.voiceReplyEnabled) {
                        voiceIo.speak(fullText)
                    }
                } else {
                    val emptyMsg = "No description was generated for this frame. Try capturing again with brighter lighting."
                    repository.updateMessage(replyRowId, emptyMsg, MessageMode.VISION_EYE)
                    _visionPreviewResult.value = emptyMsg
                    _aiUiState.value = AiUiState.Error(emptyMsg)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Vision inference timed out", e)
                val msg = "Vision analysis timed out. Please try again."
                repository.updateMessage(replyRowId, msg, MessageMode.VISION_EYE)
                _visionPreviewResult.value = msg
                _aiUiState.value = AiUiState.Error(msg)
                if (currentSettings.visionAutoSpeak) voiceIo.speak(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Vision inference failed", e)
                val msg = e.localizedMessage ?: "Vision analysis failed."
                repository.updateMessage(replyRowId, msg, MessageMode.VISION_EYE)
                _visionPreviewResult.value = msg
                _aiUiState.value = AiUiState.Error(msg)
                if (currentSettings.visionAutoSpeak) voiceIo.speak(msg)
            }
        }
    }

    fun decodeUriToBitmap(uri: Uri): Bitmap? {
        return try {
            val resolver = getApplication<Application>().contentResolver
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(resolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                    decoder.isMutableRequired = true
                }
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(resolver, uri)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode selected photo", e)
            null
        }
    }

    fun importTextDocumentToVault(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val resolver = getApplication<Application>().contentResolver
                val text = resolver.openInputStream(uri)?.use { stream ->
                    BufferedReader(InputStreamReader(stream)).readText()
                }?.take(4000)?.trim().orEmpty()

                if (text.isBlank()) {
                    withContext(Dispatchers.Main) {
                        _aiUiState.value = AiUiState.Error("Selected file was empty or unreadable.")
                    }
                    return@launch
                }

                if (OfflineCommandRouter.isFinancialRecordRequest(text)) {
                    withContext(Dispatchers.Main) {
                        _aiUiState.value = AiUiState.Error(
                            "Document blocked: financial records, cards, and banking data are excluded from Kairo."
                        )
                    }
                    return@launch
                }

                val docTitle = uri.lastPathSegment?.substringAfterLast('/')?.take(48) ?: "Imported Doc"
                repository.addNote(
                    title = docTitle,
                    content = text,
                    category = "Document"
                )
                withContext(Dispatchers.Main) {
                    _aiUiState.value = AiUiState.Success("Imported '$docTitle' into offline Knowledge Vault.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to import document", e)
                withContext(Dispatchers.Main) {
                    _aiUiState.value = AiUiState.Error("Could not read selected file.")
                }
            }
        }
    }

    fun addManualNote(title: String, content: String): String? {
        if (title.isBlank() || content.isBlank()) return "Title and content are required."
        if (OfflineCommandRouter.isFinancialRecordRequest("$title $content")) {
            return "Blocked: financial records and card details cannot be saved."
        }
        viewModelScope.launch {
            repository.addNote(title, content, "Note")
        }
        return null
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch { repository.deleteNote(id) }
    }

    fun addMemoryFact(topic: String, fact: String): String? {
        if (fact.isBlank()) return "Memory fact cannot be empty."
        if (OfflineCommandRouter.isFinancialRecordRequest("$topic $fact")) {
            return "Blocked: financial records cannot be saved in Kairo memory."
        }
        viewModelScope.launch {
            repository.addMemory(topic, fact)
            repository.addAuditLog("Memory Saved", "[$topic] ${fact.take(80)}")
        }
        return null
    }

    fun updateMemoryFact(id: Long, topic: String, fact: String): String? {
        if (fact.isBlank()) return "Memory fact cannot be empty."
        if (OfflineCommandRouter.isFinancialRecordRequest("$topic $fact")) {
            return "Blocked: financial records cannot be saved in Kairo memory."
        }
        viewModelScope.launch {
            repository.updateMemory(id, topic, fact)
            repository.addAuditLog("Memory Corrected", "Updated #$id [$topic]")
        }
        return null
    }

    fun deleteMemoryFact(id: Long) {
        viewModelScope.launch {
            repository.deleteMemory(id)
            repository.addAuditLog("Memory Deleted", "Removed memory #$id")
        }
    }

    fun clearAllMemories() {
        viewModelScope.launch {
            repository.clearAllMemories()
            repository.addAuditLog("Memory Cleared", "All saved personal memories cleared")
        }
    }

    fun addEmergencyContact(name: String, phone: String, relation: String): String? {
        if (name.isBlank() || phone.isBlank()) return "Name and phone number are required."
        viewModelScope.launch {
            repository.addEmergencyContact(name, phone, relation)
        }
        return null
    }

    fun deleteEmergencyContact(id: Long) {
        viewModelScope.launch { repository.deleteEmergencyContact(id) }
    }

    fun playAudioUri(uri: Uri) {
        val label = uri.lastPathSegment?.substringAfterLast('/')?.take(36) ?: "Audio Track"
        mediaManager.playAudioUri(uri, label)
    }

    fun toggleAmbientMusic() {
        if (mediaManager.playbackState.value.isPlaying) {
            mediaManager.stopAllAudio()
        } else {
            mediaManager.playAmbientFocusAudio()
        }
    }

    fun searchVideoStream(query: String) {
        mediaManager.openVideoStreamSearch(query)
    }

    fun cleanStorageCache() {
        mediaManager.clearKairoCacheAndDownloads()
    }

    fun createCustomPersona(name: String, summary: String, instructions: String) {
        if (name.isBlank() || instructions.isBlank()) return
        viewModelScope.launch {
            val id = repository.addCustomPersona(
                name = name,
                roleSummary = summary.ifBlank { "Custom Kairo specialist" },
                systemPrompt = instructions
            )
            preferences.setActivePersona("custom_$id")
        }
    }

    fun deleteCustomPersona(personaId: String) {
        val rawId = personaId.removePrefix("custom_").toLongOrNull() ?: return
        viewModelScope.launch {
            repository.deleteCustomPersona(rawId)
            if (settings.value.activePersonaId == personaId) {
                preferences.setActivePersona("general")
            }
        }
    }

    fun selectPersona(personaId: String) {
        viewModelScope.launch { preferences.setActivePersona(personaId) }
    }

    fun selectLanguage(code: String, customName: String = "") {
        viewModelScope.launch { preferences.setLanguage(code, customName) }
    }

    fun toggleVoiceReply() {
        val next = !settings.value.voiceReplyEnabled
        if (!next) voiceIo.stopSpeaking()
        viewModelScope.launch { preferences.setVoiceReplyEnabled(next) }
    }

    fun setContinuousConversation(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled && settings.value.batterySaverMode) {
                preferences.setBatterySaverMode(false)
            }
            preferences.setContinuousConversation(enabled)
        }
    }

    fun setVisionAutoSpeak(enabled: Boolean) {
        viewModelScope.launch { preferences.setVisionAutoSpeak(enabled) }
    }

    fun setBootReadyEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setBootReadyEnabled(enabled)
            if (enabled) {
                KairoLaunchIntents.postQuickLaunchNotification(getApplication())
            }
        }
    }

    fun setOfflineOnlyMode(enabled: Boolean) {
        viewModelScope.launch { preferences.setOfflineOnlyMode(enabled) }
    }

    fun updateDataScope(
        camera: Boolean? = null,
        mic: Boolean? = null,
        telemetry: Boolean? = null,
        vault: Boolean? = null,
        locationSos: Boolean? = null
    ) {
        viewModelScope.launch {
            preferences.setScope(camera, mic, telemetry, vault, locationSos)
        }
    }

    fun setFlashlight(enabled: Boolean? = null) {
        deviceManager.setFlashlight(enabled)
    }

    fun setVolumePercent(percent: Int) {
        deviceManager.adjustVolume(VolumeDirection.SET_PERCENT, percent)
    }

    fun openSystemPanel(panel: SystemPanel) {
        deviceManager.openSystemPanel(panel)
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearConversation() }
    }

    fun speakMessage(text: String) {
        voiceIo.speak(text)
    }

    fun stopSpeaking() {
        voiceIo.stopSpeaking()
    }

    fun startInAppTimer(seconds: Int, label: String) {
        timerJob?.cancel()
        val safeSeconds = seconds.coerceAtLeast(1)
        _activeTimer.value = ActiveTimerState(label, safeSeconds, safeSeconds)
        timerJob = viewModelScope.launch {
            var remaining = safeSeconds
            while (remaining > 0) {
                delay(1000L)
                remaining -= 1
                _activeTimer.value = ActiveTimerState(label, remaining, safeSeconds)
            }
            _activeTimer.value = null
            val doneMsg = "Timer finished: $label."
            repository.addMessage(
                isUser = false,
                text = doneMsg,
                mode = MessageMode.OFFLINE_COMMAND,
                personaId = settings.value.activePersonaId
            )
            speakIfEnabled(doneMsg)
        }
    }

    fun cancelTimer() {
        timerJob?.cancel()
        _activeTimer.value = null
    }

    private fun speakIfEnabled(text: String) {
        if (settings.value.voiceReplyEnabled) {
            voiceIo.speak(text)
        }
    }

    override fun onCleared() {
        super.onCleared()
        Firebase.auth.removeAuthStateListener(authStateListener)
        cloudSyncJob?.cancel()
        deviceManager.release()
        mediaManager.release()
        voiceIo.release()
    }
}
