package com.example.device

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

sealed interface OfflineAction {
    data class RespondOnly(val reply: String) : OfflineAction
    data class FinancialBlocked(val reply: String) : OfflineAction
    data class DerogatoryBlocked(val reply: String) : OfflineAction
    data class SetFlashlight(val enabled: Boolean?) : OfflineAction
    data class AdjustVolume(val direction: VolumeDirection, val percent: Int? = null) : OfflineAction
    data object QueryBattery : OfflineAction
    data class OpenSystemPanel(val panel: SystemPanel) : OfflineAction
    data class StartTimer(val durationSeconds: Int, val label: String) : OfflineAction
    data class DialNumber(val phoneNumber: String) : OfflineAction
    data class ComposeSms(val recipient: String, val body: String) : OfflineAction
    data object OpenMessages : OfflineAction
    data object TriggerEmergencySos : OfflineAction
    data class ControlMusic(val command: MusicCommand, val query: String = "") : OfflineAction
    data class VideoCommand(val queryOrUrl: String, val isDirectDownload: Boolean) : OfflineAction
    data object CleanAppCache : OfflineAction
    data class SaveNote(val title: String, val content: String) : OfflineAction
    data object ListNotes : OfflineAction
    data class SaveMemory(val topic: String, val fact: String) : OfflineAction
    data object ListMemories : OfflineAction
    data class SwitchPersona(val personaId: String, val personaLabel: String) : OfflineAction
    data class SwitchLanguage(val languageCode: String, val languageName: String) : OfflineAction
    data object OpenVisionEye : OfflineAction
    data object TakePicture : OfflineAction
    data class FindJobs(val query: String) : OfflineAction
    data class LearnTopic(val topic: String) : OfflineAction
    data class FetchNews(val topic: String, val cryptoReadOnly: Boolean) : OfflineAction
    data class CreateTask(val title: String) : OfflineAction
    data class CreateReminder(val title: String, val delayMinutes: Int) : OfflineAction
    data class CreateAlarm(
        val hour: Int,
        val minute: Int,
        val label: String,
        val recurringRule: String,
        val category: String
    ) : OfflineAction
    data object ListTasks : OfflineAction
    data class VoiceUnlockAttempt(val spokenPassphrase: String) : OfflineAction
    data object LockKairo : OfflineAction
    data class OpenGames(val gameKey: String = "chess") : OfflineAction
    data class ReadBible(val passage: String, val translationId: String = "web") : OfflineAction
    data object OpenHealthCare : OfflineAction
    data class OpenGraphicStudio(val prompt: String) : OfflineAction
    data class OpenWebsiteStudio(val prompt: String) : OfflineAction
    data class VerifyClaim(val claim: String) : OfflineAction
    data object SendPreferenceNotification : OfflineAction
    data class SetBatterySaver(val enabled: Boolean) : OfflineAction
    data class SwitchAccent(val accentId: String, val accentLabel: String) : OfflineAction
    data class SocialMediaDraft(
        val platform: String,
        val isDirectMessage: Boolean,
        val recipient: String,
        val content: String
    ) : OfflineAction
    data object ConfirmPendingSocialAction : OfflineAction
    data object OpenSocialHub : OfflineAction
    data object RequiresCloudAi : OfflineAction
}

enum class MusicCommand {
    PLAY_AMBIENT,
    PAUSE_OR_RESUME,
    STOP,
    SEARCH_EXTERNAL
}

enum class VolumeDirection {
    UP,
    DOWN,
    MUTE,
    SET_PERCENT
}

enum class SystemPanel {
    MAIN_SETTINGS,
    WIFI,
    MOBILE_DATA,
    BLUETOOTH,
    DISPLAY,
    SOUND,
    BATTERY,
    LOCATION,
    ACCESSIBILITY,
    LANGUAGE_INPUT,
    TTS_SETTINGS,
    APP_PERMISSIONS,
    ALARM
}

object OfflineCommandRouter {

    private val CARD_NUMBER_REGEX = Regex("\\b(?:\\d[ -]*?){13,19}\\b")
    private val FINANCIAL_KEYWORDS = listOf(
        "bank account",
        "routing number",
        "iban",
        "swift code",
        "credit card",
        "debit card",
        "cvv",
        "cvc",
        "atm pin",
        "card pin",
        "wire transfer",
        "send money",
        "bank balance",
        "check my bank",
        "financial record",
        "tax return",
        "social security",
        "seed phrase",
        "wallet private key",
        "crypto wallet"
    )

    private val DEROGATORY_WORDS = listOf(
        "idiot",
        "moron",
        "stupid",
        "dumbass",
        "loser",
        "worthless",
        "trash",
        "pathetic",
        "shut up",
        "scumbag",
        "bastard",
        "bitch",
        "fuck",
        "shit",
        "asshole",
        "retard",
        "slur"
    )

    private val TIME_MINUTES_REGEX = Regex("(\\d+)\\s*(?:min|minute|minutes)\\b")
    private val TIME_SECONDS_REGEX = Regex("(\\d+)\\s*(?:sec|second|seconds|s)\\b")
    private val TIME_HOURS_REGEX = Regex("(\\d+)\\s*(?:hr|hour|hours)\\b")
    private val PERCENT_REGEX = Regex("(\\d{1,3})\\s*%")
    private val PERCENT_OF_REGEX = Regex("(\\d+(?:\\.\\d+)?)\\s*%\\s*of\\s*(\\d+(?:\\.\\d+)?)")
    private val BINARY_MATH_REGEX = Regex("^\\s*(-?\\d+(?:\\.\\d+)?)\\s*([+\\-*/x×÷])\\s*(-?\\d+(?:\\.\\d+)?)\\s*\\??\\s*$")
    private val UNIT_CONVERSION_REGEX = Regex(
        "(?:convert\\s+)?(\\d+(?:\\.\\d+)?)\\s*(miles?|mi|km|kilometers?|kg|kilograms?|lbs?|pounds?|c|celsius|f|fahrenheit)\\s+(?:to|in)\\s+(miles?|mi|km|kilometers?|kg|kilograms?|lbs?|pounds?|c|celsius|f|fahrenheit)"
    )

    fun isFinancialRecordRequest(input: String): Boolean {
        val lower = input.lowercase(Locale.ROOT)
        if (CARD_NUMBER_REGEX.containsMatchIn(lower) &&
            (lower.contains("card") || lower.contains("visa") || lower.contains("mastercard") || lower.contains("pay"))
        ) {
            return true
        }
        return FINANCIAL_KEYWORDS.any { keyword -> lower.contains(keyword) }
    }

    fun containsDerogatoryLanguage(input: String): Boolean {
        val padded = " ${input.lowercase(Locale.ROOT)} "
        return DEROGATORY_WORDS.any { word ->
            Regex("\\b${Regex.escape(word)}\\b").containsMatchIn(padded)
        }
    }

    fun sanitizeOutputRespect(text: String): String {
        var cleaned = text
        for (word in DEROGATORY_WORDS) {
            val regex = Regex("\\b${Regex.escape(word)}\\b", RegexOption.IGNORE_CASE)
            cleaned = cleaned.replace(regex, "[respectful]")
        }
        return cleaned
    }

    fun stripAssistantWakeName(rawInput: String, assistantName: String): String {
        val trimmed = rawInput.trim()
        val safeName = assistantName.trim().ifBlank { "Kairo" }
        val patterns = listOf(
            Regex("^(?:hey|ok|hi|hello|yo)\\s+${Regex.escape(safeName)}[,:\\s]+", RegexOption.IGNORE_CASE),
            Regex("^${Regex.escape(safeName)}[,:\\s]+", RegexOption.IGNORE_CASE)
        )
        for (regex in patterns) {
            if (regex.containsMatchIn(trimmed)) {
                return trimmed.replaceFirst(regex, "").trim()
            }
        }
        return trimmed
    }

    fun route(rawInput: String, assistantName: String = "Kairo"): OfflineAction {
        val input = stripAssistantWakeName(rawInput, assistantName)
        if (input.isEmpty()) {
            return OfflineAction.RespondOnly("Yes, I'm listening—how can I help?")
        }

        if (isFinancialRecordRequest(input)) {
            return OfflineAction.FinancialBlocked(
                "Financial records, banking credentials, card numbers, and crypto wallets are permanently excluded from Kairo for your privacy and security."
            )
        }

        if (containsDerogatoryLanguage(input)) {
            return OfflineAction.DerogatoryBlocked(
                "I keep our conversation respectful and avoid derogatory language. Let's rephrase that constructively—how can I help?"
            )
        }

        val lower = input.lowercase(Locale.ROOT)

        // Emergency SOS Live Location
        if (lower == "sos" || lower == "emergency" || lower.contains("send my location") ||
            lower.contains("share my location") || lower.contains("live location") ||
            lower.contains("send sos") || lower.contains("emergency contact")
        ) {
            return OfflineAction.TriggerEmergencySos
        }

        // Take picture / Vision Eye shortcuts
        if (lower.contains("take a picture") || lower.contains("take picture") ||
            lower.contains("take photo") || lower.contains("take a photo") ||
            lower.contains("capture photo") || lower.contains("save picture")
        ) {
            return OfflineAction.TakePicture
        }
        if (lower.contains("open vision") || lower.contains("be my eyes") ||
            lower.contains("what is in front of me") || lower.contains("describe my surroundings") ||
            lower.contains("camera eye")
        ) {
            return OfflineAction.OpenVisionEye
        }

        // Owner voice lock / unlock (in-app protected sections)
        if (lower == "lock kairo" || lower == "lock app" || lower == "enable voice lock") {
            return OfflineAction.LockKairo
        }
        if (lower.startsWith("unlock with ") || lower.startsWith("unlock kairo ") || lower.startsWith("voice unlock ")) {
            val phrase = input
                .removePrefixIgnoreCase("unlock with ")
                .removePrefixIgnoreCase("unlock kairo ")
                .removePrefixIgnoreCase("voice unlock ")
                .trim()
            if (phrase.isNotBlank()) {
                return OfflineAction.VoiceUnlockAttempt(phrase)
            }
        }

        // Live Worldwide Jobs search
        if (lower.startsWith("find jobs") || lower.startsWith("search jobs") ||
            lower.startsWith("find job") || lower.startsWith("live jobs") ||
            lower.startsWith("job search")
        ) {
            val query = input
                .removePrefixIgnoreCase("find jobs in ")
                .removePrefixIgnoreCase("find jobs for ")
                .removePrefixIgnoreCase("find jobs ")
                .removePrefixIgnoreCase("search jobs for ")
                .removePrefixIgnoreCase("search jobs ")
                .removePrefixIgnoreCase("find job ")
                .removePrefixIgnoreCase("live jobs ")
                .removePrefixIgnoreCase("job search ")
                .trim()
            return OfflineAction.FindJobs(query)
        }

        // Live Learn Anything via Internet
        if (lower.startsWith("learn about ") || lower.startsWith("learn ") ||
            lower.startsWith("look up ") || lower.startsWith("wiki ")
        ) {
            val topic = input
                .removePrefixIgnoreCase("learn about ")
                .removePrefixIgnoreCase("learn ")
                .removePrefixIgnoreCase("look up ")
                .removePrefixIgnoreCase("wiki ")
                .trim()
            if (topic.isNotBlank()) {
                return OfflineAction.LearnTopic(topic)
            }
        }

        // Live Crypto & World News (read-only informational headlines)
        if (lower.contains("crypto news") || lower.contains("cryptocurrency news") ||
            lower.contains("bitcoin news") || lower == "crypto"
        ) {
            return OfflineAction.FetchNews(topic = "crypto", cryptoReadOnly = true)
        }
        if (lower == "news" || lower == "latest news" || lower == "world news" ||
            lower == "tech news" || lower.startsWith("news about ")
        ) {
            val topic = when {
                lower.startsWith("news about ") -> input.removePrefixIgnoreCase("news about ").trim()
                    .ifBlank { "world technology" }
                lower.contains("tech") -> "technology"
                else -> "world technology"
            }
            return OfflineAction.FetchNews(topic = topic, cryptoReadOnly = false)
        }

        // Bible versions lookup
        if (lower == "bible" || lower == "open bible" || lower.startsWith("read bible ") ||
            lower.startsWith("bible ") || lower.startsWith("verse ")
        ) {
            val passage = input
                .removePrefixIgnoreCase("read bible ")
                .removePrefixIgnoreCase("bible ")
                .removePrefixIgnoreCase("verse ")
                .trim()
                .ifBlank { "John 3:16" }
            val version = when {
                lower.contains("kjv") -> "kjv"
                lower.contains("bbe") -> "bbe"
                lower.contains("almeida") -> "almeida"
                else -> "web"
            }
            return OfflineAction.ReadBible(
                passage = passage.replace(Regex("\\b(kjv|web|bbe|almeida)\\b", RegexOption.IGNORE_CASE), "").trim()
                    .ifBlank { "John 3:16" },
                translationId = version
            )
        }

        // Health Care guide shortcut
        if (lower == "health care" || lower == "healthcare" || lower == "open health care" ||
            lower == "first aid" || lower == "medical guide"
        ) {
            return OfflineAction.OpenHealthCare
        }

        // Graphic Design & Website Builder (Watermark-free Studio)
        if (lower.startsWith("graphic design ") || lower.startsWith("design logo ") ||
            lower.startsWith("design poster ") || lower.startsWith("create poster ") ||
            lower.startsWith("generate image ") || lower == "graphic design" || lower == "design studio"
        ) {
            val prompt = input
                .removePrefixIgnoreCase("graphic design ")
                .removePrefixIgnoreCase("design logo ")
                .removePrefixIgnoreCase("design poster ")
                .removePrefixIgnoreCase("create poster ")
                .removePrefixIgnoreCase("generate image ")
                .trim()
                .let { if (it.equals("graphic design", true) || it.equals("design studio", true)) "" else it }
            return OfflineAction.OpenGraphicStudio(prompt)
        }
        if (lower.startsWith("build website ") || lower.startsWith("create website ") ||
            lower.startsWith("design website ") || lower.startsWith("make a website ") ||
            lower == "build website" || lower == "website builder"
        ) {
            val prompt = input
                .removePrefixIgnoreCase("build website ")
                .removePrefixIgnoreCase("create website ")
                .removePrefixIgnoreCase("design website ")
                .removePrefixIgnoreCase("make a website ")
                .trim()
                .let { if (it.equals("build website", true) || it.equals("website builder", true)) "" else it }
            return OfflineAction.OpenWebsiteStudio(prompt)
        }

        // Verify information / fact check
        if (lower.startsWith("verify ") || lower.startsWith("fact check ") ||
            lower.startsWith("fact-check ") || lower.startsWith("check if ") ||
            lower.startsWith("is it true ")
        ) {
            val claim = input
                .removePrefixIgnoreCase("verify ")
                .removePrefixIgnoreCase("fact check ")
                .removePrefixIgnoreCase("fact-check ")
                .removePrefixIgnoreCase("check if ")
                .removePrefixIgnoreCase("is it true ")
                .trim()
            if (claim.isNotBlank()) {
                return OfflineAction.VerifyClaim(claim)
            }
        }

        // Social Media Manager, Confirmed Posts & DMs
        if (lower == "confirm post" || lower == "confirm send" || lower == "yes post it" || lower == "yes send it" || lower == "approve post") {
            return OfflineAction.ConfirmPendingSocialAction
        }
        if (lower == "social media" || lower == "open social media" || lower == "social manager" || lower == "social analytics") {
            return OfflineAction.OpenSocialHub
        }
        if (lower.startsWith("post on ") || lower.startsWith("post to ") || lower.startsWith("tweet ") ||
            lower.startsWith("share on ") || lower.startsWith("send dm on ") || lower.startsWith("message on ") ||
            lower.startsWith("whatsapp ")
        ) {
            val platform = when {
                lower.contains("instagram") -> "Instagram"
                lower.contains("linkedin") -> "LinkedIn"
                lower.contains("facebook") -> "Facebook"
                lower.contains("tiktok") -> "TikTok"
                lower.contains("telegram") -> "Telegram"
                lower.contains("whatsapp") -> "WhatsApp"
                lower.contains("threads") -> "Threads"
                else -> "X (Twitter)"
            }
            val isDm = lower.contains("dm") || lower.contains("message") || lower.contains("whatsapp") || lower.contains("telegram")
            val body = input
                .replace(Regex("^(?:post on|post to|share on|send dm on|message on)\\s+(?:instagram|linkedin|facebook|tiktok|telegram|whatsapp|threads|x|twitter)\\s*(?::|about|saying)?\\s*", RegexOption.IGNORE_CASE), "")
                .removePrefixIgnoreCase("tweet ")
                .removePrefixIgnoreCase("whatsapp ")
                .trim()
            return OfflineAction.SocialMediaDraft(
                platform = platform,
                isDirectMessage = isDm,
                recipient = "",
                content = body
            )
        }

        // Personalized preference notification digest
        if (lower.contains("notify me") && (lower.contains("news") || lower.contains("preference") || lower.contains("update")) ||
            lower == "send news alert" || lower == "my news alert"
        ) {
            return OfflineAction.SendPreferenceNotification
        }

        // Battery saver commands
        if (lower.contains("battery saver") || lower.contains("reduce battery") || lower.contains("save battery")) {
            val disable = lower.contains("off") || lower.contains("disable")
            return OfflineAction.SetBatterySaver(!disable)
        }

        // Offline Tasks & Scheduled Reminders
        if (lower == "my tasks" || lower == "list tasks" || lower == "show tasks" ||
            lower == "my reminders" || lower == "show reminders"
        ) {
            return OfflineAction.ListTasks
        }
        if (lower.startsWith("create task ") || lower.startsWith("add task ") ||
            lower.startsWith("new task ") || lower.startsWith("task: ")
        ) {
            val title = input
                .removePrefixIgnoreCase("create task ")
                .removePrefixIgnoreCase("add task ")
                .removePrefixIgnoreCase("new task ")
                .removePrefixIgnoreCase("task: ")
                .trim()
            if (title.isNotBlank()) {
                return OfflineAction.CreateTask(title)
            }
        }
        if (lower.startsWith("remind me") || lower.startsWith("create reminder ") || lower.startsWith("add reminder ")) {
            val mins = TIME_MINUTES_REGEX.find(lower)?.groupValues?.get(1)?.toIntOrNull()
            val hrs = TIME_HOURS_REGEX.find(lower)?.groupValues?.get(1)?.toIntOrNull()
            val delayMinutes = (hrs ?: 0) * 60 + (mins ?: 15)
            val cleanedTitle = input
                .removePrefixIgnoreCase("remind me ")
                .removePrefixIgnoreCase("create reminder ")
                .removePrefixIgnoreCase("add reminder ")
                .replace(Regex("in\\s+\\d+\\s*(?:minutes|minute|min|hours|hour|hr)\\b\\s*(?:to\\b)?", RegexOption.IGNORE_CASE), "")
                .trim()
                .removePrefixIgnoreCase("to ")
                .trim()
                .ifBlank { "Scheduled Reminder" }
            return OfflineAction.CreateReminder(cleanedTitle, delayMinutes.coerceAtLeast(1))
        }

        // Games Arena shortcuts
        if (lower.contains("play chess") || lower.contains("open chess")) {
            return OfflineAction.OpenGames("chess")
        }
        if (lower.contains("play cards") || lower.contains("card game")) {
            return OfflineAction.OpenGames("cards")
        }
        if (lower.contains("play wheel") || lower.contains("play roulette") || lower.contains("spin wheel")) {
            return OfflineAction.OpenGames("wheel")
        }
        if (lower == "open games" || lower == "games") {
            return OfflineAction.OpenGames("chess")
        }

        // Music controls
        if (lower.contains("stop music") || lower.contains("stop audio") || lower.contains("stop song")) {
            return OfflineAction.ControlMusic(MusicCommand.STOP)
        }
        if (lower.contains("pause music") || lower.contains("resume music")) {
            return OfflineAction.ControlMusic(MusicCommand.PAUSE_OR_RESUME)
        }
        if (lower.startsWith("play music") || lower.contains("play focus") || lower.contains("ambient audio")) {
            val query = input.removePrefixIgnoreCase("play music").trim()
            return if (query.isBlank() || lower.contains("focus") || lower.contains("ambient")) {
                OfflineAction.ControlMusic(MusicCommand.PLAY_AMBIENT)
            } else {
                OfflineAction.ControlMusic(MusicCommand.SEARCH_EXTERNAL, query)
            }
        }
        if (lower.startsWith("play song ") || lower.startsWith("play ")) {
            val target = input.substringAfter(" ").trim()
            if (target.isNotBlank() && !target.equals("chess", true) && !target.equals("cards", true) && !target.equals("video", true)) {
                return OfflineAction.ControlMusic(MusicCommand.SEARCH_EXTERNAL, target)
            }
        }

        // Storage-light video streaming & download
        if (lower.startsWith("download video ") || lower.startsWith("watch video ") || lower.startsWith("play video ")) {
            val arg = input.substringAfter("video ").trim()
            val isUrl = arg.startsWith("http://") || arg.startsWith("https://")
            return OfflineAction.VideoCommand(arg, isDirectDownload = lower.startsWith("download") && isUrl)
        }
        if (lower.contains("clean storage") || lower.contains("clear cache") || lower.contains("free up space")) {
            return OfflineAction.CleanAppCache
        }

        // Messages (Compliant zero-permission System Intents)
        if (lower.contains("open messages") || lower.contains("read my messages") || lower.contains("check messages")) {
            return OfflineAction.OpenMessages
        }

        // Flashlight controls
        if (lower.contains("flashlight") || lower.contains("torch") || lower == "light on" || lower == "light off") {
            return when {
                lower.contains("off") || lower.contains("disable") || lower.contains("stop") ->
                    OfflineAction.SetFlashlight(false)
                lower.contains("on") || lower.contains("enable") || lower == "light on" ->
                    OfflineAction.SetFlashlight(true)
                else -> OfflineAction.SetFlashlight(null)
            }
        }

        // Volume controls
        if (lower.contains("volume") || lower == "mute" || lower == "unmute") {
            val pctMatch = PERCENT_REGEX.find(lower)
            if (pctMatch != null) {
                val pct = pctMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 100) ?: 50
                return OfflineAction.AdjustVolume(VolumeDirection.SET_PERCENT, pct)
            }
            return when {
                lower.contains("mute") && !lower.contains("unmute") ->
                    OfflineAction.AdjustVolume(VolumeDirection.MUTE)
                lower.contains("unmute") ->
                    OfflineAction.AdjustVolume(VolumeDirection.SET_PERCENT, 50)
                lower.contains("up") || lower.contains("louder") || lower.contains("increase") ->
                    OfflineAction.AdjustVolume(VolumeDirection.UP)
                lower.contains("down") || lower.contains("quieter") || lower.contains("lower") || lower.contains("decrease") ->
                    OfflineAction.AdjustVolume(VolumeDirection.DOWN)
                else -> OfflineAction.AdjustVolume(VolumeDirection.UP)
            }
        }

        // Battery check
        if (lower.contains("battery") || lower.contains("charge level") || lower.contains("power left")) {
            return OfflineAction.QueryBattery
        }

        // System panels & full device settings access
        if (lower.contains("wifi") || lower.contains("wi-fi")) {
            if (lower.contains("open") || lower.contains("settings") || lower.contains("turn") || lower.contains("toggle") || lower.contains("panel")) {
                return OfflineAction.OpenSystemPanel(SystemPanel.WIFI)
            }
        }
        if (lower.contains("mobile data") || lower.contains("cellular") || lower.contains("internet settings") || lower.contains("network settings")) {
            return OfflineAction.OpenSystemPanel(SystemPanel.MOBILE_DATA)
        }
        if (lower.contains("bluetooth")) {
            if (lower.contains("open") || lower.contains("settings") || lower.contains("turn") || lower.contains("connect")) {
                return OfflineAction.OpenSystemPanel(SystemPanel.BLUETOOTH)
            }
        }
        if (lower.contains("brightness") || lower.contains("display settings") || lower.contains("screen settings")) {
            return OfflineAction.OpenSystemPanel(SystemPanel.DISPLAY)
        }
        if (lower.contains("sound settings") || lower.contains("audio settings") || lower.contains("ringtone settings")) {
            return OfflineAction.OpenSystemPanel(SystemPanel.SOUND)
        }
        if (lower.contains("battery settings") || lower.contains("power settings")) {
            return OfflineAction.OpenSystemPanel(SystemPanel.BATTERY)
        }
        if (lower.contains("location settings") || lower.contains("gps settings")) {
            return OfflineAction.OpenSystemPanel(SystemPanel.LOCATION)
        }
        if (lower.contains("accessibility settings") || lower.contains("talkback settings")) {
            return OfflineAction.OpenSystemPanel(SystemPanel.ACCESSIBILITY)
        }
        if (lower.contains("tts settings") || lower.contains("voice pack") || lower.contains("speech settings") || lower.contains("voice settings")) {
            return OfflineAction.OpenSystemPanel(SystemPanel.TTS_SETTINGS)
        }
        if (lower.contains("language settings") || lower.contains("keyboard settings")) {
            return OfflineAction.OpenSystemPanel(SystemPanel.LANGUAGE_INPUT)
        }
        if (lower.contains("app permissions") || lower.contains("permission settings") || lower.contains("kairo permissions")) {
            return OfflineAction.OpenSystemPanel(SystemPanel.APP_PERMISSIONS)
        }
        if (lower == "settings" || lower == "device settings" || lower == "open settings" || lower == "open device settings" || lower == "phone settings") {
            return OfflineAction.OpenSystemPanel(SystemPanel.MAIN_SETTINGS)
        }
        if ((lower.contains("alarm") || lower.contains("wake me")) &&
            (lower.contains("set") || lower.contains("create") || lower.contains("wake") || lower.contains("for") || lower.contains("at") || lower.contains("open"))
        ) {
            val timeMatch = Regex("\\b(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?\\b", RegexOption.IGNORE_CASE).find(lower)
            if (timeMatch != null) {
                val rawHour = timeMatch.groupValues[1].toIntOrNull()
                val rawMin = timeMatch.groupValues[2].toIntOrNull() ?: 0
                val amPm = timeMatch.groupValues[3].lowercase(Locale.ROOT)
                if (rawHour != null && rawHour in 0..23 && rawMin in 0..59) {
                    val hour24 = when {
                        amPm == "pm" && rawHour in 1..11 -> rawHour + 12
                        amPm == "am" && rawHour == 12 -> 0
                        else -> rawHour
                    }
                    val recurring = when {
                        lower.contains("weekday") -> "WEEKDAYS"
                        lower.contains("weekend") -> "WEEKENDS"
                        lower.contains("daily") || lower.contains("every day") -> "DAILY"
                        else -> "ONCE"
                    }
                    val category = when {
                        lower.contains("med") || lower.contains("pill") -> "Medication"
                        lower.contains("appoint") || lower.contains("meeting") -> "Appointment"
                        else -> "Wake-Up"
                    }
                    val label = when {
                        lower.contains("for ") && lower.substringAfter("for ").trim().firstOrNull()?.isDigit() != true ->
                            input.substringAfter("for ").trim().take(48)
                        category == "Medication" -> "Medication Check"
                        else -> "$category Alarm"
                    }
                    return OfflineAction.CreateAlarm(hour24, rawMin, label, recurring, category)
                }
            }
            return OfflineAction.OpenSystemPanel(SystemPanel.ALARM)
        }

        // Voice accent switching by command
        if (lower.contains("accent") || lower.contains("pidgin")) {
            when {
                lower.contains("pidgin") -> return OfflineAction.SwitchAccent("pcm_ng", "Nigerian Pidgin")
                lower.contains("nigerian") || lower.contains("naija") -> return OfflineAction.SwitchAccent("en_ng", "Nigerian English")
                lower.contains("yoruba") -> return OfflineAction.SwitchAccent("yo_ng", "Yoruba-Nigerian Accent")
                lower.contains("igbo") -> return OfflineAction.SwitchAccent("ig_ng", "Igbo-Nigerian Accent")
                lower.contains("hausa") -> return OfflineAction.SwitchAccent("ha_ng", "Hausa-Nigerian Accent")
                lower.contains("ghana") -> return OfflineAction.SwitchAccent("en_gh", "Ghanaian English")
                lower.contains("kenya") -> return OfflineAction.SwitchAccent("en_ke", "Kenyan English")
                lower.contains("south africa") -> return OfflineAction.SwitchAccent("en_za", "South African English")
                lower.contains("british") || lower.contains("uk") -> return OfflineAction.SwitchAccent("en_gb", "British English (UK)")
                lower.contains("american") || lower.contains("us") -> return OfflineAction.SwitchAccent("en_us", "American English (US)")
                lower.contains("indian") -> return OfflineAction.SwitchAccent("en_in", "Indian English")
                lower.contains("australian") -> return OfflineAction.SwitchAccent("en_au", "Australian English")
                lower.contains("jamaican") || lower.contains("caribbean") -> return OfflineAction.SwitchAccent("en_jm", "Caribbean / Jamaican")
                lower.contains("french") -> return OfflineAction.SwitchAccent("fr_fr", "French (France)")
                lower.contains("spanish") -> return OfflineAction.SwitchAccent("es_es", "Spanish (Spain)")
            }
        }

        // In-app offline timer
        if (lower.contains("timer") || lower.contains("countdown")) {
            val hours = TIME_HOURS_REGEX.find(lower)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val mins = TIME_MINUTES_REGEX.find(lower)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val secs = TIME_SECONDS_REGEX.find(lower)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val totalSeconds = hours * 3600 + mins * 60 + secs
            if (totalSeconds > 0) {
                return OfflineAction.StartTimer(totalSeconds, "Offline Timer")
            }
        }

        // Time / Date offline
        if (lower == "what time is it" || lower == "time" || lower == "current time" || lower.contains("what is the time")) {
            val formatted = SimpleDateFormat("h:mm a, EEEE MMM d", Locale.getDefault()).format(Date())
            return OfflineAction.RespondOnly("It is currently $formatted.")
        }
        if (lower == "what is today's date" || lower == "what date is it" || lower == "date" || lower == "today's date") {
            val formatted = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(Date())
            return OfflineAction.RespondOnly("Today is $formatted.")
        }

        // Kairo Memory vs Note saving
        if (lower.startsWith("remember my ") || lower.startsWith("remember i ") || lower.startsWith("remember that i ")) {
            val fact = input.removePrefixIgnoreCase("remember that ").removePrefixIgnoreCase("remember ").trim()
            if (fact.isNotBlank()) {
                return OfflineAction.SaveMemory(topic = "Personal", fact = fact)
            }
        }
        if (lower == "what do you remember" || lower == "my memory" || lower == "show memory") {
            return OfflineAction.ListMemories
        }
        if (lower.startsWith("remember that ") || lower.startsWith("remember ") || lower.startsWith("save note ") || lower.startsWith("note: ")) {
            val noteBody = input
                .removePrefixIgnoreCase("remember that ")
                .removePrefixIgnoreCase("remember ")
                .removePrefixIgnoreCase("save note ")
                .removePrefixIgnoreCase("note: ")
                .trim()
            if (noteBody.isNotBlank()) {
                val title = noteBody.split(" ").take(5).joinToString(" ")
                return OfflineAction.SaveNote(title = title, content = noteBody)
            }
        }
        if (lower == "my notes" || lower == "read my notes" || lower == "list notes" || lower == "show notes") {
            return OfflineAction.ListNotes
        }

        // Dial / SMS zero-permission intents
        if (lower.startsWith("call ") || lower.startsWith("dial ")) {
            val target = input.substringAfter(" ").trim()
            val digits = target.filter { it.isDigit() || it == '+' }
            if (digits.length >= 3) {
                return OfflineAction.DialNumber(digits)
            }
        }
        if (lower.startsWith("text ") || lower.startsWith("sms ")) {
            val remainder = input.substringAfter(" ").trim()
            val parts = remainder.split(" ", limit = 2)
            if (parts.isNotEmpty() && parts[0].any { it.isDigit() }) {
                return OfflineAction.ComposeSms(parts[0], parts.getOrElse(1) { "" })
            }
        }

        // Persona switching offline
        if (lower.contains("switch to") || lower.contains("act as") || lower.contains("be my")) {
            when {
                lower.contains("business") || lower.contains("jarvis") || lower.contains("startup") ->
                    return OfflineAction.SwitchPersona("business_anchor", "Jarvis Business Anchor")
                lower.contains("cyber") || lower.contains("ethical hack") || lower.contains("security") ->
                    return OfflineAction.SwitchPersona("cybersecurity", "Ethical Cyber Analyst")
                lower.contains("job") || lower.contains("career") || lower.contains("resume") ->
                    return OfflineAction.SwitchPersona("job_coach", "Career & Job Strategist")
                lower.contains("brand") ->
                    return OfflineAction.SwitchPersona("brand_manager", "Brand & Growth Manager")
                lower.contains("project manager") || lower.contains("manager") ->
                    return OfflineAction.SwitchPersona("manager", "Executive Project Manager")
                lower.contains("analyst") || lower.contains("research") ->
                    return OfflineAction.SwitchPersona("analyst", "Deep Research Analyst")
                lower.contains("vision") || lower.contains("eyes") || lower.contains("blind") ->
                    return OfflineAction.SwitchPersona("vision_guide", "Vision Eye Guide")
                lower.contains("health") || lower.contains("doctor") || lower.contains("nurse") || lower.contains("wellness") ->
                    return OfflineAction.SwitchPersona("healthcare", "Health & Wellness Guide")
                lower.contains("social") || lower.contains("media manager") ->
                    return OfflineAction.SwitchPersona("social_media", "Social Media Manager & Analyst")
                lower.contains("graphic") || lower.contains("website") || lower.contains("designer") ->
                    return OfflineAction.SwitchPersona("creative_studio", "Graphic & Web Studio")
                lower.contains("general") || lower.contains("default") ->
                    return OfflineAction.SwitchPersona("general", "Kairo Core Assistant")
            }
        }

        // Offline quick math & unit conversion
        evaluateOfflineMath(lower)?.let { result ->
            return OfflineAction.RespondOnly(result)
        }
        evaluateUnitConversion(lower)?.let { result ->
            return OfflineAction.RespondOnly(result)
        }

        return OfflineAction.RequiresCloudAi
    }

    private fun evaluateOfflineMath(lower: String): String? {
        val formatter = DecimalFormat("#,##0.####")
        PERCENT_OF_REGEX.find(lower)?.let { match ->
            val pct = match.groupValues[1].toDoubleOrNull() ?: return null
            val base = match.groupValues[2].toDoubleOrNull() ?: return null
            val res = (pct / 100.0) * base
            return "${formatter.format(pct)}% of ${formatter.format(base)} is ${formatter.format(res)}."
        }
        BINARY_MATH_REGEX.find(lower)?.let { match ->
            val a = match.groupValues[1].toDoubleOrNull() ?: return null
            val op = match.groupValues[2]
            val b = match.groupValues[3].toDoubleOrNull() ?: return null
            val res = when (op) {
                "+" -> a + b
                "-" -> a - b
                "*", "x", "×" -> a * b
                "/", "÷" -> if (b == 0.0) return "Cannot divide by zero." else a / b
                else -> return null
            }
            return "Result: ${formatter.format(res)}."
        }
        return null
    }

    private fun evaluateUnitConversion(lower: String): String? {
        val match = UNIT_CONVERSION_REGEX.find(lower) ?: return null
        val value = match.groupValues[1].toDoubleOrNull() ?: return null
        val from = normalizeUnit(match.groupValues[2])
        val to = normalizeUnit(match.groupValues[3])
        val formatter = DecimalFormat("#,##0.##")

        val converted: Double? = when (from to to) {
            "mi" to "km" -> value * 1.60934
            "km" to "mi" -> value / 1.60934
            "kg" to "lb" -> value * 2.20462
            "lb" to "kg" -> value / 2.20462
            "c" to "f" -> (value * 9.0 / 5.0) + 32.0
            "f" to "c" -> (value - 32.0) * 5.0 / 9.0
            else -> null
        }

        return converted?.let {
            "${formatter.format(value)} $from equals ${formatter.format(it)} $to."
        }
    }

    private fun normalizeUnit(unit: String): String = when (unit) {
        "mile", "miles", "mi" -> "mi"
        "km", "kilometer", "kilometers" -> "km"
        "kg", "kilogram", "kilograms" -> "kg"
        "lb", "lbs", "pound", "pounds" -> "lb"
        "c", "celsius" -> "c"
        "f", "fahrenheit" -> "f"
        else -> unit
    }

    private fun String.removePrefixIgnoreCase(prefix: String): String {
        return if (startsWith(prefix, ignoreCase = true)) substring(prefix.length) else this
    }

    fun formatDuration(totalSeconds: Int): String {
        val mins = totalSeconds / 60
        val secs = totalSeconds % 60
        return if (mins > 0) {
            val hrs = mins / 60
            val remMins = mins % 60
            if (hrs > 0) "${hrs}h ${remMins}m ${secs}s" else "${remMins}m ${secs}s"
        } else {
            "${secs}s"
        }
    }

    fun estimatePercentStep(current: Int, max: Int): Int {
        if (max <= 0) return 0
        return ((current.toFloat() / max.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }
}
