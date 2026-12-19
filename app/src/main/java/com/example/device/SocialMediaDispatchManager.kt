package com.example.device

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import java.util.Locale

private const val TAG = "SocialDispatch"

data class SocialPlatformInfo(
    val id: String,
    val displayName: String,
    val packageNames: List<String>,
    val webUrl: String,
    val supportsDirectMessage: Boolean = true
)

data class PendingSocialDraft(
    val platform: String,
    val isDirectMessage: Boolean,
    val recipient: String,
    val content: String,
    val hashtags: String = ""
)

data class SocialDispatchHistoryItem(
    val id: Long,
    val platform: String,
    val actionType: String,
    val recipient: String,
    val preview: String,
    val status: String
)

data class SocialEngagementMetrics(
    val impressions: Long,
    val likes: Long,
    val comments: Long,
    val shares: Long,
    val clicks: Long
) {
    val engagementRatePercent: Double
        get() = if (impressions <= 0L) 0.0 else ((likes + comments + shares + clicks).toDouble() / impressions.toDouble()) * 100.0

    fun formattedRate(): String = String.format(Locale.US, "%.2f%%", engagementRatePercent)

    fun performanceTier(): String = when {
        impressions <= 0L -> "Enter impressions"
        engagementRatePercent >= 5.0 -> "Viral / Elite"
        engagementRatePercent >= 2.5 -> "Strong Growth"
        engagementRatePercent >= 1.0 -> "Healthy Baseline"
        else -> "Needs Hook Optimization"
    }
}

object SocialMediaDispatchManager {

    val supportedPlatforms: List<SocialPlatformInfo> = listOf(
        SocialPlatformInfo("linkedin", "LinkedIn", listOf("com.linkedin.android"), "https://www.linkedin.com"),
        SocialPlatformInfo("instagram", "Instagram", listOf("com.instagram.android"), "https://www.instagram.com"),
        SocialPlatformInfo("x", "X (Twitter)", listOf("com.twitter.android"), "https://x.com"),
        SocialPlatformInfo("whatsapp", "WhatsApp", listOf("com.whatsapp", "com.whatsapp.w4b"), "https://wa.me"),
        SocialPlatformInfo("facebook", "Facebook", listOf("com.facebook.katana", "com.facebook.orca"), "https://www.facebook.com"),
        SocialPlatformInfo("tiktok", "TikTok", listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill"), "https://www.tiktok.com"),
        SocialPlatformInfo("telegram", "Telegram", listOf("org.telegram.messenger"), "https://t.me"),
        SocialPlatformInfo("threads", "Threads", listOf("com.instagram.barcelona"), "https://www.threads.net")
    )

    fun findPlatform(name: String): SocialPlatformInfo {
        return supportedPlatforms.firstOrNull {
            it.displayName.equals(name, ignoreCase = true) ||
                it.id.equals(name, ignoreCase = true) ||
                name.contains(it.id, ignoreCase = true)
        } ?: supportedPlatforms.first()
    }

    fun isPlatformInstalled(context: Context, platform: SocialPlatformInfo): Boolean {
        val pm = context.packageManager
        return platform.packageNames.any { pkg ->
            try {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                true
            } catch (_: NoSuchMethodError) {
                @Suppress("DEPRECATION")
                runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
            } catch (_: Exception) {
                false
            }
        }
    }

    fun openPlatformApp(context: Context, platformName: String): String {
        val info = findPlatform(platformName)
        val pm = context.packageManager
        for (pkg in info.packageNames) {
            val launchIntent = pm.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                return "Opened ${info.displayName} app."
            }
        }
        return try {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(info.webUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webIntent)
            "Opened ${info.displayName} in browser."
        } catch (e: Exception) {
            "Could not open ${info.displayName}."
        }
    }

    fun dispatchConfirmedSocialAction(context: Context, draft: PendingSocialDraft): String {
        val info = findPlatform(draft.platform)
        val fullText = buildString {
            if (draft.isDirectMessage && draft.recipient.isNotBlank()) {
                append("To ${draft.recipient}: ")
            }
            append(draft.content.trim())
            if (!draft.isDirectMessage && draft.hashtags.isNotBlank()) {
                append("\n\n")
                append(draft.hashtags.trim())
            }
        }.trim()

        // Copy to clipboard as backup so apps that restrict plain-text intent prefill have 1-tap paste
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Kairo Social Draft", fullText))
        }

        val installedPkg = info.packageNames.firstOrNull { pkg ->
            context.packageManager.getLaunchIntentForPackage(pkg) != null
        }

        // Special WhatsApp deep link when sending a message to a phone/handle or WhatsApp share
        if (info.id == "whatsapp" && draft.isDirectMessage) {
            val digits = draft.recipient.filter { it.isDigit() }
            if (digits.length >= 6) {
                val waUrl = "https://wa.me/$digits?text=${Uri.encode(draft.content.trim())}"
                runCatching {
                    val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)).apply {
                        if (installedPkg != null) setPackage(installedPkg)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(waIntent)
                    return "Confirmed & opened WhatsApp message for ${draft.recipient}."
                }
            }
        }

        if (installedPkg != null) {
            try {
                val targeted = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, fullText)
                    setPackage(installedPkg)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(targeted)
                val kind = if (draft.isDirectMessage) "message" else "post"
                return "Confirmed & launched ${info.displayName} $kind composer (draft also copied to clipboard)."
            } catch (e: Exception) {
                Log.w(TAG, "Direct package share failed for $installedPkg, falling back to chooser", e)
            }
        }

        return try {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, fullText)
                putExtra(Intent.EXTRA_SUBJECT, "${info.displayName} ${if (draft.isDirectMessage) "Message" else "Post"}")
            }
            val chooser = Intent.createChooser(
                shareIntent,
                "Confirmed: ${if (draft.isDirectMessage) "Send via" else "Post to"} ${info.displayName}"
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            "Confirmed & opened system share sheet for ${info.displayName} (draft copied to clipboard)."
        } catch (e: Exception) {
            "Confirmed & copied draft to clipboard—open ${info.displayName} to finish sending."
        }
    }
}
