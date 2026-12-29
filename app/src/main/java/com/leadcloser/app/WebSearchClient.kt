package com.leadcloser.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

data class SearchOutcome(
    val sources: List<WebSearchSource>,
    val blockedOrUnavailable: Boolean = false,
    val note: String = ""
)

object WebSearchClient {
    private const val BROWSER_UA =
        "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36"

    private val DDG_LINK_REGEX =
        Regex("(?is)<a[^>]*class=\"[^\"]*result-link[^\"]*\"[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>")
    private val DDG_HTML_LINK_REGEX =
        Regex("(?is)<a[^>]*class=\"[^\"]*result__a[^\"]*\"[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>")
    private val TAG_REGEX = Regex("<[^>]+>")

    fun deriveQueries(userPrompt: String): List<String> {
        val clean = userPrompt
            .replace(Regex("\\[.*?]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (clean.isBlank()) return emptyList()

        val base = clean.take(120)
        val queries = mutableListOf(base)
        if (clean.split(" ").size >= 5) {
            val keywords = clean
                .split(Regex("[^\\p{L}\\p{N}]+"))
                .filter { it.length > 3 }
                .take(5)
                .joinToString(" ")
            if (keywords.isNotBlank() && !keywords.equals(base, ignoreCase = true)) {
                queries.add(keywords)
            }
        }
        return queries.distinct().take(3)
    }

    suspend fun search(
        settings: AppSettings,
        queries: List<String>,
        onStage: (String) -> Unit = {}
    ): SearchOutcome = withContext(Dispatchers.IO) {
        if (queries.isEmpty()) {
            return@withContext SearchOutcome(emptyList(), true, "No search query")
        }

        val collected = mutableListOf<WebSearchSource>()
        val seenUrls = mutableSetOf<String>()
        var anyBlocked = false
        var lastNote = ""

        val customUrl = settings.searchProviderUrl.trim()
        val customKey = settings.searchApiKey.trim()

        for (query in queries.take(3)) {
            onStage("Searching: ${query.take(32)}")
            val res = if (customUrl.isNotBlank()) {
                searchCustomJsonApi(customUrl, customKey, query)
            } else {
                searchDuckDuckGoBestEffort(query)
            }
            if (res.blockedOrUnavailable) {
                anyBlocked = true
                lastNote = res.note
            }
            res.sources.forEach { src ->
                if (src.url.startsWith("http") && seenUrls.add(src.url)) {
                    collected.add(src)
                }
            }
            if (collected.size >= 6) break
            // Stop hitting DDG if blocked/challenged on first attempt
            if (customUrl.isBlank() && anyBlocked && collected.isEmpty()) break
        }

        if (collected.isEmpty()) {
            SearchOutcome(
                sources = emptyList(),
                blockedOrUnavailable = true,
                note = lastNote.ifBlank { "Web search blocked/unavailable — answered from model knowledge" }
            )
        } else {
            SearchOutcome(
                sources = collected.take(6),
                blockedOrUnavailable = false,
                note = "Found ${collected.size} sources"
            )
        }
    }

    private fun searchCustomJsonApi(
        rawUrl: String,
        apiKey: String,
        query: String
    ): SearchOutcome {
        val lower = rawUrl.lowercase(Locale.US)
        var conn: HttpURLConnection? = null
        return try {
            val isPost = lower.contains("serper.dev") || lower.contains("tavily.com")
            if (isPost) {
                conn = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 8_000
                    readTimeout = 10_000
                    doOutput = true
                    setRequestProperty("User-Agent", "LeadCloser-Android/1.0")
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Accept", "application/json")
                    if (apiKey.isNotBlank()) {
                        if (lower.contains("serper.dev")) {
                            setRequestProperty("X-API-KEY", apiKey)
                        } else {
                            setRequestProperty("Authorization", "Bearer $apiKey")
                        }
                    }
                }
                val body = JSONObject().apply {
                    if (lower.contains("tavily.com")) {
                        put("api_key", apiKey)
                        put("query", query)
                        put("max_results", 4)
                    } else {
                        put("q", query)
                        put("num", 4)
                    }
                }
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use {
                    it.write(body.toString())
                    it.flush()
                }
            } else {
                val sep = if (rawUrl.contains("?")) "&" else "?"
                val encoded = URLEncoder.encode(query, "UTF-8")
                val targetUrl = when {
                    rawUrl.contains("{query}") -> rawUrl.replace("{query}", encoded)
                    lower.contains("brave.com") -> "$rawUrl${sep}q=$encoded&count=4"
                    else -> "$rawUrl${sep}q=$encoded&format=json"
                }
                conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 10_000
                    setRequestProperty("User-Agent", "LeadCloser-Android/1.0")
                    setRequestProperty("Accept", "application/json")
                    if (apiKey.isNotBlank()) {
                        if (lower.contains("brave.com")) {
                            setRequestProperty("X-Subscription-Token", apiKey)
                        } else {
                            setRequestProperty("Authorization", "Bearer $apiKey")
                        }
                    }
                }
            }

            val code = conn.responseCode
            if (code !in 200..299) {
                return SearchOutcome(emptyList(), true, "Web search unavailable (HTTP $code)")
            }
            val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(text)
            val arr: JSONArray = json.optJSONArray("results")
                ?: json.optJSONArray("organic")
                ?: json.optJSONObject("web")?.optJSONArray("results")
                ?: JSONArray()

            val list = mutableListOf<WebSearchSource>()
            for (i in 0 until arr.length().coerceAtMost(5)) {
                val item = arr.optJSONObject(i) ?: continue
                val url = item.optString("url").ifBlank { item.optString("link") }.trim()
                val title = item.optString("title").ifBlank { url }.trim()
                val snippet = item.optString("content")
                    .ifBlank { item.optString("snippet") }
                    .ifBlank { item.optString("description") }
                    .trim()
                    .take(200)
                if (url.startsWith("http")) {
                    list.add(WebSearchSource(title = title, url = url, snippet = snippet))
                }
            }
            SearchOutcome(list, list.isEmpty(), if (list.isEmpty()) "No results from Search API" else "")
        } catch (e: Exception) {
            SearchOutcome(emptyList(), true, "Web search error: ${e.message?.take(60) ?: "failed"}")
        } finally {
            conn?.disconnect()
        }
    }

    private fun searchDuckDuckGoBestEffort(query: String): SearchOutcome {
        var conn: HttpURLConnection? = null
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://lite.duckduckgo.com/lite/?q=$encoded"
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7_000
                readTimeout = 8_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", BROWSER_UA)
                setRequestProperty("Accept", "text/html,application/xhtml+xml")
                setRequestProperty("Accept-Language", "en-IN,hi;q=0.8,en;q=0.7")
            }

            val code = conn.responseCode
            if (code == 403 || code == 418 || code == 429 || code == 202 || code !in 200..299) {
                return SearchOutcome(
                    emptyList(),
                    true,
                    "Web search blocked/unavailable (HTTP $code) — answered from model knowledge"
                )
            }

            val html = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText().take(80_000) }
            val lower = html.lowercase(Locale.US)
            val isChallenge = lower.contains("captcha") ||
                lower.contains("challenge") ||
                lower.contains("anomaly-modal") ||
                lower.contains("cf-chl") ||
                lower.contains("bots use duckduckgo")
            if (isChallenge) {
                return SearchOutcome(
                    emptyList(),
                    true,
                    "Web search blocked by anti-bot challenge — answered from model knowledge"
                )
            }

            val sources = mutableListOf<WebSearchSource>()
            val matches = DDG_LINK_REGEX.findAll(html).toList()
                .ifEmpty { DDG_HTML_LINK_REGEX.findAll(html).toList() }

            for (m in matches.take(5)) {
                var href = m.groupValues[1].trim()
                if (href.startsWith("//")) href = "https:$href"
                if (href.contains("uddg=")) {
                    val uddg = href.substringAfter("uddg=").substringBefore("&")
                    href = runCatching { java.net.URLDecoder.decode(uddg, "UTF-8") }.getOrDefault(href)
                }
                val title = m.groupValues[2]
                    .replace(TAG_REGEX, "")
                    .replace("&amp;", "&")
                    .replace("&quot;", "\"")
                    .replace("&#39;", "'")
                    .trim()
                if (href.startsWith("http") && !href.contains("duckduckgo.com")) {
                    sources.add(WebSearchSource(title = title.ifBlank { href }, url = href))
                }
            }

            if (sources.isEmpty()) {
                SearchOutcome(emptyList(), true, "Web search returned no readable results — answered from model knowledge")
            } else {
                SearchOutcome(sources, false, "")
            }
        } catch (_: Exception) {
            SearchOutcome(emptyList(), true, "Web search timed out — answered from model knowledge")
        } finally {
            conn?.disconnect()
        }
    }
}
