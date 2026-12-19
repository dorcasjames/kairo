package com.example.engines

enum class EngineModuleId(val number: Int, val title: String, val role: String) {
    AI_INTELLIGENCE(1, "AI Intelligence Engine", "Gemini streaming, multimodal Vision Eye & reasoning"),
    VOICE_RECOGNITION(2, "Voice Recognition Engine", "Multilingual Speech-to-Text, TTS & accent cadence"),
    OFFLINE_PROCESSING(3, "Offline Processing Engine", "Local command routing, offline calls, cached markets & study packs"),
    DEVICE_INTEGRATION(4, "Device Integration Engine", "Flashlight, media volume, system panels, dialer & contacts"),
    FINANCIAL_INTELLIGENCE(5, "Financial Intelligence Engine", "Crypto & FX live feeds, market charts, watchlists & macro research"),
    EDUCATION(6, "Education Engine", "12-subject personal tutor, quiz grader, flashcards & study plans"),
    CAREER_INTELLIGENCE(7, "Career Intelligence Engine", "Global job discovery, transparent CV match % & application tracker"),
    RESEARCH(8, "Research Engine", "10-domain multi-source verification & structured reports"),
    AUTOMATION(9, "Automation Engine", "Alarms, scheduled reminders, boot recovery & voice shopping cart"),
    PERSONAL_MEMORY(10, "Personal Memory Engine", "Room persistent facts, notes vault & user-controlled editing"),
    SECURITY_AUTH(11, "Security & Authentication Engine", "Native BiometricPrompt (Face/Fingerprint), Voice Lock & audit logs"),
    CROSS_PLATFORM_SYNC(12, "Cross-Platform Sync Engine", "Google Credential Auth, Firestore profile & multi-device links")
}

data class PlatformIntegrationSpec(
    val platformName: String,
    val statusLabel: String,
    val supportedCapabilities: String,
    val osLimitations: String
)

object KairoArchitectureRegistry {
    val modules: List<EngineModuleId> = EngineModuleId.entries

    val platformSpecs: List<PlatformIntegrationSpec> = listOf(
        PlatformIntegrationSpec(
            platformName = "Android 9+ (Phones, Tablets, ChromeOS)",
            statusLabel = "Native APK Active",
            supportedCapabilities = "BiometricPrompt (Face/Fingerprint), CameraX Vision, Flashlight, Volume, 13 System Panels, Contacts & Dialer/SMS Intents, AlarmManager + Reboot Recovery, Offline Cache & Workspace Sync.",
            osLimitations = "Play Creator compliant: omits Accessibility hijacking, Call Log/SMS interception & Notification Listener. System lockscreen cannot be bypassed."
        ),
        PlatformIntegrationSpec(
            platformName = "Apple iOS & iPadOS",
            statusLabel = "Cloud Sync Ready · Native Client Separate",
            supportedCapabilities = "Shares profile, custom identity, memories & device link registry via Firebase. Native iOS client uses Face ID/Touch ID, App Intents, Shortcuts & CallKit.",
            osLimitations = "iOS sandbox restricts third-party Wi-Fi/Bluetooth toggles and silent background app launching outside approved Shortcuts/Intents."
        ),
        PlatformIntegrationSpec(
            platformName = "Desktop (Windows, macOS, Linux)",
            statusLabel = "Android Desktop Adaptive + Cloud Sync",
            supportedCapabilities = "Adaptive NavigationRail & Desktop Inspector run on ChromeOS/Android Desktop. Native desktop builds connect to Firebase for tasks, file automation & terminal workflows.",
            osLimitations = "Standalone .exe/.dmg/.AppImage installers require separate native desktop compilation outside this Android package."
        )
    )
}
