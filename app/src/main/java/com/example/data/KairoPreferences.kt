package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AccentColorOption
import com.example.ui.theme.AnimationPreferenceOption
import com.example.ui.theme.BackgroundStyleOption
import com.example.ui.theme.TextSizeOption
import com.example.ui.theme.ThemeModeOption
import com.example.ui.theme.UiDensityOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.kairoDataStore: DataStore<Preferences> by preferencesDataStore(name = "kairo_settings")

data class KairoSettingsState(
    val assistantName: String = "Kairo",
    val customGreeting: String = "",
    val communicationStyle: String = "Balanced",
    val themeMode: ThemeModeOption = ThemeModeOption.DARK,
    val accentColor: AccentColorOption = AccentColorOption.CYAN,
    val backgroundStyle: BackgroundStyleOption = BackgroundStyleOption.MIDNIGHT_NAVY,
    val textSize: TextSizeOption = TextSizeOption.STANDARD,
    val animationPreference: AnimationPreferenceOption = AnimationPreferenceOption.FULL,
    val uiDensity: UiDensityOption = UiDensityOption.COMFORTABLE,
    val languageCode: String = "auto",
    val customLanguageName: String = "",
    val voiceAccentId: String = "auto",
    val customAccentName: String = "",
    val ttsVoiceName: String = "",
    val voiceRate: Float = 1.04f,
    val voicePitch: Float = 1.0f,
    val activePersonaId: String = "general",
    val voiceReplyEnabled: Boolean = true,
    val continuousConversation: Boolean = false,
    val visionAutoSpeak: Boolean = true,
    val bootReadyEnabled: Boolean = true,
    val backgroundServiceEnabled: Boolean = false,
    val offlineOnlyMode: Boolean = false,
    val ownerVoicePassphrase: String = "",
    val ownerVoiceLockEnabled: Boolean = false,
    val hasAcceptedTerms: Boolean = false,
    val batterySaverMode: Boolean = true,
    val hasCompletedSignUp: Boolean = false,
    val userName: String = "",
    val userEmail: String = "",
    val userOccupation: String = "",
    val userCareerFocus: String = "",
    val userNeeds: List<String> = emptyList(),
    val userHobbies: List<String> = emptyList(),
    val allowCameraScope: Boolean = true,
    val allowMicScope: Boolean = true,
    val allowDeviceTelemetryScope: Boolean = true,
    val allowLocalVaultScope: Boolean = true,
    val allowLocationSosScope: Boolean = true,
    val preferredNewsTopics: List<String> = listOf("technology", "cybersecurity"),
    val preferenceNotificationsEnabled: Boolean = false,
    val connectedSocialPlatforms: List<String> = listOf("LinkedIn", "Instagram", "X (Twitter)", "WhatsApp"),
    val biometricAuthEnabled: Boolean = false,
    val userSkillsCv: String = "",
    val lastDialedNumber: String = "",
    val lastDialedName: String = "",
    val cachedMarketSnapshotJson: String = ""
) {
    val allowFinancialRecordsScope: Boolean = false

    fun buildProfileContext(): String {
        if (userName.isBlank() && userOccupation.isBlank() && userCareerFocus.isBlank() &&
            userNeeds.isEmpty() && userHobbies.isEmpty()
        ) {
            return ""
        }
        return buildString {
            if (userName.isNotBlank()) appendLine("- Name: $userName")
            if (userOccupation.isNotBlank()) appendLine("- Role / What they do: $userOccupation")
            if (userCareerFocus.isNotBlank()) appendLine("- Career Goal: $userCareerFocus")
            if (userNeeds.isNotEmpty()) appendLine("- Key Needs: ${userNeeds.joinToString(", ")}")
            if (userHobbies.isNotEmpty()) appendLine("- Hobbies & Interests: ${userHobbies.joinToString(", ")}")
        }.trim()
    }
}

class KairoPreferences(private val context: Context) {

    private object Keys {
        val ASSISTANT_NAME = stringPreferencesKey("assistant_name")
        val CUSTOM_GREETING = stringPreferencesKey("custom_greeting")
        val COMMUNICATION_STYLE = stringPreferencesKey("communication_style")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val BACKGROUND_STYLE = stringPreferencesKey("background_style")
        val TEXT_SIZE = stringPreferencesKey("text_size")
        val ANIMATION_PREF = stringPreferencesKey("animation_pref")
        val UI_DENSITY = stringPreferencesKey("ui_density")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val CUSTOM_LANGUAGE_NAME = stringPreferencesKey("custom_language_name")
        val VOICE_ACCENT_ID = stringPreferencesKey("voice_accent_id")
        val CUSTOM_ACCENT_NAME = stringPreferencesKey("custom_accent_name")
        val TTS_VOICE_NAME = stringPreferencesKey("tts_voice_name")
        val VOICE_RATE = floatPreferencesKey("voice_rate")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val ACTIVE_PERSONA_ID = stringPreferencesKey("active_persona_id")
        val VOICE_REPLY_ENABLED = booleanPreferencesKey("voice_reply_enabled")
        val CONTINUOUS_CONVERSATION = booleanPreferencesKey("continuous_conversation")
        val VISION_AUTO_SPEAK = booleanPreferencesKey("vision_auto_speak")
        val BOOT_READY_ENABLED = booleanPreferencesKey("boot_ready_enabled")
        val BACKGROUND_SERVICE_ENABLED = booleanPreferencesKey("background_service_enabled")
        val OFFLINE_ONLY_MODE = booleanPreferencesKey("offline_only_mode")
        val OWNER_VOICE_PASSPHRASE = stringPreferencesKey("owner_voice_passphrase")
        val OWNER_VOICE_LOCK_ENABLED = booleanPreferencesKey("owner_voice_lock_enabled")
        val HAS_ACCEPTED_TERMS = booleanPreferencesKey("has_accepted_terms")
        val BATTERY_SAVER_MODE = booleanPreferencesKey("battery_saver_mode")
        val HAS_COMPLETED_SIGN_UP = booleanPreferencesKey("has_completed_sign_up")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_OCCUPATION = stringPreferencesKey("user_occupation")
        val USER_CAREER_FOCUS = stringPreferencesKey("user_career_focus")
        val USER_NEEDS = stringPreferencesKey("user_needs")
        val USER_HOBBIES = stringPreferencesKey("user_hobbies")
        val ALLOW_CAMERA_SCOPE = booleanPreferencesKey("allow_camera_scope")
        val ALLOW_MIC_SCOPE = booleanPreferencesKey("allow_mic_scope")
        val ALLOW_DEVICE_TELEMETRY_SCOPE = booleanPreferencesKey("allow_device_telemetry_scope")
        val ALLOW_LOCAL_VAULT_SCOPE = booleanPreferencesKey("allow_local_vault_scope")
        val ALLOW_LOCATION_SOS_SCOPE = booleanPreferencesKey("allow_location_sos_scope")
        val PREFERRED_NEWS_TOPICS = stringPreferencesKey("preferred_news_topics")
        val PREFERENCE_NOTIFICATIONS_ENABLED = booleanPreferencesKey("preference_notifications_enabled")
        val CONNECTED_SOCIAL_PLATFORMS = stringPreferencesKey("connected_social_platforms")
        val BIOMETRIC_AUTH_ENABLED = booleanPreferencesKey("biometric_auth_enabled")
        val USER_SKILLS_CV = stringPreferencesKey("user_skills_cv")
        val LAST_DIALED_NUMBER = stringPreferencesKey("last_dialed_number")
        val LAST_DIALED_NAME = stringPreferencesKey("last_dialed_name")
        val CACHED_MARKET_SNAPSHOT_JSON = stringPreferencesKey("cached_market_snapshot_json")
    }

    val settingsFlow: Flow<KairoSettingsState> = context.kairoDataStore.data.map { prefs ->
        KairoSettingsState(
            assistantName = prefs[Keys.ASSISTANT_NAME]?.ifBlank { "Kairo" } ?: "Kairo",
            customGreeting = prefs[Keys.CUSTOM_GREETING] ?: "",
            communicationStyle = prefs[Keys.COMMUNICATION_STYLE] ?: "Balanced",
            themeMode = enumOrDefault(prefs[Keys.THEME_MODE], ThemeModeOption.DARK),
            accentColor = enumOrDefault(prefs[Keys.ACCENT_COLOR], AccentColorOption.CYAN),
            backgroundStyle = enumOrDefault(prefs[Keys.BACKGROUND_STYLE], BackgroundStyleOption.MIDNIGHT_NAVY),
            textSize = enumOrDefault(prefs[Keys.TEXT_SIZE], TextSizeOption.STANDARD),
            animationPreference = enumOrDefault(prefs[Keys.ANIMATION_PREF], AnimationPreferenceOption.FULL),
            uiDensity = enumOrDefault(prefs[Keys.UI_DENSITY], UiDensityOption.COMFORTABLE),
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "auto",
            customLanguageName = prefs[Keys.CUSTOM_LANGUAGE_NAME] ?: "",
            voiceAccentId = prefs[Keys.VOICE_ACCENT_ID] ?: "auto",
            customAccentName = prefs[Keys.CUSTOM_ACCENT_NAME] ?: "",
            ttsVoiceName = prefs[Keys.TTS_VOICE_NAME] ?: "",
            voiceRate = (prefs[Keys.VOICE_RATE] ?: 1.04f).coerceIn(0.75f, 1.5f),
            voicePitch = (prefs[Keys.VOICE_PITCH] ?: 1.0f).coerceIn(0.75f, 1.3f),
            activePersonaId = prefs[Keys.ACTIVE_PERSONA_ID] ?: "general",
            voiceReplyEnabled = prefs[Keys.VOICE_REPLY_ENABLED] ?: true,
            continuousConversation = prefs[Keys.CONTINUOUS_CONVERSATION] ?: false,
            visionAutoSpeak = prefs[Keys.VISION_AUTO_SPEAK] ?: true,
            bootReadyEnabled = prefs[Keys.BOOT_READY_ENABLED] ?: true,
            backgroundServiceEnabled = prefs[Keys.BACKGROUND_SERVICE_ENABLED] ?: false,
            offlineOnlyMode = prefs[Keys.OFFLINE_ONLY_MODE] ?: false,
            ownerVoicePassphrase = prefs[Keys.OWNER_VOICE_PASSPHRASE] ?: "",
            ownerVoiceLockEnabled = prefs[Keys.OWNER_VOICE_LOCK_ENABLED] ?: false,
            hasAcceptedTerms = prefs[Keys.HAS_ACCEPTED_TERMS] ?: false,
            batterySaverMode = prefs[Keys.BATTERY_SAVER_MODE] ?: true,
            hasCompletedSignUp = prefs[Keys.HAS_COMPLETED_SIGN_UP] ?: false,
            userName = prefs[Keys.USER_NAME] ?: "",
            userEmail = prefs[Keys.USER_EMAIL] ?: "",
            userOccupation = prefs[Keys.USER_OCCUPATION] ?: "",
            userCareerFocus = prefs[Keys.USER_CAREER_FOCUS] ?: "",
            userNeeds = decodeList(prefs[Keys.USER_NEEDS]),
            userHobbies = decodeList(prefs[Keys.USER_HOBBIES]),
            allowCameraScope = prefs[Keys.ALLOW_CAMERA_SCOPE] ?: true,
            allowMicScope = prefs[Keys.ALLOW_MIC_SCOPE] ?: true,
            allowDeviceTelemetryScope = prefs[Keys.ALLOW_DEVICE_TELEMETRY_SCOPE] ?: true,
            allowLocalVaultScope = prefs[Keys.ALLOW_LOCAL_VAULT_SCOPE] ?: true,
            allowLocationSosScope = prefs[Keys.ALLOW_LOCATION_SOS_SCOPE] ?: true,
            preferredNewsTopics = decodeList(prefs[Keys.PREFERRED_NEWS_TOPICS])
                .ifEmpty { listOf("technology", "cybersecurity") },
            preferenceNotificationsEnabled = prefs[Keys.PREFERENCE_NOTIFICATIONS_ENABLED] ?: false,
            connectedSocialPlatforms = decodeList(prefs[Keys.CONNECTED_SOCIAL_PLATFORMS])
                .ifEmpty { listOf("LinkedIn", "Instagram", "X (Twitter)", "WhatsApp") },
            biometricAuthEnabled = prefs[Keys.BIOMETRIC_AUTH_ENABLED] ?: false,
            userSkillsCv = prefs[Keys.USER_SKILLS_CV] ?: "",
            lastDialedNumber = prefs[Keys.LAST_DIALED_NUMBER] ?: "",
            lastDialedName = prefs[Keys.LAST_DIALED_NAME] ?: "",
            cachedMarketSnapshotJson = prefs[Keys.CACHED_MARKET_SNAPSHOT_JSON] ?: ""
        )
    }

    suspend fun isBootReadyEnabled(): Boolean {
        return context.kairoDataStore.data.map { it[Keys.BOOT_READY_ENABLED] ?: true }.first()
    }

    suspend fun setAssistantIdentity(name: String, greeting: String, style: String) {
        context.kairoDataStore.edit { prefs ->
            prefs[Keys.ASSISTANT_NAME] = name.trim().ifBlank { "Kairo" }.take(32)
            prefs[Keys.CUSTOM_GREETING] = greeting.trim().take(140)
            prefs[Keys.COMMUNICATION_STYLE] = style.trim().ifBlank { "Balanced" }
        }
    }

    suspend fun setAppearance(
        themeMode: ThemeModeOption? = null,
        accentColor: AccentColorOption? = null,
        backgroundStyle: BackgroundStyleOption? = null,
        textSize: TextSizeOption? = null,
        animationPreference: AnimationPreferenceOption? = null,
        uiDensity: UiDensityOption? = null
    ) {
        context.kairoDataStore.edit { prefs ->
            themeMode?.let { prefs[Keys.THEME_MODE] = it.name }
            accentColor?.let { prefs[Keys.ACCENT_COLOR] = it.name }
            backgroundStyle?.let { prefs[Keys.BACKGROUND_STYLE] = it.name }
            textSize?.let { prefs[Keys.TEXT_SIZE] = it.name }
            animationPreference?.let { prefs[Keys.ANIMATION_PREF] = it.name }
            uiDensity?.let { prefs[Keys.UI_DENSITY] = it.name }
        }
    }

    suspend fun setLanguage(code: String, customName: String = "") {
        context.kairoDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = code
            prefs[Keys.CUSTOM_LANGUAGE_NAME] = customName
        }
    }

    suspend fun setVoiceAccent(accentId: String, customAccentName: String = "") {
        context.kairoDataStore.edit { prefs ->
            prefs[Keys.VOICE_ACCENT_ID] = accentId
            prefs[Keys.CUSTOM_ACCENT_NAME] = customAccentName
            prefs[Keys.TTS_VOICE_NAME] = ""
        }
    }

    suspend fun setTtsVoiceName(voiceName: String) {
        context.kairoDataStore.edit { it[Keys.TTS_VOICE_NAME] = voiceName }
    }

    suspend fun setVoiceTuning(rate: Float, pitch: Float) {
        context.kairoDataStore.edit { prefs ->
            prefs[Keys.VOICE_RATE] = rate.coerceIn(0.75f, 1.5f)
            prefs[Keys.VOICE_PITCH] = pitch.coerceIn(0.75f, 1.3f)
        }
    }

    suspend fun setActivePersona(personaId: String) {
        context.kairoDataStore.edit { it[Keys.ACTIVE_PERSONA_ID] = personaId }
    }

    suspend fun setVoiceReplyEnabled(enabled: Boolean) {
        context.kairoDataStore.edit { it[Keys.VOICE_REPLY_ENABLED] = enabled }
    }

    suspend fun setContinuousConversation(enabled: Boolean) {
        context.kairoDataStore.edit { it[Keys.CONTINUOUS_CONVERSATION] = enabled }
    }

    suspend fun setVisionAutoSpeak(enabled: Boolean) {
        context.kairoDataStore.edit { it[Keys.VISION_AUTO_SPEAK] = enabled }
    }

    suspend fun setBootReadyEnabled(enabled: Boolean) {
        context.kairoDataStore.edit { it[Keys.BOOT_READY_ENABLED] = enabled }
    }

    suspend fun setBackgroundServiceEnabled(enabled: Boolean) {
        context.kairoDataStore.edit { it[Keys.BACKGROUND_SERVICE_ENABLED] = enabled }
    }

    suspend fun setOfflineOnlyMode(enabled: Boolean) {
        context.kairoDataStore.edit { it[Keys.OFFLINE_ONLY_MODE] = enabled }
    }

    suspend fun setOwnerVoiceLock(passphrase: String, enabled: Boolean) {
        context.kairoDataStore.edit { prefs ->
            prefs[Keys.OWNER_VOICE_PASSPHRASE] = passphrase.trim()
            prefs[Keys.OWNER_VOICE_LOCK_ENABLED] = enabled
        }
    }

    suspend fun saveUserProfile(
        completedSignUp: Boolean,
        name: String,
        email: String,
        occupation: String,
        careerFocus: String,
        needs: List<String>,
        hobbies: List<String>,
        recommendedPersonaId: String
    ) {
        context.kairoDataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_SIGN_UP] = completedSignUp
            prefs[Keys.USER_NAME] = name.trim()
            prefs[Keys.USER_EMAIL] = email.trim()
            prefs[Keys.USER_OCCUPATION] = occupation.trim()
            prefs[Keys.USER_CAREER_FOCUS] = careerFocus.trim()
            prefs[Keys.USER_NEEDS] = encodeList(needs)
            prefs[Keys.USER_HOBBIES] = encodeList(hobbies)
            prefs[Keys.ACTIVE_PERSONA_ID] = recommendedPersonaId
        }
    }

    suspend fun markSignUpSkipped() {
        context.kairoDataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_SIGN_UP] = true
        }
    }

    suspend fun setScope(
        camera: Boolean? = null,
        mic: Boolean? = null,
        telemetry: Boolean? = null,
        vault: Boolean? = null,
        locationSos: Boolean? = null
    ) {
        context.kairoDataStore.edit { prefs ->
            camera?.let { prefs[Keys.ALLOW_CAMERA_SCOPE] = it }
            mic?.let { prefs[Keys.ALLOW_MIC_SCOPE] = it }
            telemetry?.let { prefs[Keys.ALLOW_DEVICE_TELEMETRY_SCOPE] = it }
            vault?.let { prefs[Keys.ALLOW_LOCAL_VAULT_SCOPE] = it }
            locationSos?.let { prefs[Keys.ALLOW_LOCATION_SOS_SCOPE] = it }
        }
    }

    suspend fun setTermsAccepted(accepted: Boolean) {
        context.kairoDataStore.edit { it[Keys.HAS_ACCEPTED_TERMS] = accepted }
    }

    suspend fun setBatterySaverMode(enabled: Boolean) {
        context.kairoDataStore.edit { prefs ->
            prefs[Keys.BATTERY_SAVER_MODE] = enabled
            if (enabled) {
                prefs[Keys.CONTINUOUS_CONVERSATION] = false
            }
        }
    }

    suspend fun setPreferredNewsTopics(topics: List<String>) {
        context.kairoDataStore.edit { prefs ->
            prefs[Keys.PREFERRED_NEWS_TOPICS] = encodeList(topics.ifEmpty { listOf("technology") })
        }
    }

    suspend fun setPreferenceNotificationsEnabled(enabled: Boolean) {
        context.kairoDataStore.edit { it[Keys.PREFERENCE_NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setConnectedSocialPlatforms(platforms: List<String>) {
        context.kairoDataStore.edit { it[Keys.CONNECTED_SOCIAL_PLATFORMS] = encodeList(platforms) }
    }

    suspend fun setBiometricAuthEnabled(enabled: Boolean) {
        context.kairoDataStore.edit { it[Keys.BIOMETRIC_AUTH_ENABLED] = enabled }
    }

    suspend fun setUserSkillsCv(skillsCv: String) {
        context.kairoDataStore.edit { it[Keys.USER_SKILLS_CV] = skillsCv.trim().take(2500) }
    }

    suspend fun setLastDialed(number: String, name: String) {
        context.kairoDataStore.edit { prefs ->
            prefs[Keys.LAST_DIALED_NUMBER] = number.trim()
            prefs[Keys.LAST_DIALED_NAME] = name.trim()
        }
    }

    suspend fun setCachedMarketSnapshotJson(json: String) {
        context.kairoDataStore.edit { it[Keys.CACHED_MARKET_SNAPSHOT_JSON] = json }
    }

    suspend fun resetAllForAccountDeletion() {
        context.kairoDataStore.edit { prefs ->
            prefs.clear()
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }

    private fun encodeList(items: List<String>): String =
        items.map { it.replace("|", " ").trim() }.filter { it.isNotBlank() }.joinToString("|")

    private fun decodeList(raw: String?): List<String> =
        raw.orEmpty().split("|").map { it.trim() }.filter { it.isNotBlank() }
}
