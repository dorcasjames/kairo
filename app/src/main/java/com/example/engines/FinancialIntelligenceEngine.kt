package com.example.engines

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

private const val TAG = "FinancialIntelligence"
private const val TIMEOUT_MS = 12_000
private const val USER_AGENT = "KairoAssistant/1.0 (Android; Market Intelligence)"

data class CryptoMarketAsset(
    val id: String,
    val symbol: String,
    val name: String,
    val currentPriceUsd: Double,
    val marketCapUsd: Double,
    val volume24hUsd: Double,
    val change24hPercent: Double,
    val marketCapRank: Int,
    val sparkline7d: List<Double>
)

data class ForexRateItem(
    val pair: String,
    val baseCurrency: String,
    val quoteCurrency: String,
    val rate: Double,
    val dateLabel: String
)

data class MarketSnapshotBundle(
    val cryptoAssets: List<CryptoMarketAsset>,
    val forexRates: List<ForexRateItem>,
    val fetchedAtMillis: Long,
    val fromOfflineCache: Boolean = false
)

sealed interface MarketFetchResult<out T> {
    data class Success<T>(val data: T) : MarketFetchResult<T>
    data class Failure(val message: String) : MarketFetchResult<Nothing>
}

object FinancialIntelligenceEngine {

    const val VERIFIED_DATA_DISCLAIMER =
        "Informational market intelligence only—verified live quotes come from CoinGecko & Frankfurter public feeds. Kairo never connects bank accounts, executes trades, or guarantees predictions."

    val traditionalMarketSegments = listOf(
        "Global Stocks & Indices (S&P 500, NASDAQ, FTSE, NGX)",
        "Commodities (Crude Oil, Natural Gas, Wheat, Cocoa)",
        "Precious Metals (Gold, Silver, Platinum)",
        "Central Bank Interest Rates & Inflation Indicators",
        "Financial Literacy & Risk Management"
    )

    suspend fun fetchLiveMarkets(cachedJson: String): MarketFetchResult<MarketSnapshotBundle> =
        withContext(Dispatchers.IO) {
            val cryptos = mutableListOf<CryptoMarketAsset>()
            val fxRates = mutableListOf<ForexRateItem>()

            // 1. CoinGecko Public Markets API (price, market cap, volume, 24h %, 7d sparkline)
            try {
                val cgUrl = "https://api.coingecko.com/api/v3/coins/markets" +
                    "?vs_currency=usd&order=market_cap_desc&per_page=15&page=1" +
                    "&sparkline=true&price_change_percentage=24h"
                val raw = httpGet(cgUrl)
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val sparkArr = obj.optJSONObject("sparkline_in_7d")?.optJSONArray("price")
                    val spark = mutableListOf<Double>()
                    if (sparkArr != null) {
                        val step = (sparkArr.length() / 24).coerceAtLeast(1)
                        var idx = 0
                        while (idx < sparkArr.length()) {
                            spark += sparkArr.optDouble(idx, 0.0)
                            idx += step
                        }
                    }
                    cryptos += CryptoMarketAsset(
                        id = obj.optString("id"),
                        symbol = obj.optString("symbol").uppercase(),
                        name = obj.optString("name"),
                        currentPriceUsd = obj.optDouble("current_price", 0.0),
                        marketCapUsd = obj.optDouble("market_cap", 0.0),
                        volume24hUsd = obj.optDouble("total_volume", 0.0),
                        change24hPercent = obj.optDouble("price_change_percentage_24h", 0.0),
                        marketCapRank = obj.optInt("market_cap_rank", i + 1),
                        sparkline7d = spark
                    )
                }
            } catch (e: Exception) {
                Log.w(TAG, "CoinGecko fetch failed", e)
            }

            // 2. Frankfurter Public FX API (USD base to major global currencies)
            try {
                val fxUrl = "https://api.frankfurter.app/latest?from=USD&to=EUR,GBP,JPY,CAD,AUD,CHF,INR,ZAR"
                val raw = httpGet(fxUrl)
                val root = JSONObject(raw)
                val dateLabel = root.optString("date", "")
                val ratesObj = root.optJSONObject("rates") ?: JSONObject()
                val keys = ratesObj.keys()
                while (keys.hasNext()) {
                    val code = keys.next()
                    fxRates += ForexRateItem(
                        pair = "USD/$code",
                        baseCurrency = "USD",
                        quoteCurrency = code,
                        rate = ratesObj.optDouble(code, 0.0),
                        dateLabel = dateLabel
                    )
                }
            } catch (e: Exception) {
                Log.w(TAG, "Frankfurter FX fetch failed", e)
            }

            if (cryptos.isNotEmpty() || fxRates.isNotEmpty()) {
                return@withContext MarketFetchResult.Success(
                    MarketSnapshotBundle(
                        cryptoAssets = cryptos,
                        forexRates = fxRates,
                        fetchedAtMillis = System.currentTimeMillis(),
                        fromOfflineCache = false
                    )
                )
            }

            // Fallback to cached offline historical snapshot if available
            val offlineBundle = decodeSnapshotJson(cachedJson)
            if (offlineBundle != null) {
                return@withContext MarketFetchResult.Success(offlineBundle.copy(fromOfflineCache = true))
            }

            MarketFetchResult.Failure(
                "Unable to reach live crypto/FX feeds right now and no cached historical snapshot exists yet."
            )
        }

    suspend fun searchCryptoToken(query: String): MarketFetchResult<List<CryptoMarketAsset>> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isBlank()) return@withContext MarketFetchResult.Failure("Enter a token name or symbol.")
            try {
                val encoded = URLEncoder.encode(clean, "UTF-8")
                val searchRaw = httpGet("https://api.coingecko.com/api/v3/search?query=$encoded")
                val coins = JSONObject(searchRaw).optJSONArray("coins") ?: JSONArray()
                val ids = mutableListOf<String>()
                for (i in 0 until minOf(coins.length(), 8)) {
                    val id = coins.optJSONObject(i)?.optString("id").orEmpty()
                    if (id.isNotBlank()) ids += id
                }
                if (ids.isEmpty()) {
                    return@withContext MarketFetchResult.Failure("No cryptocurrency matched '$clean'.")
                }
                val joinedIds = URLEncoder.encode(ids.joinToString(","), "UTF-8")
                val marketRaw = httpGet(
                    "https://api.coingecko.com/api/v3/coins/markets?vs_currency=usd&ids=$joinedIds&sparkline=true&price_change_percentage=24h"
                )
                val arr = JSONArray(marketRaw)
                val list = mutableListOf<CryptoMarketAsset>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val sparkArr = obj.optJSONObject("sparkline_in_7d")?.optJSONArray("price")
                    val spark = mutableListOf<Double>()
                    if (sparkArr != null) {
                        val step = (sparkArr.length() / 24).coerceAtLeast(1)
                        var idx = 0
                        while (idx < sparkArr.length()) {
                            spark += sparkArr.optDouble(idx, 0.0)
                            idx += step
                        }
                    }
                    list += CryptoMarketAsset(
                        id = obj.optString("id"),
                        symbol = obj.optString("symbol").uppercase(),
                        name = obj.optString("name"),
                        currentPriceUsd = obj.optDouble("current_price", 0.0),
                        marketCapUsd = obj.optDouble("market_cap", 0.0),
                        volume24hUsd = obj.optDouble("total_volume", 0.0),
                        change24hPercent = obj.optDouble("price_change_percentage_24h", 0.0),
                        marketCapRank = obj.optInt("market_cap_rank", i + 1),
                        sparkline7d = spark
                    )
                }
                MarketFetchResult.Success(list)
            } catch (e: Exception) {
                Log.w(TAG, "Crypto search failed", e)
                MarketFetchResult.Failure("Token search unavailable while offline or rate-limited.")
            }
        }

    fun encodeSnapshotJson(bundle: MarketSnapshotBundle): String {
        val root = JSONObject()
        root.put("fetchedAt", bundle.fetchedAtMillis)
        val cArr = JSONArray()
        bundle.cryptoAssets.take(15).forEach { c ->
            cArr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("symbol", c.symbol)
                    put("name", c.name)
                    put("price", c.currentPriceUsd)
                    put("mcap", c.marketCapUsd)
                    put("vol", c.volume24hUsd)
                    put("chg", c.change24hPercent)
                    put("rank", c.marketCapRank)
                    put("spark", JSONArray(c.sparkline7d))
                }
            )
        }
        root.put("cryptos", cArr)

        val fArr = JSONArray()
        bundle.forexRates.forEach { f ->
            fArr.put(
                JSONObject().apply {
                    put("pair", f.pair)
                    put("base", f.baseCurrency)
                    put("quote", f.quoteCurrency)
                    put("rate", f.rate)
                    put("date", f.dateLabel)
                }
            )
        }
        root.put("fx", fArr)
        return root.toString()
    }

    fun decodeSnapshotJson(raw: String): MarketSnapshotBundle? {
        if (raw.isBlank()) return null
        return runCatching {
            val root = JSONObject(raw)
            val fetchedAt = root.optLong("fetchedAt", 0L)
            val cArr = root.optJSONArray("cryptos") ?: JSONArray()
            val cryptos = mutableListOf<CryptoMarketAsset>()
            for (i in 0 until cArr.length()) {
                val o = cArr.optJSONObject(i) ?: continue
                val sparkArr = o.optJSONArray("spark") ?: JSONArray()
                val spark = (0 until sparkArr.length()).map { sparkArr.optDouble(it, 0.0) }
                cryptos += CryptoMarketAsset(
                    id = o.optString("id"),
                    symbol = o.optString("symbol"),
                    name = o.optString("name"),
                    currentPriceUsd = o.optDouble("price"),
                    marketCapUsd = o.optDouble("mcap"),
                    volume24hUsd = o.optDouble("vol"),
                    change24hPercent = o.optDouble("chg"),
                    marketCapRank = o.optInt("rank", i + 1),
                    sparkline7d = spark
                )
            }
            val fArr = root.optJSONArray("fx") ?: JSONArray()
            val fx = mutableListOf<ForexRateItem>()
            for (i in 0 until fArr.length()) {
                val o = fArr.optJSONObject(i) ?: continue
                fx += ForexRateItem(
                    pair = o.optString("pair"),
                    baseCurrency = o.optString("base"),
                    quoteCurrency = o.optString("quote"),
                    rate = o.optDouble("rate"),
                    dateLabel = o.optString("date")
                )
            }
            if (cryptos.isEmpty() && fx.isEmpty()) null
            else MarketSnapshotBundle(cryptos, fx, fetchedAt, fromOfflineCache = true)
        }.getOrNull()
    }

    fun formatCompactUsd(amount: Double): String = when {
        amount >= 1_000_000_000_000.0 -> String.format("$%.2fT", amount / 1_000_000_000_000.0)
        amount >= 1_000_000_000.0 -> String.format("$%.2fB", amount / 1_000_000_000.0)
        amount >= 1_000_000.0 -> String.format("$%.2fM", amount / 1_000_000.0)
        amount >= 1000.0 -> String.format("$%,.2f", amount)
        amount >= 1.0 -> String.format("$%.2f", amount)
        else -> String.format("$%.4f", amount)
    }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.use { BufferedReader(InputStreamReader(it)).readText() }.orEmpty()
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            body
        } finally {
            conn.disconnect()
        }
    }
}
