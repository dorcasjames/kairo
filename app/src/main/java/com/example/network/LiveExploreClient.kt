package com.example.network

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

private const val TAG = "LiveExploreClient"
private const val CONNECT_TIMEOUT_MS = 12_000
private const val READ_TIMEOUT_MS = 12_000
private const val USER_AGENT = "KairoAssistant/1.0 (Android; Accessibility & Research)"

data class LiveJobListing(
    val id: String,
    val title: String,
    val company: String,
    val category: String,
    val location: String,
    val jobType: String,
    val url: String,
    val source: String
)

data class LiveLearnResult(
    val title: String,
    val extract: String,
    val description: String,
    val sourceUrl: String,
    val relatedTopics: List<String> = emptyList()
)

data class LiveNewsItem(
    val id: String,
    val title: String,
    val source: String,
    val url: String,
    val publishedAt: String
)

data class BibleVersionOption(
    val id: String,
    val label: String,
    val languageHint: String
)

data class BibleVerseLine(
    val book: String,
    val chapter: Int,
    val verse: Int,
    val text: String
)

data class LiveBiblePassage(
    val reference: String,
    val translationId: String,
    val translationName: String,
    val fullText: String,
    val verses: List<BibleVerseLine>
)

data class LiveVerificationSource(
    val title: String,
    val snippet: String,
    val sourceName: String,
    val url: String
)

data class FactVerifyResult(
    val query: String,
    val referenceSummary: LiveLearnResult?,
    val liveHeadlines: List<LiveNewsItem>,
    val sources: List<LiveVerificationSource>
)

sealed interface ExploreFetchResult<out T> {
    data class Success<T>(val data: T) : ExploreFetchResult<T>
    data class Failure(val message: String) : ExploreFetchResult<Nothing>
}

object LiveExploreClient {

    val jobCategories = listOf(
        "All",
        "Web3 & Crypto",
        "Cyber Security & Bounties",
        "Grants & Scholarships",
        "Software & Tech",
        "Design & Product",
        "Operations & Research"
    )

    val bibleVersions = listOf(
        BibleVersionOption("web", "World English Bible (WEB)", "Modern English"),
        BibleVersionOption("kjv", "King James Version (KJV)", "Classic English"),
        BibleVersionOption("bbe", "Bible in Basic English (BBE)", "Simple English"),
        BibleVersionOption("oeb-us", "Open English Bible (OEB-US)", "US English"),
        BibleVersionOption("almeida", "Almeida (Portuguese)", "Português"),
        BibleVersionOption("rccv", "Cornilescu (RCCV)", "Română"),
        BibleVersionOption("clementine", "Clementine Vulgate", "Latin")
    )

    suspend fun fetchLiveJobs(
        query: String = "",
        category: String = "All"
    ): ExploreFetchResult<List<LiveJobListing>> = withContext(Dispatchers.IO) {
        val collected = mutableListOf<LiveJobListing>()
        val cleanQuery = query.trim()

        // Curated High-Value Web3, Cyber Bounties, Grants & Scholarships
        val curatedGlobal = listOf(
            LiveJobListing(
                id = "cur_web3_1",
                title = "Senior Solidity & Rust Smart Contract Engineer",
                company = "Ethereum & Solana Ecosystem Guild",
                category = "Web3 & Crypto",
                location = "Remote Worldwide",
                jobType = "Full-time / Bounty",
                url = "https://immunefi.com",
                source = "Web3 Curated"
            ),
            LiveJobListing(
                id = "cur_cyber_1",
                title = "Smart Contract Auditor & Bug Bounty Hunter",
                company = "Immunefi Security DAO",
                category = "Cyber Security & Bounties",
                location = "Remote Worldwide",
                jobType = "Bug Bounty",
                url = "https://immunefi.com/bounties/",
                source = "Cyber Bounties"
            ),
            LiveJobListing(
                id = "cur_grant_1",
                title = "Global Open Source & AI Research Grant ($50k)",
                company = "Ethereum Foundation & Gitcoin Grants",
                category = "Grants & Scholarships",
                location = "Global",
                jobType = "Grant Funding",
                url = "https://grants.gitcoin.co",
                source = "Grants Hub"
            ),
            LiveJobListing(
                id = "cur_scholarship_1",
                title = "Global Tech & Cybersecurity Fellowship & Scholarship",
                company = "Global Tech Leaders Foundation",
                category = "Grants & Scholarships",
                location = "Global / Remote",
                jobType = "Scholarship",
                url = "https://www.scholarships.com",
                source = "Scholarship Hub"
            ),
            LiveJobListing(
                id = "cur_web3_2",
                title = "Protocol Economics & DeFi Research Analyst",
                company = "Decentralized Finance Guild",
                category = "Web3 & Crypto",
                location = "Remote",
                jobType = "Contract",
                url = "https://defillama.com",
                source = "Web3 Curated"
            ),
            LiveJobListing(
                id = "cur_cyber_2",
                title = "Offensive Security & Penetration Testing Lead",
                company = "HackerOne Global Defense",
                category = "Cyber Security & Bounties",
                location = "Remote",
                jobType = "Full-time / Bounty",
                url = "https://www.hackerone.com",
                source = "Cyber Bounties"
            )
        )

        collected += curatedGlobal

        // Source 1: Remotive public remote worldwide jobs API
        try {
            val encodedSearch = URLEncoder.encode(cleanQuery, "UTF-8")
            val remotiveUrl = if (cleanQuery.isNotBlank()) {
                "https://remotive.com/api/remote-jobs?search=$encodedSearch&limit=25"
            } else {
                "https://remotive.com/api/remote-jobs?limit=25"
            }
            val body = httpGet(remotiveUrl)
            val root = JSONObject(body)
            val jobsArray = root.optJSONArray("jobs") ?: JSONArray()
            for (i in 0 until jobsArray.length()) {
                val obj = jobsArray.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                val url = obj.optString("url").trim()
                if (title.isBlank() || url.isBlank()) continue
                val cat = obj.optString("category", "Software & Tech").trim()
                collected += LiveJobListing(
                    id = "rem_${obj.optLong("id", i.toLong())}",
                    title = title,
                    company = obj.optString("company_name", "Global Remote").trim(),
                    category = if (cat.contains("software", true) || cat.contains("dev", true)) "Software & Tech" else cat,
                    location = obj.optString("candidate_required_location", "Worldwide").ifBlank { "Worldwide" },
                    jobType = obj.optString("job_type", "Full-time").replace("_", " "),
                    url = url,
                    source = "Remotive"
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Remotive jobs fetch failed", e)
        }

        // Source 2: Arbeitnow worldwide job board API
        try {
            val body = httpGet("https://www.arbeitnow.com/api/job-board-api")
            val root = JSONObject(body)
            val dataArray = root.optJSONArray("data") ?: JSONArray()
            for (i in 0 until minOf(dataArray.length(), 25)) {
                val obj = dataArray.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                val url = obj.optString("url").trim()
                if (title.isBlank() || url.isBlank()) continue
                val tagsArr = obj.optJSONArray("tags")
                val tagLabel = if (tagsArr != null && tagsArr.length() > 0) {
                    tagsArr.optString(0, "Software & Tech")
                } else {
                    "Software & Tech"
                }
                val isRemote = obj.optBoolean("remote", false)
                val loc = obj.optString("location", "Worldwide").ifBlank { "Worldwide" }
                collected += LiveJobListing(
                    id = "arb_${obj.optString("slug", i.toString())}",
                    title = title,
                    company = obj.optString("company_name", "Employer").trim(),
                    category = tagLabel,
                    location = if (isRemote) "Remote · $loc" else loc,
                    jobType = if (isRemote) "Remote" else "On-site / Hybrid",
                    url = url,
                    source = "Arbeitnow"
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Arbeitnow jobs fetch failed", e)
        }

        val filtered = collected.filter { job ->
            val matchesQuery = cleanQuery.isBlank() ||
                job.title.contains(cleanQuery, ignoreCase = true) ||
                job.company.contains(cleanQuery, ignoreCase = true) ||
                job.category.contains(cleanQuery, ignoreCase = true) ||
                job.location.contains(cleanQuery, ignoreCase = true) ||
                job.source.contains(cleanQuery, ignoreCase = true)

            val matchesCategory = category == "All" || matchesJobSection(job, category)
            matchesQuery && matchesCategory
        }.distinctBy { it.title.lowercase(Locale.ROOT) to it.company.lowercase(Locale.ROOT) }

        ExploreFetchResult.Success(filtered)
    }

    private fun matchesJobSection(job: LiveJobListing, section: String): Boolean {
        val hay = "${job.title} ${job.category} ${job.source}".lowercase(Locale.ROOT)
        return when (section) {
            "Web3 & Crypto" -> hay.contains("web3") || hay.contains("crypto") || hay.contains("solidity") ||
                hay.contains("rust") || hay.contains("blockchain") || hay.contains("defi") || hay.contains("smart contract")
            "Cyber Security & Bounties" -> hay.contains("security") || hay.contains("cyber") ||
                hay.contains("bounty") || hay.contains("audit") || hay.contains("penetration") || hay.contains("hacker")
            "Grants & Scholarships" -> hay.contains("grant") || hay.contains("scholarship") ||
                hay.contains("fellowship") || hay.contains("funding") || hay.contains("research")
            "Software & Tech" -> hay.contains("software") || hay.contains("engineer") ||
                hay.contains("developer") || hay.contains("devops") || hay.contains("mobile") || hay.contains("qa")
            "Design & Product" -> hay.contains("design") || hay.contains("ux") ||
                hay.contains("ui") || hay.contains("product")
            "Operations & Research" -> hay.contains("operations") || hay.contains("analyst") ||
                hay.contains("research") || hay.contains("manager")
            else -> true
        }
    }

    suspend fun fetchLearningSummary(rawTopic: String): ExploreFetchResult<LiveLearnResult> = withContext(Dispatchers.IO) {
        val topic = rawTopic.trim()
        if (topic.isBlank()) {
            return@withContext ExploreFetchResult.Failure("Enter or speak a topic you want to learn about.")
        }

        try {
            // 1. OpenSearch first to resolve the canonical Wikipedia page title + related topics
            val encoded = URLEncoder.encode(topic, "UTF-8")
            val searchBody = httpGet(
                "https://en.wikipedia.org/w/api.php?action=opensearch&search=$encoded&limit=5&namespace=0&format=json"
            )
            val searchJson = JSONArray(searchBody)
            val titlesArray = searchJson.optJSONArray(1) ?: JSONArray()
            val canonicalTitle = if (titlesArray.length() > 0) {
                titlesArray.optString(0).ifBlank { topic }
            } else {
                topic
            }
            val related = mutableListOf<String>()
            for (i in 1 until titlesArray.length()) {
                val rel = titlesArray.optString(i).trim()
                if (rel.isNotBlank()) related += rel
            }

            // 2. Fetch concise REST summary
            val slug = URLEncoder.encode(canonicalTitle.replace(" ", "_"), "UTF-8")
            val summaryBody = httpGet("https://en.wikipedia.org/api/rest_v1/page/summary/$slug")
            val summaryJson = JSONObject(summaryBody)
            val title = summaryJson.optString("title", canonicalTitle)
            val extract = summaryJson.optString("extract").trim()
            val desc = summaryJson.optString("description", "").trim()
            val contentUrls = summaryJson.optJSONObject("content_urls")
                ?.optJSONObject("desktop")
                ?.optString("page")
                .orEmpty()
                .ifBlank { "https://en.wikipedia.org/wiki/$slug" }

            if (extract.isBlank()) {
                return@withContext ExploreFetchResult.Failure(
                    "No encyclopedia summary found for '$topic'. Try a slightly broader keyword or ask Gemini AI."
                )
            }

            ExploreFetchResult.Success(
                LiveLearnResult(
                    title = title,
                    extract = extract,
                    description = desc,
                    sourceUrl = contentUrls,
                    relatedTopics = related
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "Learning summary fetch failed for $topic", e)
            ExploreFetchResult.Failure(
                "Could not fetch live learning article for '$topic'. Check your connection and try again."
            )
        }
    }

    suspend fun fetchLiveNews(
        topic: String = "world technology cybersecurity",
        cryptoReadOnly: Boolean = false
    ): ExploreFetchResult<List<LiveNewsItem>> = withContext(Dispatchers.IO) {
        val query = if (cryptoReadOnly) {
            "cryptocurrency OR bitcoin OR ethereum OR blockchain"
        } else {
            topic.trim().ifBlank { "technology world" }
        }

        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val body = httpGet(
                "https://hn.algolia.com/api/v1/search_by_date?query=$encoded&tags=story&hitsPerPage=20"
            )
            val root = JSONObject(body)
            val hits = root.optJSONArray("hits") ?: JSONArray()
            val items = mutableListOf<LiveNewsItem>()
            for (i in 0 until hits.length()) {
                val hit = hits.optJSONObject(i) ?: continue
                val title = hit.optString("title").trim()
                val storyUrl = hit.optString("url").trim()
                    .ifBlank { "https://news.ycombinator.com/item?id=${hit.optString("objectID")}" }
                if (title.isBlank()) continue
                val host = runCatching { URL(storyUrl).host.removePrefix("www.") }.getOrDefault("Web")
                val dateLabel = hit.optString("created_at", "").take(10)
                items += LiveNewsItem(
                    id = hit.optString("objectID", i.toString()),
                    title = title,
                    source = host,
                    url = storyUrl,
                    publishedAt = dateLabel
                )
            }
            if (items.isEmpty()) {
                ExploreFetchResult.Failure("No live news stories matched '$query' right now.")
            } else {
                ExploreFetchResult.Success(items)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Live news fetch failed", e)
            ExploreFetchResult.Failure(
                "Unable to fetch live news right now. Check your internet connection."
            )
        }
    }

    suspend fun fetchBiblePassage(
        rawPassage: String,
        translationId: String = "web"
    ): ExploreFetchResult<LiveBiblePassage> = withContext(Dispatchers.IO) {
        val passage = rawPassage.trim().ifBlank { "John 3:16" }
        val version = translationId.trim().ifBlank { "web" }
        try {
            val encodedPassage = URLEncoder.encode(passage, "UTF-8").replace("+", "%20")
            val encodedVersion = URLEncoder.encode(version, "UTF-8")
            val body = httpGet("https://bible-api.com/$encodedPassage?translation=$encodedVersion")
            val root = JSONObject(body)
            val err = root.optString("error").trim()
            if (err.isNotBlank()) {
                return@withContext ExploreFetchResult.Failure("Passage not found: $err")
            }
            val reference = root.optString("reference", passage).trim()
            val tId = root.optString("translation_id", version).trim()
            val tName = root.optString("translation_name", version.uppercase()).trim()
            val versesArr = root.optJSONArray("verses") ?: JSONArray()
            val verseLines = mutableListOf<BibleVerseLine>()
            for (i in 0 until versesArr.length()) {
                val obj = versesArr.optJSONObject(i) ?: continue
                verseLines += BibleVerseLine(
                    book = obj.optString("book_name"),
                    chapter = obj.optInt("chapter"),
                    verse = obj.optInt("verse"),
                    text = obj.optString("text").replace("\n", " ").trim()
                )
            }
            val fullText = root.optString("text")
                .ifBlank { verseLines.joinToString(" ") { "${it.verse}. ${it.text}" } }
                .replace(Regex("\\s+"), " ")
                .trim()

            if (fullText.isBlank()) {
                return@withContext ExploreFetchResult.Failure("No verses returned for '$passage'.")
            }

            ExploreFetchResult.Success(
                LiveBiblePassage(
                    reference = reference,
                    translationId = tId,
                    translationName = tName,
                    fullText = fullText,
                    verses = verseLines
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "Bible passage fetch failed for $passage", e)
            ExploreFetchResult.Failure(
                "Could not fetch Bible passage '$passage'. Check connection or try e.g. 'John 3:16' or 'Psalm 23'."
            )
        }
    }

    suspend fun verifyInformation(rawClaim: String): ExploreFetchResult<FactVerifyResult> = withContext(Dispatchers.IO) {
        val claim = rawClaim.trim()
        if (claim.isBlank()) {
            return@withContext ExploreFetchResult.Failure("Enter or speak a fact, claim, or topic to verify.")
        }
        val sources = mutableListOf<LiveVerificationSource>()

        val wikiRes = fetchLearningSummary(claim)
        val learnSummary = (wikiRes as? ExploreFetchResult.Success)?.data
        if (learnSummary != null) {
            sources += LiveVerificationSource(
                title = learnSummary.title,
                snippet = learnSummary.extract,
                sourceName = "Wikipedia Reference",
                url = learnSummary.sourceUrl
            )
        }

        val newsRes = fetchLiveNews(topic = claim, cryptoReadOnly = false)
        val headlines = (newsRes as? ExploreFetchResult.Success)?.data.orEmpty().take(5)
        headlines.forEach { item ->
            sources += LiveVerificationSource(
                title = item.title,
                snippet = "Published ${item.publishedAt} on ${item.source}",
                sourceName = item.source,
                url = item.url
            )
        }

        if (sources.isEmpty()) {
            return@withContext ExploreFetchResult.Failure(
                "Could not find live web sources for '$claim'. Check internet connection or rephrase with key terms."
            )
        }

        ExploreFetchResult.Success(
            FactVerifyResult(
                query = claim,
                referenceSummary = learnSummary,
                liveHeadlines = headlines,
                sources = sources
            )
        )
    }

    private fun httpGet(urlString: String): String {
        val url = URL(urlString)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.use { input ->
                BufferedReader(InputStreamReader(input)).readText()
            }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code from $urlString")
            }
            body
        } finally {
            conn.disconnect()
        }
    }
}
