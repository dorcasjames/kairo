package com.example.engines

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.example.data.EmergencyContactEntity
import com.example.data.KairoContactEntity
import java.net.URLEncoder
import java.util.Locale

data class ResolvedContact(
    val name: String,
    val phoneNumber: String,
    val source: String
)

enum class CommunicationActionType {
    CALL,
    SMS
}

data class PendingCommunicationAction(
    val type: CommunicationActionType,
    val recipientName: String,
    val phoneNumber: String,
    val messageBody: String = ""
)

data class ParsedShoppingItem(
    val name: String,
    val estimatedPriceUsd: Double,
    val storeName: String,
    val searchUrl: String
)

object ContactsAndShoppingManager {

    val supportedStores = listOf("Amazon", "Google Shopping", "eBay", "Jumia", "Shopify Web")

    fun hasReadContactsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    fun readDeviceContacts(context: Context, limit: Int = 50): List<ResolvedContact> {
        if (!hasReadContactsPermission(context)) return emptyList()
        val list = mutableListOf<ResolvedContact>()
        val seen = mutableSetOf<String>()
        return runCatching {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )
            cursor?.use { c ->
                val nameIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (c.moveToNext() && list.size < limit) {
                    val name = if (nameIdx >= 0) c.getString(nameIdx).orEmpty().trim() else ""
                    val num = if (numIdx >= 0) c.getString(numIdx).orEmpty().trim() else ""
                    val cleanKey = "${name.lowercase(Locale.ROOT)}|${num.filter { it.isDigit() }}"
                    if (name.isNotBlank() && num.isNotBlank() && seen.add(cleanKey)) {
                        list += ResolvedContact(name, num, "Device Contacts")
                    }
                }
            }
            list
        }.getOrDefault(emptyList())
    }

    fun resolveContactByQuery(
        context: Context,
        query: String,
        localContacts: List<KairoContactEntity>,
        emergencyContacts: List<EmergencyContactEntity>
    ): ResolvedContact? {
        val clean = query.trim().lowercase(Locale.ROOT)
        if (clean.isBlank()) return null

        // 1. Check emergency contacts (incl. "emergency contact")
        if (clean.contains("emergency") && emergencyContacts.isNotEmpty()) {
            val ec = emergencyContacts.first()
            return ResolvedContact(ec.name, ec.phoneNumber, "Emergency Contact")
        }
        emergencyContacts.firstOrNull {
            it.name.lowercase(Locale.ROOT).contains(clean) || it.relation.lowercase(Locale.ROOT).contains(clean)
        }?.let { return ResolvedContact(it.name, it.phoneNumber, "Emergency Contact") }

        // 2. Check offline local Kairo contacts
        localContacts.firstOrNull {
            it.name.lowercase(Locale.ROOT).contains(clean) || it.relationship.lowercase(Locale.ROOT).contains(clean)
        }?.let { return ResolvedContact(it.name, it.phoneNumber, "Kairo Contacts") }

        // 3. Check Android ContactsContract if permitted
        val deviceList = readDeviceContacts(context, limit = 150)
        return deviceList.firstOrNull { it.name.lowercase(Locale.ROOT).contains(clean) }
    }

    fun buildMerchantProductUrl(itemName: String, storeName: String): String {
        val encoded = URLEncoder.encode(itemName.trim(), "UTF-8")
        return when (storeName) {
            "Amazon" -> "https://www.amazon.com/s?k=$encoded"
            "eBay" -> "https://www.ebay.com/sch/i.html?_nkw=$encoded"
            "Jumia" -> "https://www.jumia.com.ng/catalog/?q=$encoded"
            "Shopify Web" -> "https://shop.app/search?q=$encoded"
            else -> "https://www.google.com/search?tbm=shop&q=$encoded"
        }
    }

    fun parseShoppingAddRequest(raw: String): ParsedShoppingItem {
        val priceMatch = Regex("\\$(\\d+(?:\\.\\d{1,2})?)").find(raw)
        val price = priceMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: 29.99

        val lower = raw.lowercase(Locale.ROOT)
        val store = when {
            lower.contains("amazon") -> "Amazon"
            lower.contains("ebay") -> "eBay"
            lower.contains("jumia") -> "Jumia"
            lower.contains("shopify") -> "Shopify Web"
            else -> "Google Shopping"
        }

        val cleanedName = raw
            .replace(Regex("\\$\\d+(?:\\.\\d{1,2})?"), "")
            .replace(Regex("\\b(on|from|at)\\s+(amazon|ebay|jumia|shopify|google shopping)\\b", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\b(to my cart|to cart|in cart|into cart)\\b", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifBlank { "Selected Product" }

        return ParsedShoppingItem(
            name = cleanedName,
            estimatedPriceUsd = price,
            storeName = store,
            searchUrl = buildMerchantProductUrl(cleanedName, store)
        )
    }

    fun safeMerchantUri(url: String): Uri? {
        val trimmed = url.trim()
        return if (trimmed.startsWith("https://", ignoreCase = true)) {
            Uri.parse(trimmed)
        } else null
    }
}
